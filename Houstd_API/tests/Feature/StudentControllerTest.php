<?php

use App\Models\Bed;
use App\Models\Booking;
use App\Models\Room;
use App\Models\Unit;
use App\Models\User;

beforeEach(function () {
    $this->student = User::factory()->create([
        'role' => 'user',
        'status' => 'verified',
    ]);
});

test('student can retrieve approved and available units', function () {
    // Approved and available unit
    $unit1 = Unit::factory()->create([
        'status' => 'APPROVED',
        'available' => true,
    ]);

    // Pending unit
    $unit2 = Unit::factory()->create([
        'status' => 'PENDING',
        'available' => true,
    ]);

    // Approved but unavailable unit
    $unit3 = Unit::factory()->create([
        'status' => 'APPROVED',
        'available' => false,
    ]);

    $response = $this->actingAs($this->student)
        ->getJson('/api/student/apartments');

    $response->assertStatus(200)
        ->assertJsonCount(1, 'data')
        ->assertJsonPath('data.0.id', $unit1->id);
});

test('student can view a specific unit details and it increments views', function () {
    $unit = Unit::factory()->create([
        'status' => 'APPROVED',
        'available' => true,
        'views' => 10,
    ]);

    $response = $this->actingAs($this->student)
        ->getJson("/api/student/apartments/{$unit->id}");

    $response->assertStatus(200)
        ->assertJsonPath('data.id', $unit->id);

    $unit->refresh();
    expect($unit->views)->toBe(11);
    $this->assertDatabaseHas('unit_views', [
        'unit_id' => $unit->id,
    ]);
});

test('student can book a bed and the bed becomes booked', function () {
    $unit = Unit::factory()->create([
        'status' => 'APPROVED',
        'available' => true,
    ]);
    $room = Room::factory()->create([
        'unit_id' => $unit->id,
        'status' => 'available',
    ]);
    $bed = Bed::factory()->create([
        'unit_id' => $unit->id,
        'room_id' => $room->id,
        'status' => 'available',
        'price' => 500,
    ]);

    $response = $this->actingAs($this->student)
        ->postJson('/api/student/book', [
            'unit_id' => $unit->id,
            'room_id' => $room->id,
            'bed_id' => $bed->id,
            'start_date' => now()->addDays(2)->toDateString(),
            'end_date' => now()->addDays(12)->toDateString(),
            'agreement' => true,
        ]);

    $response->assertStatus(201)
        ->assertJsonPath('data.status', 'PENDING')
        ->assertJsonPath('data.total_price', '500.00');

    $this->assertDatabaseHas('bookings', [
        'user_id' => $this->student->id,
        'unit_id' => $unit->id,
        'bed_id' => $bed->id,
        'status' => 'PENDING',
    ]);

    $bed->refresh();
    expect($bed->status)->toBe('booked');
});

test('student cannot book more than one active bed', function () {
    $unit = Unit::factory()->create(['status' => 'APPROVED', 'available' => true]);
    $room = Room::factory()->create(['unit_id' => $unit->id]);
    $bed1 = Bed::factory()->create(['unit_id' => $unit->id, 'room_id' => $room->id, 'status' => 'available']);
    $bed2 = Bed::factory()->create(['unit_id' => $unit->id, 'room_id' => $room->id, 'status' => 'available']);

    // Create an active booking first
    Booking::create([
        'user_id' => $this->student->id,
        'unit_id' => $unit->id,
        'room_id' => $room->id,
        'bed_id' => $bed1->id,
        'start_date' => now()->addDays(2)->toDateString(),
        'end_date' => now()->addDays(12)->toDateString(),
        'total_price' => 300,
        'agreement' => true,
        'status' => 'PENDING',
    ]);

    $response = $this->actingAs($this->student)
        ->postJson('/api/student/book', [
            'unit_id' => $unit->id,
            'room_id' => $room->id,
            'bed_id' => $bed2->id,
            'start_date' => now()->addDays(2)->toDateString(),
            'end_date' => now()->addDays(12)->toDateString(),
            'agreement' => true,
        ]);

    $response->assertStatus(422)
        ->assertJson(['status' => false]);
});

