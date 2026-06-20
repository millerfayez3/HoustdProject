<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class StoreUnitAvailabilityRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'unit_id' => ['required', 'exists:units,id'],
            'date' => ['required', 'date'],
            'status' => ['nullable', 'in:available,blocked,booked'],
            'price_override' => ['nullable', 'numeric', 'min:0'],
        ];
    }
}
