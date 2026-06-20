<?php

namespace Database\Factories;

use App\Models\Booking;
use App\Models\Unit;
use App\Models\User;
use Illuminate\Database\Eloquent\Factories\Factory;

/**
 * @extends Factory<Booking>
 */
class BookingFactory extends Factory
{
    protected $model = Booking::class;

    public function definition(): array
    {
        $start = fake()->dateTimeBetween('-1 month', '+1 month');
        $end = (clone $start)->modify('+' . fake()->numberBetween(1, 30) . ' days');

        return [
            'unit_id' => Unit::factory(),
            'user_id' => User::factory(),
            'room_id' => null,
            'bed_id' => null,
            'start_date' => $start->format('Y-m-d'),
            'end_date' => $end->format('Y-m-d'),
            'total_price' => fake()->randomFloat(2, 200, 10000),
            'status' => fake()->randomElement(['PENDING', 'APPROVED', 'REJECTED']),
        ];
    }
}
