<?php

$data = json_encode(['email' => 'owner@example.com', 'password' => 'password']);
$opts = ['http' => ['method' => 'POST', 'header' => "Content-Type: application/json\r\n", 'content' => $data]];
$ctx = stream_context_create($opts);
$login = file_get_contents('http://127.0.0.1:8000/api/login', false, $ctx);
$token = json_decode($login)->token;

$opts2 = ['http' => ['method' => 'GET', 'header' => "Authorization: Bearer $token\r\n"]];
$ctx2 = stream_context_create($opts2);
$notifs = file_get_contents('http://127.0.0.1:8000/api/notifications', false, $ctx2);
echo $notifs;
