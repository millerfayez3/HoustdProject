<?php

namespace App\Http\Resources;

use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;
use Illuminate\Support\Facades\Storage;

class BookingResource extends JsonResource
{
    public function toArray(Request $request): array
    {
        return [
            'id' => $this->id,
            'status' => $this->status,
            'start_date' => $this->start_date,
            'end_date' => $this->end_date,
            'total_price' => $this->total_price,
            'agreement' => $this->agreement,
            'signature_path' => $this->publicUrl($this->signature_path),
            'id_front_path' => $this->publicUrl($this->id_front_path),
            'id_back_path' => $this->publicUrl($this->id_back_path),

            'user' => $this->whenLoaded('user', fn () => [
                'id' => $this->user->id,
                'name' => $this->user->name,
                'email' => $this->user->email,
                'phone' => $this->user->phone,
                'role' => $this->user->role,
            ]),

            'unit' => $this->whenLoaded('unit', fn () => [
                'id' => $this->unit->id,
                'owner_id' => $this->unit->owner_id,
                'owner_name' => optional($this->unit->owner)->name,
                'area' => $this->unit->area,
                'street' => $this->unit->street,
                'building_no' => $this->unit->building_no,
                'floor' => $this->unit->floor,
                'unit_no' => $this->unit->unit_no,
                'allowed_gender' => $this->unit->allowed_gender,
                'main_photo' => $this->publicUrl(optional($this->unit->photos?->firstWhere('is_main', true))->photo_path
                    ?? $this->unit->photos?->first()?->photo_path),
            ]),

            'room' => $this->whenLoaded('room', fn () => [
                'id' => $this->room->id,
                'room_number' => $this->room->room_number,
                'AC' => $this->room->AC,
            ]),

            'bed' => $this->whenLoaded('bed', fn () => [
                'id' => $this->bed->id,
                'bed_number' => $this->bed->bed_number,
                'price' => $this->bed->price,
            ]),

            'payment' => $this->when(
                $this->relationLoaded('payment'),
                fn () => $this->payment === null ? null : [
                    'id' => $this->payment->id,
                    'amount' => $this->payment->amount,
                    'payment_method' => $this->payment->payment_method,
                    'status' => $this->payment->status,
                    'transaction_id' => $this->payment->transaction_id,
                    'paid_at' => $this->payment->updated_at,
                ]
            ),

            'created_at' => $this->created_at,
        ];
    }

    private function publicUrl(?string $path): ?string
    {
        if ($path === null || $path === '') {
            return null;
        }
        if (str_starts_with($path, 'http://') || str_starts_with($path, 'https://')) {
            return $path;
        }

        return Storage::disk('public')->url($path);
    }
}
