<?php

namespace App\Http\Resources;

use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;
use Illuminate\Support\Facades\Storage;

class UnitResource extends JsonResource
{
    public function toArray(Request $request): array
    {
        $mainPhotoPath = null;
        if ($this->relationLoaded('photos') && $this->photos->isNotEmpty()) {
            $mainPhotoPath = $this->photos->firstWhere('is_main', true)?->photo_path
                ?? $this->photos->first()?->photo_path;
        } else {
            $mainPhotoPath = $this->photos()->where('is_main', true)->first()?->photo_path
                ?? $this->photos()->first()?->photo_path;
        }

        return [
            'id' => $this->id,
            'ownerId' => (string) $this->owner_id,
            'ownerName' => $this->owner?->name,
            'ownerSignature' => $this->publicUrl($this->owner?->signature),
            'type' => $this->type,
            'title' => $this->city.' - '.$this->street,
            'address' => $this->area.', '.$this->street
                .', Building '.$this->building_no
                .', Floor '.$this->floor,
            'latitude' => $this->latitude,
            'longitude' => $this->longitude,
            'price_per_month' => $this->price_per_month,
            'price_per_term' => $this->price_per_term,
            'beds' => $this->rooms_count,
            'bathrooms_count' => $this->bathrooms_count,
            'imageUrl' => $this->publicUrl($mainPhotoPath),
            'images' => $this->whenLoaded('photos', function () {
                return $this->photos->map(fn ($p) => $this->publicUrl($p->photo_path))->filter()->values()->all();
            }, []),
            'description' => $this->description ?? '',
            'terms_conditions' => $this->terms_conditions,
            'status' => strtoupper((string) $this->status),
            'createdAt' => $this->created_at?->timestamp,
            'rating' => round((float) ($this->reviews()->avg('rating') ?? 0), 1),
            'comment' => $this->reviews()->latest()->first()?->comment ?? '',
            'is_favorite' => $request->user() ? $this->favorites()->where('user_id', $request->user()->id)->exists() : false,
            'allowed_gender' => $this->allowed_gender,
            'delete_requested' => (bool) $this->delete_requested,

            'rooms' => $this->whenLoaded('rooms', function () {
                return $this->rooms->map(fn ($room) => [
                    'id' => $room->id,
                    'room_number' => $room->room_number,
                    'AC' => (bool)$room->AC,
                    'beds' => $room->relationLoaded('beds')
                        ? $room->beds->map(fn ($bed) => [
                            'id' => $bed->id,
                            'bed_number' => $bed->bed_number,
                            'price' => $bed->price,
                            'status' => $bed->status,
                        ])->values()->all()
                        : [],
                ])->values()->all();
            }),

            'utilities' => $this->whenLoaded('utilities', function () {
                return $this->utilities->map(fn ($u) => $u->name)->values()->all();
            }, []),

            'reviews' => $this->whenLoaded('reviews', function () {
                return $this->reviews->map(fn ($r) => [
                    'id' => $r->id,
                    'unit_id' => $r->unit_id,
                    'user_id' => $r->user_id,
                    'rating' => $r->rating,
                    'comment' => $r->comment,
                    'user' => [
                        'id' => $r->user?->id,
                        'name' => $r->user?->name,
                    ]
                ])->values()->all();
            }),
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
