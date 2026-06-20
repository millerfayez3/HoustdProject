<?php

namespace App\Http\Controllers\Student;

use App\Http\Controllers\Controller;
use App\Http\Requests\StoreBookingRequest;
use App\Http\Resources\BookingResource;
use App\Http\Resources\UnitResource;
use App\Models\Bed;
use App\Models\Booking;
use App\Models\Favorite;
use App\Models\Payment;
use App\Models\Review;
use App\Models\Unit;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Auth;
use Illuminate\Support\Facades\DB;

class StudentController extends Controller
{
    public function index()
    {
        $units = Unit::query()
            ->with(['owner', 'photos', 'utilities'])
            ->where('status', 'APPROVED')
            ->where('available', true)
            ->get();

        return response()->json([
            'status' => true,
            'message' => 'Units retrieved successfully',
            'data' => UnitResource::collection($units),
        ]);
    }

    public function aiSearch(Request $request)
    {
        $request->validate([
            'query' => 'required|string|max:1000',
        ]);

        $query = $request->input('query');
        
        $apiKey = config('services.gemini.key');
        if (!$apiKey) {
            return response()->json(['status' => false, 'message' => 'AI is not configured.'], 500);
        }

        $prompt = "You are an AI assistant for a real estate app in Egypt. 
Extract search parameters from the following user query: '{$query}'.
Return ONLY a valid JSON object with these optional keys (do not include markdown blocks, just raw JSON):
- min_price (number)
- max_price (number)
- city (string)
- type (string, strictly one of: Apartment, Studio, Shared Room)
- gender (string, strictly one of: male, female)
- keywords (array of strings, for other details like street, area, AC, etc.)";

        $response = \Illuminate\Support\Facades\Http::withHeaders([
            'Content-Type' => 'application/json',
        ])->post('https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=' . $apiKey, [
            'contents' => [
                ['parts' => [['text' => $prompt]]]
            ],
            'generationConfig' => [
                'temperature' => 0.1
            ]
        ]);

        if (!$response->successful()) {
            return response()->json(['status' => false, 'message' => 'AI Provider Error: ' . $response->body()], 500);
        }

        $jsonString = $response->json('candidates.0.content.parts.0.text');
        // Clean markdown backticks if present
        $jsonString = preg_replace('/```json\s*/', '', $jsonString);
        $jsonString = preg_replace('/```\s*/', '', $jsonString);
        
        $params = json_decode($jsonString, true) ?? [];

        // Log the query and AI extracted parameters for future local model training
        \App\Models\SearchLog::create([
            'query' => $query,
            'ai_params' => $params
        ]);

        $unitsQuery = Unit::query()
            ->with(['owner', 'photos', 'rooms.beds', 'utilities'])
            ->where('status', 'APPROVED')
            ->where('available', true);

        if (isset($params['min_price'])) {
            $unitsQuery->where('price_per_month', '>=', $params['min_price']);
        }
        if (isset($params['max_price'])) {
            $unitsQuery->where('price_per_month', '<=', $params['max_price']);
        }
        // We remove strict 'city' filtering from the DB query. 
        // We will add it to keywords so the fuzzy matcher can catch typos like 'minia' vs 'minya'.
        if (!empty($params['city'])) {
            $params['keywords'][] = $params['city'];
        }
        if (!empty($params['type'])) {
            $unitsQuery->where('type', 'like', '%' . $params['type'] . '%');
        }
        if (!empty($params['gender'])) {
            $unitsQuery->where('allowed_gender', 'like', '%' . $params['gender'] . '%');
        }

        $units = $unitsQuery->get();

        $keywords = $params['keywords'] ?? [];
        if (empty($keywords)) {
            $scoredUnits = $units->map(function($u) { return ['unit' => $u, 'score' => 1]; })->pluck('unit');
        } else {
            $scoredUnits = $units->map(function ($unit) use ($keywords) {
                $text = mb_strtolower(
                    ($unit->city ?? '').' '.
                    $unit->area.' '.
                    $unit->street.' '.
                    $unit->description.' '.
                    $unit->type.' '.
                    $unit->allowed_gender.' '.
                    ($unit->owner->name ?? '').' '.
                    $unit->utilities->pluck('name')->join(' ').' '.
                    $unit->reviews->pluck('comment')->join(' ').' '.
                    $unit->rooms->map(function($r) { return $r->type . ' ' . $r->beds->pluck('type')->join(' '); })->join(' ')
                );
                
                $score = 0;
                foreach ($keywords as $kw) {
                    $kw = mb_strtolower(trim($kw));
                    if (mb_strlen($kw) > 2) {
                        if (str_contains($text, $kw)) {
                            $score += 10;
                        } else {
                            // fuzzy match with words in text
                            $words = explode(' ', $text);
                            foreach ($words as $word) {
                                if (mb_strlen($word) > 2) {
                                    similar_text($kw, $word, $percent);
                                    if ($percent > 70) {
                                        $score += ($percent / 10);
                                    }
                                }
                            }
                        }
                    } elseif (mb_strlen($kw) > 0) {
                        if (str_contains($text, $kw)) {
                            $score += 2;
                        }
                    }
                }
                return ['unit' => $unit, 'score' => $score];
            })->filter(function ($item) {
                return $item['score'] > 0;
            })->sortByDesc('score')->values()->pluck('unit');
        }

        return response()->json([
            'status' => true,
            'message' => 'Search successful',
            'data' => UnitResource::collection($scoredUnits),
            'ai_params' => $params
        ]);
    }

