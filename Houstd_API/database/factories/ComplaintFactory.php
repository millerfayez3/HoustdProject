<?php

namespace Database\Factories;

use App\Models\Booking;
use App\Models\Complaint;
use App\Models\Unit;
use App\Models\User;
use Illuminate\Database\Eloquent\Factories\Factory;

/**
 * @extends Factory<Complaint>
 */
class ComplaintFactory extends Factory
{
    protected $model = Complaint::class;

    public function definition(): array
    {
        return [
            'user_id' => User::factory(),
            'unit_id' => Unit::factory(),
            'booking_id' => fake()->boolean(30) ? Booking::factory() : null,
            'message' => fake()->paragraph(),
            'status' => fake()->randomElement(['open', 'in_review', 'closed']),
        ];
    }
}
