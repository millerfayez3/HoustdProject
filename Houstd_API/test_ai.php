<?php

require 'vendor/autoload.php';
$app = require_once 'bootstrap/app.php';
$kernel = $app->make(Illuminate\Contracts\Console\Kernel::class);
$kernel->bootstrap();

$request = Illuminate\Http\Request::create('/api/student/apartments/ai-search', 'POST', ['query' => 'apartment under 12000 in Minya']);
$controller = new App\Http\Controllers\Student\StudentController();
$response = $controller->aiSearch($request);
echo json_encode($response->getData(), JSON_PRETTY_PRINT);
