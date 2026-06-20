<?php

namespace Database\Factories;

use App\Models\Utility;
use Illuminate\Database\Eloquent\Factories\Factory;

/**
 * @extends Factory<Utility>
 */
class UtilityFactory extends Factory
{
    protected $model = Utility::class;

    public function definition(): array
    {
        return [
            'name' => fake()->word(),
        ];
    }
}
