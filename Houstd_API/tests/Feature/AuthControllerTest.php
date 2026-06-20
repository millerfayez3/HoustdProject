<?php

use App\Mail\SendOtpMail;
use App\Models\User;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Facades\Mail;
use Illuminate\Support\Facades\Storage;
use Illuminate\Http\UploadedFile;

beforeEach(function () {
    Mail::fake();
});

test('a user can register with valid data', function () {
    Mail::fake();

    $response = $this->postJson('/api/register', [
        'role' => 'user',
        'name' => 'John Doe',
        'email' => 'johndoe@example.com',
        'password' => 'SecureP@ss123',
        'password_confirmation' => 'SecureP@ss123',
        'gender' => 'male',
        'phone' => '+1234567890',
    ]);

    $response->assertStatus(200)
        ->assertJson([
            'status' => true,
            'message' => 'OTP sent to your email. Your account will be reviewed by an admin after verification.',
        ]);

    $this->assertDatabaseHas('users', [
        'email' => 'johndoe@example.com',
        'role' => 'user',
        'status' => 'pending',
    ]);

    $user = User::where('email', 'johndoe@example.com')->first();
    expect($user->otp)->not->toBeNull();

    Mail::assertSent(SendOtpMail::class, function ($mail) use ($user) {
        return (string) $mail->otp === (string) $user->otp;
    });
});

test('a user cannot register with invalid data', function () {
    $response = $this->postJson('/api/register', [
        'role' => 'invalid-role',
        'name' => '',
        'email' => 'not-an-email',
        'password' => '123',
        'password_confirmation' => 'abc',
        'gender' => 'none',
        'phone' => '',
    ]);

    $response->assertStatus(422)
        ->assertJsonValidationErrors(['role', 'name', 'email', 'password', 'gender', 'phone']);
});

test('a user can verify their OTP', function () {
    $user = User::factory()->create([
        'email' => 'verify@example.com',
        'otp' => '123456',
        'otp_expires_at' => now()->addMinutes(10),
        'status' => 'pending',
        'email_verified_at' => null,
    ]);

    $response = $this->postJson('/api/verifyOtp', [
        'email' => 'verify@example.com',
        'otp' => '123456',
    ]);

    $response->assertStatus(200)
        ->assertJsonStructure(['status', 'message', 'token', 'user']);

    $user->refresh();
    expect($user->otp)->toBeNull();
    expect($user->otp_expires_at)->toBeNull();
    expect($user->status)->toBe('verified');
    expect($user->email_verified_at)->not->toBeNull();
});

test('a user cannot verify with invalid OTP', function () {
    $user = User::factory()->create([
        'email' => 'verify@example.com',
        'otp' => '123456',
        'otp_expires_at' => now()->addMinutes(10),
        'status' => 'pending',
    ]);

    $response = $this->postJson('/api/verifyOtp', [
        'email' => 'verify@example.com',
        'otp' => '000000',
    ]);

    $response->assertStatus(401)
        ->assertJson(['status' => false, 'message' => 'Invalid OTP']);
});

test('a user can login successfully', function () {
    $user = User::factory()->create([
        'email' => 'login@example.com',
        'password' => Hash::make('SecureP@ss123'),
        'status' => 'verified',
        'email_verified_at' => now(),
    ]);

    $response = $this->postJson('/api/login', [
        'email' => 'login@example.com',
        'password' => 'SecureP@ss123',
    ]);

    $response->assertStatus(200)
        ->assertJsonStructure(['status', 'message', 'token', 'user']);
});

test('an unverified user cannot login (fails validation)', function () {
    $user = User::factory()->create([
        'email' => 'unverified@example.com',
        'password' => Hash::make('SecureP@ss123'),
        'status' => 'pending',
        'email_verified_at' => null,
    ]);

    $response = $this->postJson('/api/login', [
        'email' => 'unverified@example.com',
        'password' => 'SecureP@ss123',
    ]);

    $response->assertStatus(422)
        ->assertJsonValidationErrors(['email']);
});

