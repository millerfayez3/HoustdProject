<?php

namespace Database\Factories;

use App\Models\Unit;
use App\Models\UnitPhoto;
use Illuminate\Database\Eloquent\Factories\Factory;

/**
 * @extends Factory<UnitPhoto>
 */
class UnitPhotoFactory extends Factory
{
    protected $model = UnitPhoto::class;

    public function definition(): array
    {
        return [
            'unit_id' => Unit::factory(),
            'photo_path' => 'unit_photos/' . fake()->uuid() . '.jpg',
            'is_main' => fake()->boolean(),
        ];
    }
}