    public function show($id)
    {
        $unit = Unit::query()
            ->with(['owner', 'photos', 'reviews', 'rooms.beds', 'utilities'])
            ->findOrFail($id);

        if ($unit->status !== 'APPROVED' || ! $unit->available) {
            return response()->json([
                'status' => false,
                'message' => 'Unit not available',
            ], 404);
        }

        $unit->increment('views');
        \Illuminate\Support\Facades\DB::table('unit_views')->insert([
            'unit_id' => $unit->id,
            'created_at' => now(),
            'updated_at' => now(),
        ]);

        return response()->json([
            'status' => true,
            'message' => 'Unit retrieved successfully',
            'data' => new UnitResource($unit),
        ]);
    }

    public function store(StoreBookingRequest $request)
    {
        $student = $request->user();

        // student can only have ONE active booking (one bed)
        $activeBooking = Booking::where('user_id', $student->id)
            ->whereIn('status', ['PENDING', 'APPROVED'])
            ->first();

        if ($activeBooking) {
            $isSameProperty = $activeBooking->unit_id == $request->unit_id;
            $msg = $isSameProperty
                ? 'You have already registered for this property.'
                : 'You already have an active booking. A student can only book one bed at a time.';

            return response()->json([
                'status' => false,
                'message' => $msg,
            ], 422);
        }

        // Validate the bed exists and belongs to the given unit
        $bed = Bed::where('id', $request->bed_id)
            ->where('unit_id', $request->unit_id)
            ->where('room_id', $request->room_id)
            ->firstOrFail();

        // Make sure the bed is still available
        if ($bed->status !== 'available') {
            return response()->json([
                'status' => false,
                'message' => 'This bed is not available.',
            ], 422);
        }

        // Create booking + mark bed as booked atomically ───────────────────
        $booking = DB::transaction(function () use ($request, $student, $bed) {

            $booking = Booking::create([
                'user_id' => $student->id,
                'unit_id' => $request->unit_id,
                'room_id' => $request->room_id,
                'bed_id' => $bed->id,
                'start_date' => $request->start_date,
                'end_date' => $request->end_date,
                'total_price' => $bed->price ?? 0,          // price comes from the bed
                'agreement' => $request->boolean('agreement'),
                'status' => 'PENDING',
            ]);

            if ($request->hasFile('signature')) {
                $path = $request->file('signature')->store('bookings/'.$booking->id, 'public');
                $booking->update([
                    'signature_path' => $path,
                ]);
                $student->update([
                    'signature' => asset('storage/'.$path),
                ]);
            } elseif (!empty($student->signature)) {
                $booking->update([
                    'signature_path' => str_replace(asset('storage/'), '', $student->signature),
                ]);
            }

            if ($request->hasFile('id_front')) {
                $path = $request->file('id_front')->store('bookings/'.$booking->id, 'public');
                $booking->update([
                    'id_front_path' => $path,
                ]);
                $student->update([
                    'id_front' => asset('storage/'.$path),
                ]);
            } elseif (!empty($student->id_front)) {
                $booking->update([
                    'id_front_path' => str_replace(asset('storage/'), '', $student->id_front),
                ]);
            }

            if ($request->hasFile('id_back')) {
                $path = $request->file('id_back')->store('bookings/'.$booking->id, 'public');
                $booking->update([
                    'id_back_path' => $path,
                ]);
                $student->update([
                    'id_back' => asset('storage/'.$path),
                ]);
            } elseif (!empty($student->id_back)) {
                $booking->update([
                    'id_back_path' => str_replace(asset('storage/'), '', $student->id_back),
                ]);
            }

            $bed->update(['status' => 'booked']);

            return $booking;
        });

        return response()->json([
            'status' => true,
            'message' => 'Booking created successfully, waiting for owner approval.',
            'data' => new BookingResource($booking->load(['unit', 'room', 'bed'])),
        ], 201);
    }

    public function destroy($id)
    {
        $student = Auth::user();

        $booking = Booking::where('id', $id)
            ->where('user_id', $student->id)
            ->firstOrFail();

        // Only allow cancellation if still PENDING
        if ($booking->status !== 'PENDING') {
            return response()->json([
                'status' => false,
                'message' => 'You can only cancel a pending booking.',
            ], 422);
        }

        DB::transaction(function () use ($booking) {
            // Free the bed again
            if ($booking->bed_id) {
                Bed::where('id', $booking->bed_id)->update(['status' => 'available']);
            }
            $booking->delete();
        });

        return response()->json([
            'status' => true,
            'message' => 'Your booking has been cancelled successfully.',
        ]);
    }

