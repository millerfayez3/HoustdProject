<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class StoreUnitRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'type' => ['required', 'in:apartment,roof,villa'],
            'rooms_count' => ['required', 'integer', 'min:1'],
            'unit_no' => ['required', 'min:1'],
            'city' => ['required', 'string', 'max:255'],
            'area' => ['required', 'string', 'max:255'],
            'street' => ['required', 'string', 'max:255'],
            'latitude' => ['nullable', 'numeric'],
            'longitude' => ['nullable', 'numeric'],
            'building_no' => ['required', 'string', 'max:255'],
            'floor' => ['required', 'integer'],
            'bathrooms_count' => ['required', 'integer', 'min:1'],
            'description' => ['required', 'string'],
            'allowed_gender' => ['required', 'in:male,female,Male,Female'],
            'terms_conditions' => ['nullable', 'string'],
            'price_per_month' => ['required', 'numeric', 'min:0'],
            'price_per_term' => ['required', 'numeric', 'min:0'],
            'photos' => ['sometimes', 'array'],
            'photos.*' => ['file', 'mimes:jpg,jpeg,png,webp,jfif', 'max:5120'],
            'utility_ids' => ['sometimes', 'array'],
            'utility_ids.*' => ['exists:utilities,id'],
            'rooms' => ['required', 'array', 'min:1'],
            'rooms.*.beds_count' => ['required', 'integer', 'min:1'],
            'rooms.*.AC' => ['boolean'],
        ];
    }
}
