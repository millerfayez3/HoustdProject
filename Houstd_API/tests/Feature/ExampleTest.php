<?php

test('the application returns a successful response', function () {
    $response = $this->get('/api/cities');

    $response->assertStatus(200);
});
