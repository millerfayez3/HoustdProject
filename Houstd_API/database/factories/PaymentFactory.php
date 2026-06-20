<?php

namespace Database\Factories;

use App\Models\Booking;
use App\Models\Payment;
use Illuminate\Database\Eloquent\Factories\Factory;

/**
 * @extends Factory<Payment>
 */
class PaymentFactory extends Factory
{
    protected $model = Payment::class;

    public function definition(): array
    {
        return [
            'booking_id' => Booking::factory(),
            'payment_method' => fake()->randomElement(['instapay', 'wallet']),
            'amount' => fake()->randomFloat(2, 100, 5000),
            'status' => fake()->randomElement(['pending', 'paid', 'failed']),
            'transaction_id' => fake()->optional()->uuid(),
        ];
    }
}
