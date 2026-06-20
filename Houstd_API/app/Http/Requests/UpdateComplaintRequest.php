<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class UpdateComplaintRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'user_id' => ['sometimes', 'exists:users,id'],
            'unit_id' => ['sometimes', 'exists:units,id'],
            'booking_id' => ['nullable', 'exists:bookings,id'],
            'message' => ['sometimes', 'string'],
            'status' => ['sometimes', 'in:open,in_review,closed'],
        ];
    }
}
