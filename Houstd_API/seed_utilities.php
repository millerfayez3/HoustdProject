<?php

require __DIR__.'/vendor/autoload.php';
$app = require_once __DIR__.'/bootstrap/app.php';
$kernel = $app->make(Illuminate\Contracts\Console\Kernel::class);
$kernel->bootstrap();

$utilities = ['WiFi', 'Air Conditioning', 'Heating', 'Washing Machine', 'TV', 'Gym', 'Pool'];
foreach ($utilities as $name) {
    \App\Models\Utility::firstOrCreate(['name' => $name]);
}
echo "Utilities seeded successfully.\n";
