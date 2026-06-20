<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;
use Illuminate\Database\Eloquent\Relations\BelongsToMany;
use Illuminate\Database\Eloquent\Relations\HasMany;

/**
 * @property int $id
 * @property int $owner_id
 * @property int $city_id
 * @property string $area
 * @property string $street
 * @property int $building_no
 * @property int $floor
 * @property string $unit_no
 * @property int $rooms_count
 * @property int $bathrooms_count
 * @property string $description
 * @property string|null $terms_conditions
 * @property float $price_per_month
 * @property float $price_per_term
 * @property string $status
 */
class Unit extends Model
{
    use HasFactory;

    protected $fillable = [
        'owner_id',
        'rooms_count',
        'type',
        'city',
        'area',
        'street',
        'latitude',
        'longitude',
        'building_no',
        'floor',
        'unit_no',
        'bathrooms_count',
        'description',
        'terms_conditions',
        'price_per_month',
        'price_per_term',
        'status',
        'available',
        'views',
        'allowed_gender',
        'delete_requested',
    ];

    protected $casts = [
        'price_per_month' => 'decimal:2',
        'available' => 'boolean',
        'delete_requested' => 'boolean',
    ];

    public function owner(): BelongsTo
    {
        return $this->belongsTo(User::class, 'owner_id');
    }

    public function photos(): HasMany
    {
        return $this->hasMany(UnitPhoto::class);
    }

    public function rooms(): HasMany
    {
        return $this->hasMany(Room::class);
    }

    public function bookings(): HasMany
    {
        return $this->hasMany(Booking::class);
    }

    public function reviews(): HasMany
    {
        return $this->hasMany(Review::class);
    }

    public function favorites(): HasMany
    {
        return $this->hasMany(Favorite::class);
    }

    public function availability(): HasMany
    {
        return $this->hasMany(UnitAvailability::class);
    }

    public function complaints(): HasMany
    {
        return $this->hasMany(Complaint::class);
    }

    public function utilities(): BelongsToMany
    {
        return $this->belongsToMany(Utility::class, 'unit_utility');
    }
}
