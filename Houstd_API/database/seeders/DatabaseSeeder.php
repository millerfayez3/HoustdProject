<?php

namespace Database\Seeders;

use App\Models\Bed;
use App\Models\Booking;
use App\Models\City;
use App\Models\Complaint;
use App\Models\Favorite;
use App\Models\Notification;
use App\Models\Payment;
use App\Models\Review;
use App\Models\Room;
use App\Models\Unit;
use App\Models\UnitAvailability;
use App\Models\UnitPhoto;
use App\Models\User;
use App\Models\UserVerification;
use App\Models\Utility;
use Illuminate\Database\Console\Seeds\WithoutModelEvents;
use Illuminate\Database\Seeder;
use Illuminate\Support\Carbon;

class DatabaseSeeder extends Seeder
{
    use WithoutModelEvents;

    /**
     * Seed the application's database.
     */
    public function run(): void
    {
        $cities = City::factory(5)->create();
        $utilities = Utility::factory(6)->create();

        User::factory()->create([
            'name' => 'Admin User',
            'email' => 'admin@example.com',
            'role' => 'admin',
            'status' => 'verified',
            
        ]);

        $owners = User::factory(5)->create([
            'role' => 'owner',
            'status' => 'verified',
        ]);

        $users = User::factory(20)->create([
            'role' => 'user',
            'status' => 'verified',
        ]);

        $units = collect();
        foreach ($owners as $owner) {
            $ownerUnits = Unit::factory(random_int(2, 4))->create([
                'owner_id' => $owner->id,
                'city_id' => $cities->random()->id,
            ]);
            $units = $units->merge($ownerUnits);
        }

        foreach ($units as $unit) {
            $unit->utilities()->sync(
                $utilities->random(random_int(1, 3))->pluck('id')->all()
            );

            UnitPhoto::factory()->create([
                'unit_id' => $unit->id,
                'is_main' => true,
            ]);
            UnitPhoto::factory(random_int(1, 3))->create([
                'unit_id' => $unit->id,
                'is_main' => false,
            ]);

            $roomCount = random_int(1, 3);
            for ($i = 1; $i <= $roomCount; $i++) {
                $bedsCount = random_int(1, 4);
                $room = Room::factory()->create([
                    'unit_id' => $unit->id,
                    'room_number' => $i,
                    'beds_count' => $bedsCount,
                ]);

                Bed::factory($bedsCount)->create([
                    'room_id' => $room->id,
                ]);
            }

            for ($d = 0; $d < 10; $d++) {
                UnitAvailability::factory()->create([
                    'unit_id' => $unit->id,
                    'date' => Carbon::today()->addDays($d)->toDateString(),
                ]);
            }
        }

        $bookings = collect();
        for ($i = 0; $i < 20; $i++) {
            $unit = $units->random();
            $booking = Booking::factory()->create([
                'unit_id' => $unit->id,
                'user_id' => $users->random()->id,
                'room_id' => null,
                'bed_id' => null,
            ]);
            $bookings->push($booking);
        }

        foreach ($bookings->random(min(10, $bookings->count())) as $booking) {
            Payment::factory()->create([
                'booking_id' => $booking->id,
                'amount' => $booking->total_price,
            ]);
        }

        $reviewPairs = [];
        $targetReviews = min(30, $units->count() * $users->count());
        $tries = 0;
        while (count($reviewPairs) < $targetReviews && $tries < $targetReviews * 3) {
            $unit = $units->random();
            $user = $users->random();
            $key = $unit->id . '-' . $user->id;
            if (!isset($reviewPairs[$key])) {
                Review::factory()->create([
                    'unit_id' => $unit->id,
                    'user_id' => $user->id,
                ]);
                $reviewPairs[$key] = true;
            }
            $tries++;
        }

        $favoritePairs = [];
        $targetFavorites = min(40, $units->count() * $users->count());
        $tries = 0;
        while (count($favoritePairs) < $targetFavorites && $tries < $targetFavorites * 3) {
            $unit = $units->random();
            $user = $users->random();
            $key = $unit->id . '-' . $user->id;
            if (!isset($favoritePairs[$key])) {
                Favorite::factory()->create([
                    'unit_id' => $unit->id,
                    'user_id' => $user->id,
                ]);
                $favoritePairs[$key] = true;
            }
            $tries++;
        }

        for ($i = 0; $i < 50; $i++) {
            Notification::factory()->create([
                'user_id' => $users->random()->id,
            ]);
        }

        for ($i = 0; $i < 15; $i++) {
            $useBooking = random_int(0, 1) === 1 && $bookings->isNotEmpty();
            if ($useBooking) {
                $booking = $bookings->random();
                Complaint::factory()->create([
                    'user_id' => $booking->user_id,
                    'unit_id' => $booking->unit_id,
                    'booking_id' => $booking->id,
                ]);
            } else {
                Complaint::factory()->create([
                    'user_id' => $users->random()->id,
                    'unit_id' => $units->random()->id,
                    'booking_id' => null,
                ]);
            }
        }

        foreach ($owners as $owner) {
            UserVerification::factory(3)->create([
                'user_id' => $owner->id,
            ]);
        }
    }
}
