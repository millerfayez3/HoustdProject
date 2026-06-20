<?php

namespace Database\Factories;

use App\Models\User;
use App\Models\UserVerification;
use Illuminate\Database\Eloquent\Factories\Factory;

/**
 * @extends Factory<UserVerification>
 */
class UserVerificationFactory extends Factory
{
    protected $model = UserVerification::class;

    public function definition(): array
    {
        return [
            'user_id' => User::factory(),
            'type' => fake()->randomElement(['national_id_front', 'national_id_back', 'personal_photo']),
            'photo_path' => 'verifications/' . fake()->uuid() . '.jpg',
            'status' => fake()->randomElement(['pending', 'approved', 'rejected']),
        ];
    }
}
