<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class UpdateRoomRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'unit_id' => ['sometimes', 'exists:units,id'],
            'room_number' => ['sometimes', 'integer'],
            'beds_count' => ['sometimes', 'integer', 'min:0'],
            'status' => ['sometimes', 'in:available,booked'],
            'beds' => ['sometimes', 'array'],
            'beds.*.bed_number' => ['required_with:beds', 'integer'],
            'beds.*.price' => ['required_with:beds', 'numeric', 'min:0'],
            'beds.*.status' => ['sometimes', 'in:available,booked'],
        ];
    }
}
