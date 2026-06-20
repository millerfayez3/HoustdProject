<?php

require __DIR__.'/vendor/autoload.php';
$app = require_once __DIR__.'/bootstrap/app.php';
$kernel = $app->make(Illuminate\Contracts\Console\Kernel::class);
$kernel->bootstrap();

$response = Illuminate\Support\Facades\Http::post('http://127.0.0.1:8000/api/login', [
    'email' => 'admin@example.com',
    'password' => 'password',
]);
$token = $response->json('token');
echo 'TOKEN: '.$token."\n";

$adminUnitsResponse = Illuminate\Support\Facades\Http::withToken($token)->get('http://127.0.0.1:8000/api/admin/units/5');
echo 'STATUS: '.$adminUnitsResponse->status()."\n";
echo 'BODY: '.$adminUnitsResponse->body()."\n";
