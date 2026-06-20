<?php

namespace Database\Factories;

use App\Models\Room;
use App\Models\Unit;
use Illuminate\Database\Eloquent\Factories\Factory;

/**
 * @extends Factory<Room>
 */
class RoomFactory extends Factory
{
    protected $model = Room::class;

    public function definition(): array
    {
        return [
            'unit_id' => Unit::factory(),
            'room_number' => fake()->numberBetween(1, 50),
            'beds_count' => fake()->numberBetween(1, 6),
            'status' => fake()->randomElement(['available', 'booked']),
        ];
    }
}
