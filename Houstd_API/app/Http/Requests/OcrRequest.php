<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class OcrRequest extends FormRequest
{
    /**
     * Determine if the user is authorized to make this request.
     */
    public function authorize(): bool
    {
        return true;
    }

    /**
     * Get the validation rules that apply to the request.
     *
     * @return array<string, \Illuminate\Contracts\Validation\ValidationRule|array<mixed>|string>
     */
    public function rules(): array
    {
        return [
            'image' => 'required|file|mimes:jpg,jpeg,png|max:5120', // max 5MB
            'lang'  => 'nullable|string|in:eng,ara', // اختياري
        ];
    }
    public function messages(): array
    {
        return [
            'image.required' => 'Image is required',
            'image.mimes'    => 'Allowed formats: jpg, jpeg, png',
            'image.max'      => 'Max size is 5MB',
            'lang.in'        => 'Language must be eng or ara',
        ];
    }
}
