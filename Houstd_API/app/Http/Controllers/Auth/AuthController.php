<?php

namespace App\Http\Controllers\Auth;

use App\Http\Controllers\Controller;
use App\Http\Requests\LoginRequest;
use App\Http\Requests\StoreUserRequest;
use App\Http\Requests\VerifyOtpRequest;
use App\Http\Resources\UserResource;
use App\Mail\SendOtpMail;
use App\Models\User;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Facades\Mail;

class AuthController extends Controller
{
    public function register(StoreUserRequest $request)
    {
        $data = $request->validated();
        $data['password'] = Hash::make($data['password']);
        $data['gender'] = $data['gender'] ?? 'male';
        $data['status'] = 'pending';

        if ($request->hasFile('signature')) {
            $path = $request->file('signature')->store('signatures', 'public');
            $data['signature'] = asset('storage/'.$path);
        }

        if ($request->hasFile('id_front')) {
            $path = $request->file('id_front')->store('id_images', 'public');
            $data['id_front'] = asset('storage/'.$path);
        }

        if ($request->hasFile('id_back')) {
            $path = $request->file('id_back')->store('id_images', 'public');
            $data['id_back'] = asset('storage/'.$path);
        }

        $user = DB::transaction(function () use ($data) {
            $user = User::create($data);

            return $user;
        });

        return $this->makeOtp($user);
    }

    public function makeOtp(User $user)
    {
        $otp = rand(100000, 999999);

        $user->otp = $otp;
        $user->otp_expires_at = now()->addMinutes(10);
        $user->save();

        Mail::to($user->email)->send(new SendOtpMail($otp));

        return response()->json([
            'status' => true,
            'message' => 'OTP sent to your email. Your account will be reviewed by an admin after verification.',
        ], 200);
    }

    public function verifyOtp(VerifyOtpRequest $request)
    {
        $user = User::where('email', $request->validated('email'))->firstOrFail();

        if ((string) $user->otp !== $request->validated('otp')) {
            return response()->json([
                'status' => false,
                'message' => 'Invalid OTP',
            ], 401);
        }

        if ($user->otp_expires_at === null || $user->otp_expires_at->isPast()) {
            return response()->json([
                'status' => false,
                'message' => 'OTP expired',
            ], 401);
        }

        if ($user->status === 'rejected') {
            return response()->json([
                'status' => false,
                'message' => 'Your account was rejected by the admin.',
            ], 403);
        }

        $user->otp = null;
        $user->otp_expires_at = null;
        $user->email_verified_at = now();
        $user->status = 'verified'; // Auto-approve the user instead of waiting for admin
        $user->save();

        $token = $user->createToken('main')->plainTextToken;

        return response()->json([
            'status' => true,
            'message' => 'Email verified and account approved successfully.',
            'token' => $token,
            'user' => new UserResource($user->fresh()),
        ]);
    }

    public function login(LoginRequest $request)
    {
        $user = $request->authenticate();

        if (is_null($user->email_verified_at)) {
            return response()->json([
                'status' => false,
                'message' => 'Please verify your email first.',
            ], 403);
        }

        if ($user->status === 'rejected') {
            return response()->json([
                'status' => false,
                'message' => 'Your account was rejected by the admin.',
            ], 403);
        }

        if ($user->status === 'blocked') {
            return response()->json([
                'status' => false,
                'message' => 'Your account has been blocked by the admin.',
            ], 403);
        }

        $token = $user->createToken('main')->plainTextToken;

        return response()->json([
            'status' => true,
            'message' => 'Logged in successfully',
            'token' => $token,
            'user' => new UserResource($user),
        ]);
    }

    public function logout(Request $request)
    {
        $request->user()?->currentAccessToken()?->delete();

        return response()->json([
            'status' => true,
            'message' => 'Logged out successfully',
        ]);
    }

    public function forgotPassword(Request $request)
    {
        $request->validate(['email' => 'required|email']);
        $user = User::where('email', $request->email)->first();

        if (! $user) {
            return response()->json(['status' => false, 'message' => 'User not found'], 404);
        }

        $otp = rand(100000, 999999);
        $user->otp = $otp;
        $user->otp_expires_at = now()->addMinutes(1);
        $user->save();

        Mail::to($user->email)->send(new SendOtpMail($otp));

        return response()->json(['status' => true, 'message' => 'OTP sent to your email']);
    }

    public function resetPassword(Request $request)
    {
        $request->validate([
            'email' => 'required|email',
            'otp' => 'required_without:code|string',
            'code' => 'required_without:otp|string',
            'password' => 'required|string|min:6',
        ]);

        $otpValue = $request->input('otp') ?? $request->input('code');

        $user = User::where('email', $request->email)->first();

        if (! $user || (string) $user->otp !== (string) $otpValue) {
            return response()->json(['status' => false, 'message' => 'Invalid OTP'], 401);
        }

        if ($user->otp_expires_at === null || $user->otp_expires_at->isPast()) {
            return response()->json(['status' => false, 'message' => 'OTP expired'], 401);
        }

        $user->password = Hash::make($request->password);
        $user->otp = null;
        $user->otp_expires_at = null;
        $user->save();

        return response()->json(['status' => true, 'message' => 'Password reset successfully']);
    }

    public function updateProfile(Request $request)
    {
        $user = $request->user();
        $request->validate([
            'name' => 'required|string|max:255',
            'phone' => 'required|string|max:20',
            'email' => 'required|email|max:255|unique:users,email,'.$user->id,
            'photo' => 'nullable|image|max:2048',
        ]);

        $user->name = $request->name;
        $user->phone = $request->phone;
        $user->email = $request->email;

        if ($request->hasFile('photo')) {
            $path = $request->file('photo')->store('avatars', 'public');
            $user->photo = asset('storage/'.$path);
        }

        $user->save();

        return response()->json([
            'status' => true,
            'message' => 'Profile updated successfully',
            'user' => new UserResource($user),
        ]);
    }

    public function updatePassword(Request $request)
    {
        $user = $request->user();
        $request->validate([
            'current_password' => 'required',
            'new_password' => 'required|string|min:6',
        ]);

        if (! Hash::check($request->current_password, $user->password)) {
            return response()->json([
                'status' => false,
                'message' => 'Current password is incorrect',
            ], 422);
        }

        $user->password = Hash::make($request->new_password);
        $user->save();

        return response()->json([
            'status' => true,
            'message' => 'Password updated successfully',
        ]);
    }
}
