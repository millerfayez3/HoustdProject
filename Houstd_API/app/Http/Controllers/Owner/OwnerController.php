<?php

namespace App\Http\Controllers\Owner;

use App\Http\Controllers\Controller;
use App\Http\Requests\StoreUnitRequest;
use App\Http\Requests\UpdateUnitRequest;
use App\Http\Resources\BookingResource;
use App\Http\Resources\UnitResource;
use App\Models\Bed;
use App\Models\Booking;
use App\Models\Notification;
use App\Models\Room;
use App\Models\Unit;
use App\Models\UnitPhoto;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Auth;
use Illuminate\Support\Facades\DB;

class OwnerController extends Controller
{
    // ── Units ────────────────────────────────────────────────────────────────

    public function units()
    {
        $units = Unit::with(['photos', 'reviews', 'rooms.beds', 'utilities'])
            ->where('owner_id', Auth::id())
            ->latest()
            ->get();

        return response()->json([
            'status' => true,
            'message' => 'Units retrieved successfully',
            'data' => UnitResource::collection($units),
        ]);
    }

    public function showUnit($id)
    {
        $unit = Unit::with(['photos', 'reviews', 'rooms.beds', 'utilities'])
            ->where('owner_id', Auth::id())
            ->findOrFail($id);

        return response()->json([
            'status' => true,
            'message' => 'Unit retrieved successfully',
            'data' => new UnitResource($unit),
        ]);
    }

    public function storeUnit(StoreUnitRequest $request)
    {
        $unit = DB::transaction(function () use ($request) {
            $data = $request->validated();
            $data['owner_id'] = Auth::id();
            $data['status'] = 'PENDING';

            $unit = Unit::create($data);

            // Handle photo uploads
            if ($request->hasFile('photos')) {
                foreach ($request->file('photos') as $index => $photo) {
                    $path = $photo->store('units/'.$unit->id, 'public');
                    UnitPhoto::create([
                        'unit_id' => $unit->id,
                        'photo_path' => $path,
                        'is_main' => $index === 0,
                    ]);
                }
            }

            // Attach utilities
            if ($request->filled('utility_ids')) {
                $unit->utilities()->sync($request->utility_ids);
            }

            // Create rooms and beds
            $totalBeds = collect($data['rooms'])->sum('beds_count');
            $pricePerBed = $totalBeds > 0 ? ($data['price_per_month'] / $totalBeds) : $data['price_per_month'];

            foreach ($data['rooms'] as $index => $roomData) {
                $room = Room::create([
                    'unit_id' => $unit->id,
                    'room_number' => $index + 1,
                    'beds_count' => $roomData['beds_count'],
                    'AC' => $roomData['AC'] ?? false,
                    'status' => 'available',
                ]);

                for ($i = 1; $i <= $roomData['beds_count']; $i++) {
                    Bed::create([
                        'unit_id' => $unit->id,
                        'room_id' => $room->id,
                        'bed_number' => $i,
                        'price' => $pricePerBed,
                        'status' => 'available',
                    ]);
                }
            }

            return $unit;
        });

        return response()->json([
            'status' => true,
            'message' => 'Unit created successfully and is pending admin approval.',
            'data' => new UnitResource($unit->load(['photos', 'utilities'])),
        ], 201);
    }

    public function updateUnit(UpdateUnitRequest $request, Unit $unit)
    {
        abort_if($unit->owner_id !== Auth::id(), 403, 'Access Forbidden');

        DB::transaction(function () use ($request, $unit) {
            $unit->update($request->validated());

            if ($request->filled('utility_ids')) {
                $unit->utilities()->sync($request->utility_ids);
            }

            // Replace main photo if provided
            if ($request->hasFile('main_photo')) {
                $unit->photos()->where('is_main', true)->delete();
                $path = $request->file('main_photo')->store('units/'.$unit->id, 'public');
                UnitPhoto::create([
                    'unit_id' => $unit->id,
                    'photo_path' => $path,
                    'is_main' => true,
                ]);
            }

            if ($request->hasFile('photos')) {
                foreach ($request->file('photos') as $index => $photo) {
                    $path = $photo->store('units/'.$unit->id, 'public');
                    UnitPhoto::create([
                        'unit_id' => $unit->id,
                        'photo_path' => $path,
                        'is_main' => false,
                    ]);
                }
            }
        });

        return response()->json([
            'status' => true,
            'message' => 'Unit updated successfully.',
            'data' => new UnitResource($unit->fresh(['photos', 'utilities'])),
        ]);
    }