    public function myRequests()
    {
        $bookings = Booking::query()
            ->with(['user', 'unit.owner', 'unit.photos', 'room', 'bed', 'payment'])
            ->where('user_id', Auth::id())
            ->latest()
            ->get();

        return response()->json([
            'status' => true,
            'message' => 'Bookings retrieved successfully',
            'data' => BookingResource::collection($bookings),
        ]);
    }

    public function stats()
    {
        $bookingsTotal = Booking::where('user_id', Auth::id())->count();
        $reviewsTotal = Review::where('user_id', Auth::id())->count();

        return response()->json([
            'status' => true,
            'data' => [
                'bookings_total' => $bookingsTotal,
                'reviews_total' => $reviewsTotal,
            ],
        ]);
    }

    public function rate(Request $request, Unit $unit)
    {
        $request->validate([
            'rating' => ['required', 'integer', 'min:1', 'max:5'],
            'comment' => ['nullable', 'string'],
        ]);

        // Only allow rating if student had an approved booking in this unit
        $hasBooked = Booking::where('user_id', $request->user()->id)
            ->where('unit_id', $unit->id)
            ->where('status', 'APPROVED')
            ->exists();

        if (! $hasBooked) {
            return response()->json([
                'status' => false,
                'message' => 'You can only rate a unit you have booked.',
            ], 403);
        }

        $review = Review::updateOrCreate(
            ['user_id' => $request->user()->id, 'unit_id' => $unit->id],
            ['rating' => $request->rating, 'comment' => $request->comment],
        );

        return response()->json([
            'status' => true,
            'message' => 'Review saved successfully.',
            'data' => $review,
        ]);
    }

    public function pay(Request $request, Booking $booking)
    {
        abort_if($booking->user_id !== Auth::id(), 403, 'Access Forbidden');

        if ($booking->status !== 'PENDING') {
            return response()->json([
                'status' => false,
                'message' => 'This booking can no longer be paid for.',
            ], 422);
        }

        $data = $request->validate([
            'payment_method' => ['required', 'in:wallet,instapay'],
            'transaction_id' => ['nullable', 'string', 'max:255'],
        ]);

        DB::transaction(function () use ($booking, $data) {
            Payment::updateOrCreate(
                ['booking_id' => $booking->id],
                [
                    'payment_method' => $data['payment_method'],
                    'amount' => $booking->total_price,
                    'status' => 'paid',
                    'transaction_id' => $data['transaction_id'] ?? null,
                ]
            );

            $booking->load('unit');

            // Notify Student
            \App\Models\Notification::create([
                'user_id' => $booking->user_id,
                'title' => 'Payment Successful',
                'message' => 'Your payment for unit #'.$booking->unit_id.' was successful.',
                'type' => 'payment',
                'is_read' => false,
            ]);

            // Notify Owner
            if ($booking->unit && $booking->unit->owner_id) {
                \App\Models\Notification::create([
                    'user_id' => $booking->unit->owner_id,
                    'title' => 'New Payment Received',
                    'message' => 'A student has paid for your unit #'.$booking->unit_id.'.',
                    'type' => 'payment',
                    'is_read' => false,
                ]);
            }
        });

        return response()->json([
            'status' => true,
            'message' => 'Payment recorded successfully.',
            'data' => new BookingResource($booking->fresh()->load(['unit.photos', 'room', 'bed', 'payment'])),
        ]);
    }

    public function updatePreferences(Request $request)
    {
        $data = $request->validate([
            'preferences' => ['required', 'array'],
        ]);

        $user = $request->user();
        $user->preferences = $data['preferences'];
        $user->save();

        return response()->json([
            'status' => true,
            'message' => 'Preferences updated successfully',
            'data' => $user->preferences,
        ]);
    }

    public function favorites()
    {
        $favorites = Favorite::where('user_id', Auth::id())
            ->with(['unit.owner', 'unit.photos'])
            ->get()
            ->pluck('unit')
            ->filter();

        return response()->json([
            'status' => true,
            'message' => 'Favorites retrieved successfully',
            'data' => UnitResource::collection($favorites),
        ]);
    }

    public function toggleFavorite(Unit $unit)
    {
        $favorite = Favorite::where('user_id', Auth::id())
            ->where('unit_id', $unit->id)
            ->first();

        if ($favorite) {
            $favorite->delete();
            $message = 'Removed from favorites';
        } else {
            Favorite::create([
                'user_id' => Auth::id(),
                'unit_id' => $unit->id,
            ]);
            $message = 'Added to favorites';
        }

        return response()->json([
            'status' => true,
            'message' => $message,
        ]);
    }
}
