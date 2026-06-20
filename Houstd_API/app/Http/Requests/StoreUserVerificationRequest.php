<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class StoreUserVerificationRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'type' => ['required', 'in:national_id_front,national_id_back,personal_photo'],
            'photo' => ['required', 'file', 'mimes:jpg,jpeg,png,pdf', 'max:5120'],
            'status' => ['nullable', 'in:pending,approved,rejected'],
        ];
    }
}
