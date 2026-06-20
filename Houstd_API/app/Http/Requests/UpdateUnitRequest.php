<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class UpdateUnitRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'type' => ['sometimes', 'in:apartment,roof,villa'],
            'city' => ['sometimes', 'string', 'max:255'],
            'area' => ['sometimes', 'nullable', 'string', 'max:255'],
            'street' => ['sometimes', 'nullable', 'string', 'max:255'],
            'latitude' => ['sometimes', 'nullable', 'numeric'],
            'longitude' => ['sometimes', 'nullable', 'numeric'],
            'building_no' => ['sometimes', 'nullable', 'string', 'max:255'],
            'floor' => ['sometimes', 'nullable', 'integer'],
            'unit_no' => ['sometimes', 'nullable', 'string', 'max:255'],
            'rooms_count' => ['sometimes', 'integer', 'min:1'],
            'bathrooms_count' => ['sometimes', 'integer', 'min:0'],
            'description' => ['sometimes', 'nullable', 'string'],
            'terms_conditions' => ['sometimes', 'nullable', 'string'],
            'price_per_month' => ['sometimes', 'numeric', 'min:0'],
            'price_per_term' => ['sometimes', 'numeric', 'min:0'],
        ];
    }
}
