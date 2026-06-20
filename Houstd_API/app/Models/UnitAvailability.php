<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

class UnitAvailability extends Model
{
    use HasFactory;

    protected $table = 'unit_availability';
    public $timestamps = false;

    protected $fillable = [
        'unit_id',
        'date',
        'status',
        'price_override',
    ];

    protected $casts = [
        'date' => 'date',
        'price_override' => 'decimal:2',
    ];

    public function unit(): BelongsTo
    {
        return $this->belongsTo(Unit::class);
    }
}