    public function destroyUnit($id)
    {
        $unit = Unit::where('owner_id', Auth::id())->findOrFail($id);
        
        $unit->update([
            'delete_requested' => true,
            'available' => false,
        ]);

        // Notify admins
        $admins = \App\Models\User::where('role', 'admin')->get();
        foreach ($admins as $admin) {
            \App\Models\Notification::create([
                'user_id' => $admin->id,
                'title' => 'Deletion Request',
                'message' => 'Owner has requested deletion for unit at ' . $unit->area . ', ' . $unit->street,
                'type' => 'unit_deletion_request',
                'data' => json_encode(['unit_id' => $unit->id]),
            ]);
        }

        return response()->json([
            'status' => true,
            'message' => 'Deletion requested. Waiting for admin approval.',
        ]);
    }

    // ── Rooms ────────────────────────────────────────────────────────────────

    public function storeRoom(Request $request, Unit $unit)
    {
        abort_if($unit->owner_id !== Auth::id(), 403, 'Access Forbidden');

        $data = $request->validate([
            'room_number' => 'required|integer',
            'beds_count' => 'required|integer|min:1',
            'AC' => 'boolean',
            'beds' => 'required|array|min:1',
            'beds.*.bed_number' => 'required|integer',
            'beds.*.price' => 'required|numeric|min:0',
        ]);

        $room = DB::transaction(function () use ($data, $unit) {
            $room = Room::create([
                'unit_id' => $unit->id,
                'room_number' => $data['room_number'],
                'beds_count' => $data['beds_count'],
                'AC' => $data['AC'] ?? false,
                'status' => 'available',
            ]);

            foreach ($data['beds'] as $bedData) {
                Bed::create([
                    'unit_id' => $unit->id,
                    'room_id' => $room->id,
                    'bed_number' => $bedData['bed_number'],
                    'price' => $bedData['price'],
                    'status' => 'available',
                ]);
            }

            return $room;
        });

        return response()->json([
            'status' => true,
            'message' => 'Room created successfully.',
            'data' => $room->load('beds'),
        ], 201);
    }

    public function updateRoom(Request $request, Room $room)
    {
        abort_if($room->unit->owner_id !== Auth::id(), 403, 'Access Forbidden');

        $data = $request->validate([
            'room_number' => 'sometimes|integer',
            'AC' => 'sometimes|boolean',
            'beds' => 'sometimes|array|min:1',
            'beds.*.bed_number' => 'required_with:beds|integer',
            'beds.*.price' => 'required_with:beds|numeric|min:0',
            'beds.*.status' => 'sometimes|in:available,booked',
        ]);

        DB::transaction(function () use ($data, $room) {
            if (isset($data['beds'])) {
                $room->beds()->delete();

                foreach ($data['beds'] as $bedData) {
                    Bed::create([
                        'unit_id' => $room->unit_id,
                        'room_id' => $room->id,
                        'bed_number' => $bedData['bed_number'],
                        'price' => $bedData['price'],
                        'status' => $bedData['status'] ?? 'available',
                    ]);
                }

                $data['beds_count'] = count($data['beds']);
                unset($data['beds']);
            }

            $room->update($data);
        });

        return response()->json([
            'status' => true,
            'message' => 'Room updated successfully.',
            'data' => $room->fresh('beds'),
        ]);
    }

    public function destroyRoom(Room $room)
    {
        abort_if($room->unit->owner_id !== Auth::id(), 403, 'Access Forbidden');

        // Prevent deleting a room that has booked beds
        $hasActiveBookings = $room->beds()
            ->whereHas('bookings', fn ($q) => $q->whereIn('status', ['PENDING', 'APPROVED']))
            ->exists();

        if ($hasActiveBookings) {
            return response()->json([
                'status' => false,
                'message' => 'Cannot delete a room with active bookings.',
            ], 422);
        }

        $room->delete();

        return response()->json([
            'status' => true,
            'message' => 'Room deleted successfully.',
        ]);
    }

