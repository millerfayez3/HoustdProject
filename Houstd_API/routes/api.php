<?php

use App\Http\Controllers\Admin\AdminController;
use App\Http\Controllers\Auth\AuthController;
use App\Http\Controllers\NotificationController;
use App\Http\Controllers\OcrController;
use App\Http\Controllers\Owner\OwnerController;
use App\Http\Controllers\Student\StudentController;
use App\Http\Controllers\VerificationController;
use Illuminate\Support\Facades\Route;

// ─── PUBLIC ───────────────────────────────────────────────────────────────────
Route::post('register', [AuthController::class, 'register']);
Route::post('login', [AuthController::class, 'login']);
Route::post('verifyOtp', [AuthController::class, 'verifyOtp']);
Route::post('forgot-password', [AuthController::class, 'forgotPassword']);
Route::post('reset-password', [AuthController::class, 'resetPassword']);
Route::post('ocr', [OcrController::class, 'scan']);

Route::get('cities', [\App\Http\Controllers\GeneralController::class, 'cities']);
Route::get('utilities', [\App\Http\Controllers\GeneralController::class, 'utilities']);

Route::middleware('auth:sanctum')->group(function () {
    Route::get('notifications', [NotificationController::class, 'index']);
    Route::patch('notifications/{id}/read', [NotificationController::class, 'markRead']);
    Route::patch('notifications/read-all', [NotificationController::class, 'markAllRead']);
    Route::delete('notifications/{id}', [NotificationController::class, 'destroy']);

    Route::get('verifications', [VerificationController::class, 'index']);
    Route::post('verifications', [VerificationController::class, 'store']);
    Route::post('profile', [AuthController::class, 'updateProfile']);
    Route::post('profile/password', [AuthController::class, 'updatePassword']);

    // Chat
    Route::get('chat/threads', [\App\Http\Controllers\ChatController::class, 'getThreads']);
    Route::get('chat/threads/{id}/messages', [\App\Http\Controllers\ChatController::class, 'getMessages']);
    Route::post('chat/threads/{id}/message', [\App\Http\Controllers\ChatController::class, 'sendMessage']);
    Route::post('chat/bot', [\App\Http\Controllers\ChatController::class, 'startBotChat']);
    Route::post('chat/direct', [\App\Http\Controllers\ChatController::class, 'startDirectChat']);
    Route::get('chat/unread-count', [\App\Http\Controllers\ChatController::class, 'unreadCount']);
});

// STUDENT: 1-Login + 2-Logout + Register + 3-Browse Units + 4-show unot + 5-Book + 6-Rate + 7-pay
// 8-cancel booking + 9-view my bookings  + 10-chat(owner or Boot or support)
// 11-upload ID + 12-بيمضي العقد
Route::middleware(['auth:sanctum', 'role:user'])->prefix('student')
    ->controller(StudentController::class)
    ->group(function () {
        // 2
        Route::post('logout', [AuthController::class, 'logout']);
        Route::get('apartments', 'index');
        Route::post('apartments/ai-search', 'aiSearch');
        Route::post('preferences', 'updatePreferences');
        // 4
        Route::get('apartments/{id}', 'show');
        // 5
        Route::post('book', 'store');
        // 6
        Route::post('rate/{unit}', 'rate');
        // 7 pay
        Route::post('bookings/{booking}/pay', 'pay');
        // 8
        Route::delete('book/{id}', 'destroy');
        // 9
        Route::get('bookings', 'myRequests');

        // Stats
        Route::get('stats', 'stats');

        // Favorites
        Route::get('favorites', 'favorites');
        Route::post('favorites/{unit}', 'toggleFavorite');

        // 10
        // Route::post()
        // Route::post()
        // Route::post()

        // 11 upload ID
        // Route::post()

        // 12 بيمضي العقد

    });

// ─── OWNER : Login + Logout + manage units (CRUD) + manage requests (accept/reject) + view reviews
Route::middleware(['auth:sanctum', 'role:owner'])
    ->prefix('owner')
    ->controller(OwnerController::class)
    ->group(function () {
        Route::post('logout', [AuthController::class, 'logout']);

        Route::get('stats', 'stats');

        Route::get('units', 'units');
        Route::get('units/{id}', 'showUnit');
        Route::post('units', 'storeUnit');
        Route::patch('units/{unit}', 'updateUnit');
        Route::delete('units/{id}', 'destroyUnit');

        Route::post('units/{unit}/rooms', 'storeRoom');
        Route::patch('rooms/{room}', 'updateRoom');
        Route::delete('rooms/{room}', 'destroyRoom');

        Route::get('requests', 'bookings');
        Route::patch('requests/{id}', 'updateBookingStatus');
    });

// ─── ADMIN : Login + Logout + manage users (delete) + manage units (approve/reject) + manage requests (accept/reject)
Route::middleware(['auth:sanctum', 'role:admin'])
    ->prefix('admin')
    ->group(function () {
        Route::post('logout', [AuthController::class, 'logout']);

        Route::get('stats', [AdminController::class, 'stats']);

        // Users
        Route::get('users', [AdminController::class, 'users']);
        Route::patch('users/{id}/status', [AdminController::class, 'updateUserStatus']);
        Route::delete('users/{id}', [AdminController::class, 'destroyUser']);

        // Verifications
        Route::get('verifications', [AdminController::class, 'verifications']);
        Route::patch('verifications/{id}', [AdminController::class, 'updateVerification']);

        // Units
        Route::get('units', [AdminController::class, 'units']);
        Route::get('units/{id}', [AdminController::class, 'showUnit']);
        Route::patch('units/{id}/status', [AdminController::class, 'updateUnitStatus']);
        Route::delete('units/{id}', [AdminController::class, 'destroyUnit']);
        
        Route::get('deletion-requests', [AdminController::class, 'deletionRequests']);
        Route::patch('units/{id}/delete-request', [AdminController::class, 'handleDeleteRequest']);

        // Bookings
        Route::get('bookings', [AdminController::class, 'bookings']);
        Route::patch('bookings/{id}/status', [AdminController::class, 'updateBookingStatus']);
    });
