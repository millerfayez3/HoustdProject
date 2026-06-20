<?php

use App\Models\Bed;
use App\Models\Booking;
use App\Models\Room;
use App\Models\Unit;
use App\Models\User;
use App\Models\Utility;

beforeEach(function () {
    $this->owner = User::factory()->create([
        'role' => 'owner',
        'status' => 'verified',
    ]);
});

test('owner can retrieve their units', function () {
    $ownUnit = Unit::factory()->create([
        'owner_id' => $this->owner->id,
    ]);

    $otherOwner = User::factory()->create(['role' => 'owner']);
    $otherUnit = Unit::factory()->create([
        'owner_id' => $otherOwner->id,
    ]);

    $response = $this->actingAs($this->owner)
        ->getJson('/api/owner/units');

    $response->assertStatus(200)
        ->assertJsonCount(1, 'data')
        ->assertJsonPath('data.0.id', $ownUnit->id);
});

test('owner can store a unit with rooms and beds', function () {
    $utility = Utility::factory()->create();

    $response = $this->actingAs($this->owner)
        ->postJson('/api/owner/units', [
            'type' => 'apartment',
            'rooms_count' => 1,
            'unit_no' => '404',
            'city' => 'Minya',
            'area' => 'Shalaby',
            'street' => 'University St.',
            'building_no' => '12',
            'floor' => 4,
            'bathrooms_count' => 1,
            'description' => 'Great unit close to campus',
            'allowed_gender' => 'male',
            'price_per_month' => 1200,
            'price_per_term' => 6000,
            'utility_ids' => [$utility->id],
            'rooms' => [
                [
                    'beds_count' => 2,
                    'AC' => true,
                ],
            ],
        ]);

    $response->assertStatus(201)
        ->assertJsonPath('data.status', 'PENDING');

    $unitId = $response->json('data.id');

    $this->assertDatabaseHas('units', [
        'id' => $unitId,
        'owner_id' => $this->owner->id,
        'city' => 'Minya',
    ]);

    $this->assertDatabaseHas('rooms', [
        'unit_id' => $unitId,
        'beds_count' => 2,
        'AC' => 1,
    ]);

    $this->assertDatabaseHas('beds', [
        'unit_id' => $unitId,
        'price' => 600, // 1200 / 2 beds
    ]);
});

test('owner can update their unit', function () {
    $unit = Unit::factory()->create([
        'owner_id' => $this->owner->id,
        'description' => 'Old description',
    ]);

    $response = $this->actingAs($this->owner)
        ->patchJson("/api/owner/units/{$unit->id}", [
            'description' => 'New description',
        ]);

    $response->assertStatus(200);

    $unit->refresh();
    expect($unit->description)->toBe('New description');
});

test('owner can delete their unit', function () {
    $unit = Unit::factory()->create([
        'owner_id' => $this->owner->id,
    ]);

    $response = $this->actingAs($this->owner)
        ->deleteJson("/api/owner/units/{$unit->id}");

    $response->assertStatus(200);

    $this->assertDatabaseMissing('units', ['id' => $unit->id]);
});

test('owner can store a room in their unit', function () {
    $unit = Unit::factory()->create(['owner_id' => $this->owner->id]);

    $response = $this->actingAs($this->owner)
        ->postJson("/api/owner/units/{$unit->id}/rooms", [
            'room_number' => 2,
            'beds_count' => 2,
            'AC' => false,
            'beds' => [
                ['bed_number' => 1, 'price' => 300],
                ['bed_number' => 2, 'price' => 300],
            ],
        ]);

    $response->assertStatus(201);

    $this->assertDatabaseHas('rooms', [
        'unit_id' => $unit->id,
        'room_number' => 2,
    ]);

    $this->assertDatabaseHas('beds', [
        'unit_id' => $unit->id,
        'price' => 300,
    ]);
});

test('owner cannot delete a room that has active bookings', function () {
    $unit = Unit::factory()->create(['owner_id' => $this->owner->id]);
    $room = Room::factory()->create(['unit_id' => $unit->id]);
    $bed = Bed::factory()->create(['unit_id' => $unit->id, 'room_id' => $room->id]);

    $student = User::factory()->create(['role' => 'user']);
    Booking::create([
        'user_id' => $student->id,
        'unit_id' => $unit->id,
        'room_id' => $room->id,
        'bed_id' => $bed->id,
        'start_date' => now()->toDateString(),
        'end_date' => now()->addMonth()->toDateString(),
        'total_price' => 300,
        'status' => 'PENDING',
    ]);

    $response = $this->actingAs($this->owner)
        ->deleteJson("/api/owner/rooms/{$room->id}");

    $response->assertStatus(422)
        ->assertJson(['status' => false, 'message' => 'Cannot delete a room with active bookings.']);
});

test('owner can retrieve booking requests for their units', function () {
    $unit = Unit::factory()->create(['owner_id' => $this->owner->id]);
    $student = User::factory()->create(['role' => 'user']);
    $booking = Booking::create([
        'user_id' => $student->id,
        'unit_id' => $unit->id,
        'start_date' => now()->toDateString(),
        'end_date' => now()->addMonth()->toDateString(),
        'total_price' => 300,
        'status' => 'PENDING',
    ]);

    $response = $this->actingAs($this->owner)
        ->getJson('/api/owner/requests');

    $response->assertStatus(200)
        ->assertJsonCount(1, 'data')
        ->assertJsonPath('data.0.id', $booking->id);
});

test('owner can approve or reject a booking', function () {
    $unit = Unit::factory()->create(['owner_id' => $this->owner->id]);
    $room = Room::factory()->create(['unit_id' => $unit->id]);
    $bed = Bed::factory()->create(['unit_id' => $unit->id, 'room_id' => $room->id, 'status' => 'booked']);
    $student = User::factory()->create(['role' => 'user']);

    $booking = Booking::create([
        'user_id' => $student->id,
        'unit_id' => $unit->id,
        'room_id' => $room->id,
        'bed_id' => $bed->id,
        'start_date' => now()->toDateString(),
        'end_date' => now()->addMonth()->toDateString(),
        'total_price' => 300,
        'status' => 'PENDING',
    ]);

    // Approve booking
    $responseApprove = $this->actingAs($this->owner)
        ->patchJson("/api/owner/requests/{$booking->id}", [
            'status' => 'APPROVED',
        ]);

    $responseApprove->assertStatus(200);
    $booking->refresh();
    expect($booking->status)->toBe('APPROVED');

    // Reject booking and verify bed is freed
    $responseReject = $this->actingAs($this->owner)
        ->patchJson("/api/owner/requests/{$booking->id}", [
            'status' => 'REJECTED',
        ]);

    $responseReject->assertStatus(200);
    $booking->refresh();
    expect($booking->status)->toBe('REJECTED');

    $bed->refresh();
    expect($bed->status)->toBe('available');
});
