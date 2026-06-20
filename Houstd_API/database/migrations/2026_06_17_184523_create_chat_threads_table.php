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
        Schema::create('chat_threads', function (Blueprint $table) {
            $table->id();
            $table->foreignId('participant_1_id')->constrained('users')->cascadeOnDelete();
            $table->foreignId('participant_2_id')->nullable()->constrained('users')->cascadeOnDelete();
            $table->enum('type', ['bot', 'support', 'direct'])->default('direct');
            $table->timestamps();
        });
    }

    /**
     * Reverse the migrations.
     */
    public function down(): void
    {
        Schema::dropIfExists('chat_threads');
    }
};
