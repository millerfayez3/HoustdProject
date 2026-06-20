<?php

declare(strict_types=1);
return [
    'api_key' => env('GEMINI_API_KEY'),
    'baseUrl' => 'https://generativelanguage.googleapis.com/v1beta', 
    'model' => 'gemini-3-flash-preview', 
];