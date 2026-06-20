<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class UpdatePaymentRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'booking_id' => ['sometimes', 'exists:bookings,id'],
            'payment_method' => ['sometimes', 'in:cash,visa,wallet'],
            'amount' => ['sometimes', 'numeric', 'min:0'],
            'status' => ['sometimes', 'in:pending,paid,failed'],
            'transaction_id' => ['nullable', 'string', 'max:255'],
        ];
    }
}
