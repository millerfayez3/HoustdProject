<?php

namespace Database\Factories;

use App\Models\Bed;
use App\Models\Room;
use App\Models\Unit;
use Illuminate\Database\Eloquent\Factories\Factory;

/**
 * @extends Factory<Bed>
 */
class BedFactory extends Factory
{
    protected $model = Bed::class;

    public function definition(): array
    {
        return [
            'room_id' => Room::factory(),
            'unit_id' => function (array $attributes) {
                if (! empty($attributes['room_id'])) {
                    return Room::find($attributes['room_id'])->unit_id;
                }

                return Unit::factory();
            },
            'bed_number' => fake()->numberBetween(1, 5),
            'status' => fake()->randomElement(['available', 'booked']),
        ];
    }
}
