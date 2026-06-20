<?php

use App\Models\Bed;
use App\Models\Booking;
use App\Models\Room;
use App\Models\Unit;
use App\Models\User;
use App\Models\UserVerification;

beforeEach(function () {
    $this->admin = User::factory()->create([
        'role' => 'admin',
        'status' => 'verified',
    ]);
});

test('admin can retrieve users filtered by role', function () {
    $student = User::factory()->create(['role' => 'user']);
    $owner = User::factory()->create(['role' => 'owner']);

    $response = $this->actingAs($this->admin)
        ->getJson('/api/admin/users?role=owner');

    $response->assertStatus(200)
        ->assertJsonCount(1, 'data')
        ->assertJsonPath('data.0.id', $owner->id);
});

test('admin can block a user and revoke their tokens', function () {
    $student = User::factory()->create(['role' => 'user', 'status' => 'verified']);

    $response = $this->actingAs($this->admin)
        ->deleteJson("/api/admin/users/{$student->id}");

    $response->assertStatus(200);

    $student->refresh();
    expect($student->status)->toBe('blocked');
});

test('admin cannot block an admin account', function () {
    $otherAdmin = User::factory()->create(['role' => 'admin']);

    $response = $this->actingAs($this->admin)
        ->deleteJson("/api/admin/users/{$otherAdmin->id}");

    $response->assertStatus(403);
});

test('admin can update user status and notify them', function () {
    $student = User::factory()->create(['role' => 'user', 'status' => 'pending']);

    $response = $this->actingAs($this->admin)
        ->patchJson("/api/admin/users/{$student->id}/status", [
            'status' => 'verified',
        ]);

    $response->assertStatus(200);

    $student->refresh();
    expect($student->status)->toBe('verified');
    expect($student->email_verified_at)->not->toBeNull();

    $this->assertDatabaseHas('notifications', [
        'user_id' => $student->id,
        'title' => 'Account Verified',
    ]);
});

test('admin can retrieve and update user verifications', function () {
    $owner = User::factory()->create(['role' => 'owner']);
    $verification = UserVerification::create([
        'user_id' => $owner->id,
        'type' => 'national_id_front',
        'photo_path' => 'docs/id.jpg',
        'status' => 'pending',
    ]);

    // Retrieve verifications
    $responseGet = $this->actingAs($this->admin)
        ->getJson('/api/admin/verifications');

    $responseGet->assertStatus(200)
        ->assertJsonCount(1, 'data');

    // Approve verification
    $responseApprove = $this->actingAs($this->admin)
        ->patchJson("/api/admin/verifications/{$verification->id}", [
            'status' => 'approved',
        ]);

    $responseApprove->assertStatus(200);

    $verification->refresh();
    expect($verification->status)->toBe('approved');

    // Verify user is auto-verified when all verifications are approved
    $owner->refresh();
    expect($owner->status)->toBe('verified');
});

test('admin can approve a unit and notify the owner', function () {
    $owner = User::factory()->create(['role' => 'owner']);
    $unit = Unit::factory()->create([
        'owner_id' => $owner->id,
        'status' => 'PENDING',
        'available' => false,
    ]);

    $response = $this->actingAs($this->admin)
        ->patchJson("/api/admin/units/{$unit->id}/status", [
            'status' => 'APPROVED',
        ]);

    $response->assertStatus(200);

    $unit->refresh();
    expect($unit->status)->toBe('APPROVED');
    expect($unit->available)->toBeTrue();

    $this->assertDatabaseHas('notifications', [
        'user_id' => $owner->id,
        'title' => 'Unit Approved',
    ]);
});

test('admin can manage bookings', function () {
    $student = User::factory()->create(['role' => 'user']);
    $unit = Unit::factory()->create();
    $room = Room::factory()->create(['unit_id' => $unit->id]);
    $bed = Bed::factory()->create(['unit_id' => $unit->id, 'room_id' => $room->id, 'status' => 'booked']);

    $booking = Booking::create([
        'user_id' => $student->id,
        'unit_id' => $unit->id,
        'room_id' => $room->id,
        'bed_id' => $bed->id,
        'start_date' => now()->toDateString(),
        'end_date' => now()->addMonth()->toDateString(),
        'total_price' => 400,
        'status' => 'PENDING',
    ]);

    $response = $this->actingAs($this->admin)
        ->patchJson("/api/admin/bookings/{$booking->id}/status", [
            'status' => 'REJECTED',
        ]);

    $response->assertStatus(200);

    $booking->refresh();
    expect($booking->status)->toBe('REJECTED');

    $bed->refresh();
    expect($bed->status)->toBe('available');
});

test('admin can retrieve dashboard statistics', function () {
    $response = $this->actingAs($this->admin)
        ->getJson('/api/admin/stats');

    $response->assertStatus(200)
        ->assertJsonStructure([
            'status',
            'data' => [
                'users',
                'owners',
                'students',
                'units_total',
                'units_pending',
                'units_approved',
                'bookings_total',
                'bookings_pending',
                'bookings_approved',
            ],
        ]);
});