    // ── Booking Requests ─────────────────────────────────────────────────────

    public function bookings(Request $request)
    {
        $ownerUnitIds = Unit::where('owner_id', Auth::id())->pluck('id');

        $bookings = Booking::query()
            ->with(['user', 'unit.photos', 'room', 'bed'])
            ->whereIn('unit_id', $ownerUnitIds)
            ->when(
                $request->query('status'),
                fn ($q, $s) => $q->where('status', strtoupper($s))
            )
            ->latest()
            ->get();

        return response()->json([
            'status' => true,
            'message' => 'Booking requests retrieved successfully',
            'data' => BookingResource::collection($bookings),
        ]);
    }

    public function updateBookingStatus(Request $request, $id)
    {
        $request->validate([
            'status' => 'required|in:APPROVED,REJECTED',
        ]);

        $ownerUnitIds = Unit::where('owner_id', Auth::id())->pluck('id');

        $booking = Booking::whereIn('unit_id', $ownerUnitIds)->findOrFail($id);

        DB::transaction(function () use ($booking, $request) {
            // If rejecting → free the bed
            if ($request->status === 'REJECTED' && $booking->bed_id) {
                Bed::where('id', $booking->bed_id)->update(['status' => 'available']);
            }

            $booking->update(['status' => $request->status]);

            // Notify the student
            Notification::create([
                'user_id' => $booking->user_id,
                'title' => 'Booking '.ucfirst(strtolower($request->status)),
                'message' => 'Your booking request has been '.strtolower($request->status).'.',
                'type' => 'booking_status',
                'data' => json_encode([
                    'booking_id' => $booking->id,
                    'status' => $request->status,
                    'owner_id' => Auth::id(),
                ]),
            ]);
        });

        return response()->json([
            'status' => true,
            'message' => 'Booking status updated successfully.',
            'data' => new BookingResource($booking->fresh()->load(['user', 'unit.photos', 'room', 'bed'])),
        ]);
    }

    public function stats()
    {
        $unitIds = Unit::where('owner_id', Auth::id())->pluck('id');

        $viewsData = \Illuminate\Support\Facades\DB::table('unit_views')
            ->whereIn('unit_id', $unitIds)
            ->where('created_at', '>=', now()->startOfWeek()) // Monday to Sunday
            ->get();

        $weeklyViews = [0, 0, 0, 0, 0, 0, 0];
        foreach ($viewsData as $view) {
            $dayIndex = \Carbon\Carbon::parse($view->created_at)->dayOfWeekIso - 1; // 0 for Mon, 6 for Sun
            $weeklyViews[$dayIndex]++;
        }

        $reviewsTotal = \Illuminate\Support\Facades\DB::table('reviews')
            ->join('units', 'reviews.unit_id', '=', 'units.id')
            ->where('units.owner_id', Auth::id())
            ->count();

        return response()->json([
            'status' => true,
            'data' => [
                'units_total' => $unitIds->count(),
                'units_pending' => Unit::whereIn('id', $unitIds)->where('status', 'PENDING')->count(),
                'units_approved' => Unit::whereIn('id', $unitIds)->where('status', 'APPROVED')->count(),
                'bookings_total' => Booking::whereIn('unit_id', $unitIds)->count(),
                'bookings_pending' => Booking::whereIn('unit_id', $unitIds)->where('status', 'PENDING')->count(),
                'bookings_approved' => Booking::whereIn('unit_id', $unitIds)->where('status', 'APPROVED')->count(),
                'total_beds' => Bed::whereIn('unit_id', $unitIds)->count(),
                'available_beds' => Bed::whereIn('unit_id', $unitIds)->where('status', 'available')->count(),
                'booked_beds' => Bed::whereIn('unit_id', $unitIds)->where('status', 'booked')->count(),
                'totalViews' => Unit::whereIn('id', $unitIds)->sum('views'),
                'weekly_views' => $weeklyViews,
                'reviews_total' => $reviewsTotal,
            ],
        ]);
    }
}
