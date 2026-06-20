<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class UpdateUnitAvailabilityRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'unit_id' => ['sometimes', 'exists:units,id'],
            'date' => ['sometimes', 'date'],
            'status' => ['sometimes', 'in:available,blocked,booked'],
            'price_override' => ['nullable', 'numeric', 'min:0'],
        ];
    }
}
