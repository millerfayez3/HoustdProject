<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Validation\Rules\Password;

class StoreUserRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'role' => ['required', 'in:user,owner'],
            'name' => ['required', 'string', 'max:255'],
            'email' => ['required', 'string', 'email', 'max:255', 'unique:users,email'],
            'password' => ['required', 'confirmed', Password::default()
                ->letters()->min(8)->mixedCase()->numbers()->symbols()],
            'gender' => ['required', 'in:male,female'],
            'phone' => ['required', 'string', 'max:32', 'unique:users,phone'],
            'signature' => ['required_if:role,owner', 'nullable', 'file', 'mimes:png,jpg,jpeg'],
            'id_front' => ['required_if:role,owner', 'nullable', 'file', 'mimes:png,jpg,jpeg'],
            'id_back' => ['required_if:role,owner', 'nullable', 'file', 'mimes:png,jpg,jpeg'],
        ];
    }
}
