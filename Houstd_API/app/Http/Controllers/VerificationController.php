<?php

namespace App\Http\Controllers;

use App\Http\Requests\StoreUserVerificationRequest;
use App\Models\Notification;
use App\Models\User;
use App\Models\UserVerification;
use Illuminate\Http\Request;

class VerificationController extends Controller
{
    public function index(Request $request)
    {
        $user = $request->user();

        return response()->json([
            'status' => true,
            'message' => 'Verifications retrieved successfully.',
            'data' => UserVerification::with('user')
                ->where('user_id', $user->id)
                ->latest()
                ->get(),
        ]);
    }

    public function store(StoreUserVerificationRequest $request)
    {
        $user = $request->user();

        if ($user->role === 'admin') {
            return response()->json([
                'status' => false,
                'message' => 'Admin accounts cannot submit verifications.',
            ], 403);
        }

        $path = $request->file('photo')->store('verifications/'.$user->id, 'public');

        $verification = UserVerification::updateOrCreate(
            [
                'user_id' => $user->id,
                'type' => $request->type,
            ],
            [
                'photo_path' => $path,
                'status' => 'pending',
            ]
        );

        $admins = User::query()->where('role', 'admin')->get();
        foreach ($admins as $admin) {
            Notification::create([
                'user_id' => $admin->id,
                'title' => 'New verification pending review',
                'message' => $user->name.' submitted '.$request->type.' for approval.',
                'type' => 'verification_request',
                'data' => [
                    'verification_id' => $verification->id,
                    'user_id' => $user->id,
                    'type' => $request->type,
                ],
            ]);
        }

        return response()->json([
            'status' => true,
            'message' => 'Verification submitted successfully.',
            'data' => $verification->fresh('user'),
        ], 201);
    }
}
