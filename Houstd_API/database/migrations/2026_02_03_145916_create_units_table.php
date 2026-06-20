<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    /**
     * Run the migrations.
     */
    public function up(): void
    {
        Schema::create('units', function (Blueprint $table) {
            $table->id();

            $table->foreignId('owner_id')->constrained('users')->cascadeOnDelete();

            $table->foreignId('city_id')->constrained()->cascadeOnDelete();
            $table->string('area');
            $table->string('street');

            $table->integer('building_no');
            $table->integer('floor');
            $table->string('unit_no');

            $table->integer('rooms_count');
            $table->integer('bathrooms_count');

            $table->text('description');

            $table->enum('allowed_gender', ['male', 'female'])->default('male');
            $table->boolean('available')->default(false);

            $table->enum('status', ['APPROVED', 'REJECTED', 'PENDING'])->default('PENDING');

            $table->timestamps();
        });
    }

    /**
     * Reverse the migrations.
     */
    public function down(): void
    {
        Schema::dropIfExists('units');
    }
};
