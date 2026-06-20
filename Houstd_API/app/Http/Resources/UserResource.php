<?php

namespace App\Http\Resources;

use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/**
 * @mixin \App\Models\User
 */
class UserResource extends JsonResource
{
    /**
     * @return array<string, mixed>
     */
    public function toArray(Request $request): array
    {
        return [
            'id' => $this->id,
            'name' => $this->name,
            'email' => $this->email,
            'phone' => $this->phone,
            'role' => $this->role,
            'gender' => $this->gender,
            'status' => $this->status,
            'photo' => $this->photo,
            'signature' => $this->signature,
            'id_front' => $this->id_front,
            'id_back' => $this->id_back,
            'email_verified_at' => $this->email_verified_at,
        ];
    }
}
