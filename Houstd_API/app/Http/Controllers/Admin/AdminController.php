<?php

namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Http\Resources\BookingResource;
use App\Http\Resources\UnitResource;
use App\Models\Bed;
use App\Models\Booking;
use App\Models\Notification;
use App\Models\Unit;
use App\Models\User;
use App\Models\UserVerification;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class AdminController extends Controller
{
    // ── Users ────────────────────────────────────────────────────────────────

    public function users(Request $request)
    {
        $role = $request->query('role');   // ?role=user|owner
        $status = $request->query('status'); // ?status=pending|verified

        $users = User::query()
            ->when($role, fn ($q) => $q->where('role', $role))
            ->when($status, fn ($q) => $q->where('status', $status))
            ->latest()
            ->get();

        return response()->json([
            'status' => true,
            'message' => 'Users retrieved successfully',
            'data' => $users,
        ]);
    }

    public function destroyUser($id)
    {
        $user = User::findOrFail($id);

        // Prevent blocking another admin
        if ($user->role === 'admin') {
            return response()->json([
                'status' => false,
                'message' => 'Cannot block an admin account.',
            ], 403);
        }

        $user->status = 'blocked';
        $user->save();
        $user->tokens()->delete();

        return response()->json([
            'status' => true,
            'message' => 'User blocked successfully.',
        ]);
    }

    // ── User Verifications ───────────────────────────────────────────────────

    public function updateUserStatus(Request $request, $id)
    {
        $request->validate([
            'status' => 'required|in:verified,rejected,blocked',
        ]);

        $user = User::findOrFail($id);

        if ($user->role === 'admin') {
            return response()->json([
                'status' => false,
                'message' => 'Admin accounts cannot be approved or rejected here.',
            ], 403);
        }

        $user->update([
            'status' => $request->status,
            'email_verified_at' => $request->status === 'verified' && $user->email_verified_at === null
                ? now()
                : $user->email_verified_at,
        ]);

        if (in_array($request->status, ['rejected', 'blocked'])) {
            $user->tokens()->delete();
        }

        Notification::create([
            'user_id' => $user->id,
            'title' => 'Account '.ucfirst($request->status),
            'message' => $request->status === 'verified'
                ? 'Your account has been approved by the admin.'
                : 'Your account has been rejected by the admin.',
            'type' => 'registration_status',
            'data' => [
                'user_id' => $user->id,
                'status' => $request->status,
                'role' => $user->role,
            ],
        ]);

        return response()->json([
            'status' => true,
            'message' => 'User status updated successfully.',
            'data' => $user->fresh(),
        ]);
    }

    public function verifications(Request $request)
    {
        $verifications = UserVerification::with('user')
            ->when(
                $request->query('status'),
                fn ($q, $s) => $q->where('status', $s)
            )
            ->latest()
            ->get();

        return response()->json([
            'status' => true,
            'message' => 'Verifications retrieved successfully',
            'data' => $verifications,
        ]);
    }

    public function updateVerification(Request $request, $id)
    {
        $request->validate([
            'status' => 'required|in:approved,rejected',
        ]);

        $verification = UserVerification::findOrFail($id);
        $verification->update(['status' => $request->status]);

        // If all docs approved → mark user as verified
        if ($request->status === 'approved') {
            $allApproved = UserVerification::where('user_id', $verification->user_id)
                ->where('status', '!=', 'approved')
                ->doesntExist();

            if ($allApproved) {
                User::where('id', $verification->user_id)
                    ->update(['status' => 'verified']);
            }
        }

        return response()->json([
            'status' => true,
            'message' => 'Verification status updated successfully.',
            'data' => $verification,
        ]);
    }

    // ── Units ────────────────────────────────────────────────────────────────

    public function units(Request $request)
    {
        $units = Unit::with(['owner', 'photos', 'reviews'])
            ->when(
                $request->query('status'),
                fn ($q, $s) => $q->where('status', strtoupper($s))
            )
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
        $unit = Unit::with(['owner', 'photos', 'reviews', 'rooms.beds'])->findOrFail($id);

        return response()->json([
            'status' => true,
            'message' => 'Unit retrieved successfully',
            'data' => new UnitResource($unit),
        ]);
    }

    public function updateUnitStatus(Request $request, $id)
    {
        $request->validate([
            'status' => 'required|in:APPROVED,REJECTED,PENDING',
        ]);

        $unit = Unit::findOrFail($id);
        $unit->update([
            'status' => $request->status,
            'available' => $request->status === 'APPROVED',
        ]);

        // Notify the owner
        Notification::create([
            'user_id' => $unit->owner_id,
            'title' => 'Unit '.ucfirst(strtolower($request->status)),
            'message' => 'Your unit at '.$unit->area.', '.$unit->street.' has been '.strtolower($request->status).'.',
            'type' => 'unit_status',
            'data' => json_encode(['unit_id' => $unit->id, 'status' => $request->status]),
        ]);

        return response()->json([
            'status' => true,
            'message' => 'Unit status updated successfully.',
            'data' => new UnitResource($unit),
        ]);
    }

    public function destroyUnit($id)
    {
        $unit = Unit::findOrFail($id);
        $unit->delete();

        return response()->json([
            'status' => true,
            'message' => 'Unit deleted successfully.',
        ]);
    }

    public function deletionRequests(Request $request)
    {
        $units = Unit::with(['owner', 'photos', 'reviews'])
            ->where('delete_requested', true)
            ->latest()
            ->get();

        return response()->json([
            'status' => true,
            'message' => 'Deletion requests retrieved successfully',
            'data' => UnitResource::collection($units),
        ]);
    }

    public function handleDeleteRequest(Request $request, $id)
    {
        $request->validate([
            'status' => 'required|in:APPROVED,REJECTED',
        ]);

        $unit = Unit::findOrFail($id);
        
        if (!$unit->delete_requested) {
            return response()->json([
                'status' => false,
                'message' => 'This unit does not have a pending deletion request.',
            ], 422);
        }

        if ($request->status === 'APPROVED') {
            $ownerId = $unit->owner_id;
            $unitAddress = $unit->area . ', ' . $unit->street;
            $unit->delete();
            
            Notification::create([
                'user_id' => $ownerId,
                'title' => 'Deletion Approved',
                'message' => 'Your request to delete the unit at ' . $unitAddress . ' has been approved.',
                'type' => 'unit_deletion_status',
            ]);

            return response()->json([
                'status' => true,
                'message' => 'Unit deleted successfully.',
            ]);
        } else {
            $unit->update([
                'delete_requested' => false,
                'available' => true,
            ]);
            
            Notification::create([
                'user_id' => $unit->owner_id,
                'title' => 'Deletion Rejected',
                'message' => 'Your request to delete the unit at ' . $unit->area . ', ' . $unit->street . ' has been rejected.',
                'type' => 'unit_deletion_status',
                'data' => json_encode(['unit_id' => $unit->id]),
            ]);

            return response()->json([
                'status' => true,
                'message' => 'Unit deletion rejected successfully.',
                'data' => new UnitResource($unit),
            ]);
        }
    }

    // ── Bookings ─────────────────────────────────────────────────────────────

    public function bookings(Request $request)
    {
        $bookings = Booking::query()
            ->with(['user', 'unit.photos', 'room', 'bed', 'payment'])
            ->when(
                $request->query('status'),
                fn ($q, $s) => $q->where('status', strtoupper($s))
            )
            ->latest()
            ->get();

        return response()->json([
            'status' => true,
            'message' => 'Bookings retrieved successfully',
            'data' => BookingResource::collection($bookings),
        ]);
    }

    public function updateBookingStatus(Request $request, $id)
    {
        $request->validate([
            'status' => 'required|in:APPROVED,REJECTED,PENDING',
        ]);

        $booking = Booking::with('bed')->findOrFail($id);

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
                'message' => 'Your booking has been '.strtolower($request->status).' by the admin.',
                'type' => 'booking_status',
                'data' => json_encode(['booking_id' => $booking->id]),
            ]);
        });

        return response()->json([
            'status' => true,
            'message' => 'Booking status updated successfully.',
            'data' => new BookingResource($booking->fresh()->load(['user', 'unit.photos', 'room', 'bed', 'payment'])),
        ]);
    }

    // ── Stats (dashboard) ────────────────────────────────────────────────────

    public function stats()
    {
        return response()->json([
            'status' => true,
            'data' => [
                'users' => User::count(),
                'owners' => User::where('role', 'owner')->count(),
                'students' => User::where('role', 'user')->count(),
                'units_total' => Unit::count(),
                'units_pending' => Unit::where('status', 'PENDING')->count(),
                'units_approved' => Unit::where('status', 'APPROVED')->count(),
                'bookings_total' => Booking::count(),
                'bookings_pending' => Booking::where('status', 'PENDING')->count(),
                'bookings_approved' => Booking::where('status', 'APPROVED')->count(),
            ],
        ]);
    }
}
