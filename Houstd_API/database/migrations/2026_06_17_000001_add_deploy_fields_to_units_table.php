<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::table('units', function (Blueprint $table) {
            if (! Schema::hasColumn('units', 'type')) {
                $table->string('type')->default('apartment')->after('owner_id');
            }

            if (! Schema::hasColumn('units', 'price_per_month')) {
                $table->decimal('price_per_month', 10, 2)->default(0)->after('terms_conditions');
            }

            if (! Schema::hasColumn('units', 'price_per_term')) {
                $table->decimal('price_per_term', 10, 2)->default(0)->after('price_per_month');
            }
        });
    }

    public function down(): void
    {
        Schema::table('units', function (Blueprint $table) {
            foreach (['type', 'price_per_month', 'price_per_term'] as $column) {
                if (Schema::hasColumn('units', $column)) {
                    $table->dropColumn($column);
                }
            }
        });
    }
};
