<?php

use App\Models\ChatMessage;
use App\Models\ChatThread;
use App\Models\User;

beforeEach(function () {
    $this->user = User::factory()->create([
        'role' => 'user',
        'status' => 'verified',
    ]);
});

test('user can start a bot chat and get a greeting', function () {
    $response = $this->actingAs($this->user)
        ->postJson('/api/chat/bot');

    $response->assertStatus(200)
        ->assertJsonStructure(['status', 'data' => ['thread_id']]);

    $threadId = $response->json('data.thread_id');

    $this->assertDatabaseHas('chat_threads', [
        'id' => $threadId,
        'participant_1_id' => $this->user->id,
        'participant_2_id' => null,
        'type' => 'bot',
    ]);

    $this->assertDatabaseHas('chat_messages', [
        'chat_thread_id' => $threadId,
        'sender_id' => null, // null is bot
    ]);
});

test('user can send message to bot and get replies', function () {
    $thread = ChatThread::create([
        'participant_1_id' => $this->user->id,
        'participant_2_id' => null,
        'type' => 'bot',
    ]);

    $response = $this->actingAs($this->user)
        ->postJson("/api/chat/threads/{$thread->id}/message", [
            'text' => 'How much is the rent?',
        ]);

    $response->assertStatus(200)
        ->assertJsonStructure(['status', 'message', 'data', 'bot_reply', 'action']);

    $this->assertDatabaseHas('chat_messages', [
        'chat_thread_id' => $thread->id,
        'sender_id' => $this->user->id,
        'text' => 'How much is the rent?',
    ]);

    // Bot reply should exist
    expect($response->json('bot_reply'))->not->toBeNull();
});

test('user sending support keyword to bot is transferred to admin', function () {
    // Make sure an admin exists in DB
    $admin = User::factory()->create([
        'role' => 'admin',
        'status' => 'verified',
    ]);

    $thread = ChatThread::create([
        'participant_1_id' => $this->user->id,
        'participant_2_id' => null,
        'type' => 'bot',
    ]);

    $response = $this->actingAs($this->user)
        ->postJson("/api/chat/threads/{$thread->id}/message", [
            'text' => 'I want to speak with call center support',
        ]);

    $response->assertStatus(200)
        ->assertJsonPath('action', 'TRANSFER_TO_ADMIN');

    $newThreadId = $response->json('new_thread_id');
    expect($newThreadId)->not->toBeNull();

    $this->assertDatabaseHas('chat_threads', [
        'id' => $newThreadId,
        'participant_1_id' => $this->user->id,
        'participant_2_id' => $admin->id,
        'type' => 'support',
    ]);
});

test('user can start direct chat with another user', function () {
    $owner = User::factory()->create(['role' => 'owner']);

    $response = $this->actingAs($this->user)
        ->postJson('/api/chat/direct', [
            'peer_id' => $owner->id,
        ]);

    $response->assertStatus(200)
        ->assertJsonStructure(['status', 'data' => ['thread_id']]);

    $threadId = $response->json('data.thread_id');

    $this->assertDatabaseHas('chat_threads', [
        'id' => $threadId,
        'participant_1_id' => $this->user->id,
        'participant_2_id' => $owner->id,
        'type' => 'direct',
    ]);
});

test('user can get list of threads and messages', function () {
    $owner = User::factory()->create(['role' => 'owner']);
    $thread = ChatThread::create([
        'participant_1_id' => $this->user->id,
        'participant_2_id' => $owner->id,
        'type' => 'direct',
    ]);

    $message = ChatMessage::create([
        'chat_thread_id' => $thread->id,
        'sender_id' => $owner->id,
        'text' => 'Hello student!',
        'is_read' => false,
    ]);

    // List threads
    $responseThreads = $this->actingAs($this->user)
        ->getJson('/api/chat/threads');

    $responseThreads->assertStatus(200)
        ->assertJsonCount(1, 'data');

    // List messages and check it marks message as read
    $responseMessages = $this->actingAs($this->user)
        ->getJson("/api/chat/threads/{$thread->id}/messages");

    $responseMessages->assertStatus(200)
        ->assertJsonCount(1, 'data');

    $message->refresh();
    expect((bool) $message->is_read)->toBeTrue();
});
