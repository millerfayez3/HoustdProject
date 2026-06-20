<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class StoreComplaintRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'user_id' => ['required', 'exists:users,id'],
            'unit_id' => ['required', 'exists:units,id'],
            'booking_id' => ['nullable', 'exists:bookings,id'],
            'message' => ['required', 'string'],
            'status' => ['nullable', 'in:open,in_review,closed'],
        ];
    }
}
