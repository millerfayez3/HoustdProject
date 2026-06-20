<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class StoreRoomRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'unit_id' => ['required', 'exists:units,id'],
            'room_number' => ['required', 'integer'],
            'beds_count' => ['required', 'integer', 'min:0'],
            'status' => ['nullable', 'in:available,booked'],
        ];
    }
}
