<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class UpdateBedRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'room_id' => ['sometimes', 'exists:rooms,id'],
            'bed_number' => ['sometimes', 'integer'],
            'status' => ['sometimes', 'in:available,booked'],
        ];
    }
}
