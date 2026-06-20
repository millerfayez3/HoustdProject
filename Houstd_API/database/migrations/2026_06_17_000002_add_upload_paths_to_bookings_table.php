<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::table('bookings', function (Blueprint $table) {
            if (! Schema::hasColumn('bookings', 'signature_path')) {
                $table->string('signature_path')->nullable()->after('agreement');
            }

            if (! Schema::hasColumn('bookings', 'id_front_path')) {
                $table->string('id_front_path')->nullable()->after('signature_path');
            }

            if (! Schema::hasColumn('bookings', 'id_back_path')) {
                $table->string('id_back_path')->nullable()->after('id_front_path');
            }
        });
    }

    public function down(): void
    {
        Schema::table('bookings', function (Blueprint $table) {
            foreach (['signature_path', 'id_front_path', 'id_back_path'] as $column) {
                if (Schema::hasColumn('bookings', $column)) {
                    $table->dropColumn($column);
                }
            }
        });
    }
};
