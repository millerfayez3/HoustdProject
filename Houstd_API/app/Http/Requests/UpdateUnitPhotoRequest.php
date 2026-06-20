<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class UpdateUnitPhotoRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'unit_id' => ['sometimes', 'exists:units,id'],
            'photo_path' => ['sometimes', 'string', 'max:255'],
            'is_main' => ['boolean'],
        ];
    }
}
