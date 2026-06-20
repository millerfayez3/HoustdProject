<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Validation\Rule;

class UpdateUserRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        $userId = $this->route('user')?->id ?? $this->route('user');

        return [
            'role' => ['sometimes', 'in:admin,user,owner'],
            'status' => ['sometimes', 'in:pending,verified,rejected'],
            'name' => ['sometimes', 'string', 'max:255'],
            'email' => [
                'sometimes',
                'string',
                'email',
                'max:255',
                Rule::unique('users', 'email')->ignore($userId),
            ],
            'email_verified_at' => ['nullable', 'date'],
            'password' => ['sometimes', 'string', 'min:8'],
            'gender' => ['sometimes', 'in:male,female'],
            'photo' => ['nullable', 'string', 'max:255'],
            'national_id' => [
                'nullable',
                'string',
                'size:14',
                Rule::unique('users', 'national_id')->ignore($userId),
            ],
        ];
    }
}