test('a blocked user cannot login', function () {
    $user = User::factory()->create([
        'email' => 'blocked@example.com',
        'password' => Hash::make('SecureP@ss123'),
        'status' => 'blocked',
        'email_verified_at' => now(),
    ]);

    $response = $this->postJson('/api/login', [
        'email' => 'blocked@example.com',
        'password' => 'SecureP@ss123',
    ]);

    $response->assertStatus(403)
        ->assertJson(['status' => false, 'message' => 'Your account has been blocked by the admin.']);
});

test('a user can request password reset OTP', function () {
    $user = User::factory()->create([
        'email' => 'forgot@example.com',
    ]);

    $response = $this->postJson('/api/forgot-password', [
        'email' => 'forgot@example.com',
    ]);

    $response->assertStatus(200)
        ->assertJson(['status' => true, 'message' => 'OTP sent to your email']);

    $user->refresh();
    expect($user->otp)->not->toBeNull();
    Mail::assertSent(SendOtpMail::class);
});

test('a user can reset password using valid OTP', function () {
    $user = User::factory()->create([
        'email' => 'reset@example.com',
        'otp' => '111222',
        'otp_expires_at' => now()->addMinutes(5),
    ]);

    $response = $this->postJson('/api/reset-password', [
        'email' => 'reset@example.com',
        'otp' => '111222',
        'password' => 'NewSecureP@ss123',
    ]);

    $response->assertStatus(200)
        ->assertJson(['status' => true, 'message' => 'Password reset successfully']);

    $user->refresh();
    expect($user->otp)->toBeNull();
    expect(Hash::check('NewSecureP@ss123', $user->password))->toBeTrue();
});

test('a user can reset password using valid code instead of otp', function () {
    $user = User::factory()->create([
        'email' => 'reset-code@example.com',
        'otp' => '333444',
        'otp_expires_at' => now()->addMinutes(5),
    ]);

    $response = $this->postJson('/api/reset-password', [
        'email' => 'reset-code@example.com',
        'code' => '333444',
        'password' => 'NewSecureP@ss123',
    ]);

    $response->assertStatus(200)
        ->assertJson(['status' => true, 'message' => 'Password reset successfully']);

    $user->refresh();
    expect($user->otp)->toBeNull();
    expect(Hash::check('NewSecureP@ss123', $user->password))->toBeTrue();
});

test('an authenticated user can update their profile', function () {
    Storage::fake('public');

    $user = User::factory()->create([
        'name' => 'Old Name',
        'phone' => '+1111111111',
        'email' => 'old@example.com',
        'status' => 'verified',
        'email_verified_at' => now(),
    ]);

    $file = UploadedFile::fake()->create('avatar.jpg', 100, 'image/jpeg');

    $response = $this->actingAs($user)
        ->postJson('/api/profile', [
            'name' => 'New Name',
            'phone' => '+2222222222',
            'email' => 'new@example.com',
            'photo' => $file,
        ]);

    $response->assertStatus(200)
        ->assertJson([
            'status' => true,
            'message' => 'Profile updated successfully',
        ]);

    $user->refresh();
    expect($user->name)->toBe('New Name');
    expect($user->phone)->toBe('+2222222222');
    expect($user->email)->toBe('new@example.com');
    expect($user->photo)->not->toBeNull();

    $filename = basename($user->photo);
    Storage::disk('public')->assertExists('avatars/' . $filename);
});

test('an authenticated user can update their password', function () {
    $user = User::factory()->create([
        'password' => Hash::make('OldPassword123'),
        'status' => 'verified',
        'email_verified_at' => now(),
    ]);

    // Test incorrect current password
    $response = $this->actingAs($user)
        ->postJson('/api/profile/password', [
            'current_password' => 'WrongPassword',
            'new_password' => 'NewPassword123',
        ]);

    $response->assertStatus(422)
        ->assertJson(['status' => false, 'message' => 'Current password is incorrect']);

    // Test correct current password
    $response = $this->actingAs($user)
        ->postJson('/api/profile/password', [
            'current_password' => 'OldPassword123',
            'new_password' => 'NewPassword123',
        ]);

    $response->assertStatus(200)
        ->assertJson(['status' => true, 'message' => 'Password updated successfully']);

    $user->refresh();
    expect(Hash::check('NewPassword123', $user->password))->toBeTrue();
});
