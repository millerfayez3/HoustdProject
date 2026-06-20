<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class UpdateUserVerificationRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'user_id' => ['sometimes', 'exists:users,id'],
            'type' => ['sometimes', 'in:national_id_front,national_id_back,personal_photo'],
            'photo_path' => ['sometimes', 'string', 'max:255'],
            'status' => ['sometimes', 'in:pending,approved,rejected'],
        ];
    }
}
