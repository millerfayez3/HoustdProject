<?php

namespace Database\Factories;

use App\Models\Unit;
use App\Models\UnitAvailability;
use Illuminate\Database\Eloquent\Factories\Factory;

/**
 * @extends Factory<UnitAvailability>
 */
class UnitAvailabilityFactory extends Factory
{
    protected $model = UnitAvailability::class;

    public function definition(): array
    {
        return [
            'unit_id' => Unit::factory(),
            'date' => fake()->date(),
            'status' => fake()->randomElement(['available', 'blocked', 'booked']),
            'price_override' => fake()->optional()->randomFloat(2, 100, 20000),
        ];
    }
}