test('student can cancel a pending booking and the bed becomes available', function () {
    $unit = Unit::factory()->create();
    $room = Room::factory()->create(['unit_id' => $unit->id]);
    $bed = Bed::factory()->create(['unit_id' => $unit->id, 'room_id' => $room->id, 'status' => 'booked']);

    $booking = Booking::create([
        'user_id' => $this->student->id,
        'unit_id' => $unit->id,
        'room_id' => $room->id,
        'bed_id' => $bed->id,
        'start_date' => now()->addDays(2)->toDateString(),
        'end_date' => now()->addDays(12)->toDateString(),
        'total_price' => 300,
        'agreement' => true,
        'status' => 'PENDING',
    ]);

    $response = $this->actingAs($this->student)
        ->deleteJson("/api/student/book/{$booking->id}");

    $response->assertStatus(200);
    $this->assertDatabaseMissing('bookings', ['id' => $booking->id]);

    $bed->refresh();
    expect($bed->status)->toBe('available');
});

test('student can pay for their booking', function () {
    $unit = Unit::factory()->create();
    $room = Room::factory()->create(['unit_id' => $unit->id]);
    $bed = Bed::factory()->create(['unit_id' => $unit->id, 'room_id' => $room->id]);

    $booking = Booking::create([
        'user_id' => $this->student->id,
        'unit_id' => $unit->id,
        'room_id' => $room->id,
        'bed_id' => $bed->id,
        'start_date' => now()->addDays(2)->toDateString(),
        'end_date' => now()->addDays(12)->toDateString(),
        'total_price' => 450,
        'agreement' => true,
        'status' => 'PENDING',
    ]);

    $response = $this->actingAs($this->student)
        ->postJson("/api/student/bookings/{$booking->id}/pay", [
            'payment_method' => 'wallet',
            'transaction_id' => 'TXN123456',
        ]);

    $response->assertStatus(200)
        ->assertJsonPath('data.payment.payment_method', 'wallet')
        ->assertJsonPath('data.payment.status', 'paid');

    $this->assertDatabaseHas('payments', [
        'booking_id' => $booking->id,
        'payment_method' => 'wallet',
        'status' => 'paid',
        'transaction_id' => 'TXN123456',
    ]);
});

test('student can only rate a unit they have booked and was approved', function () {
    $unit = Unit::factory()->create(['status' => 'APPROVED', 'available' => true]);

    // Try rating without approved booking
    $response1 = $this->actingAs($this->student)
        ->postJson("/api/student/rate/{$unit->id}", [
            'rating' => 5,
            'comment' => 'Great!',
        ]);
    $response1->assertStatus(403);

    // Create approved booking
    Booking::create([
        'user_id' => $this->student->id,
        'unit_id' => $unit->id,
        'start_date' => now()->toDateString(),
        'end_date' => now()->addMonth()->toDateString(),
        'total_price' => 300,
        'status' => 'APPROVED',
    ]);

    $response2 = $this->actingAs($this->student)
        ->postJson("/api/student/rate/{$unit->id}", [
            'rating' => 5,
            'comment' => 'Great place!',
        ]);

    $response2->assertStatus(200);
    $this->assertDatabaseHas('reviews', [
        'user_id' => $this->student->id,
        'unit_id' => $unit->id,
        'rating' => 5,
        'comment' => 'Great place!',
    ]);
});

test('student can toggle favorite and retrieve favorites', function () {
    $unit = Unit::factory()->create(['status' => 'APPROVED', 'available' => true]);

    // Add to favorites
    $response1 = $this->actingAs($this->student)
        ->postJson("/api/student/favorites/{$unit->id}");
    $response1->assertStatus(200)->assertJson(['message' => 'Added to favorites']);
    $this->assertDatabaseHas('favorites', [
        'user_id' => $this->student->id,
        'unit_id' => $unit->id,
    ]);

    // Fetch favorites
    $response2 = $this->actingAs($this->student)
        ->getJson('/api/student/favorites');
    $response2->assertStatus(200)
        ->assertJsonCount(1, 'data')
        ->assertJsonPath('data.0.id', $unit->id);

    // Remove from favorites
    $response3 = $this->actingAs($this->student)
        ->postJson("/api/student/favorites/{$unit->id}");
    $response3->assertStatus(200)->assertJson(['message' => 'Removed from favorites']);
    $this->assertDatabaseMissing('favorites', [
        'user_id' => $this->student->id,
        'unit_id' => $unit->id,
    ]);
});

test('student can update preferences', function () {
    $response = $this->actingAs($this->student)
        ->postJson('/api/student/preferences', [
            'preferences' => ['wifi', 'AC', 'near_university'],
        ]);

    $response->assertStatus(200);

    $this->student->refresh();
    expect($this->student->preferences)->toBe(['wifi', 'AC', 'near_university']);
});
