<?php

namespace Database\Factories;

use App\Models\Unit;
use App\Models\User;
use Illuminate\Database\Eloquent\Factories\Factory;

/**
 * @extends Factory<Unit>
 */
class UnitFactory extends Factory
{
    protected $model = Unit::class;

    public function definition(): array
    {
        return [
            'owner_id' => User::factory()->state(['role' => 'owner']),
            'city' => fake()->city(),
            'type' => fake()->randomElement(['Apartment', 'House', 'Studio']),
            'area' => fake()->streetName(),
            'street' => fake()->streetName(),
            'building_no' => fake()->buildingNumber(),
            'floor' => fake()->numberBetween(0, 20),
            'unit_no' => fake()->numberBetween(1, 99),
            'bathrooms_count' => fake()->numberBetween(1, 4),
            'rooms_count' => fake()->numberBetween(2, 4),
            'description' => fake()->paragraph(),
            'price_per_month' => fake()->randomFloat(2, 500, 5000),
            'allowed_gender' => fake()->randomElement(['male', 'female', 'both']),
            'status' => fake()->randomElement(['APPROVED', 'REJECTED', 'PENDING']),
            'available' => fake()->boolean(60),
        ];
    }
}
