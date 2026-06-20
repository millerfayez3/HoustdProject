# Houstd Backend Integration Guide

## Target Stack
- Backend: PHP Laravel
- Database: MySQL
- API style: REST JSON
- Auth: Laravel Sanctum or JWT

## Goal
Replace the local demo repository with real backend APIs while keeping the Android screens and flow unchanged as much as possible.

## Core Entities

### users
- `id`
- `name`
- `email`
- `phone`
- `password`
- `role` enum: `student`, `owner`, `admin`
- `avatar_url`
- `created_at`
- `updated_at`

### properties
- `id`
- `owner_id` FK -> users.id
- `name`
- `type`
- `location`
- `price`
- `rating`
- `beds`
- `baths`
- `description`
- `thumbnail_url`
- `is_visible`
- `created_at`
- `updated_at`

### property_images
- `id`
- `property_id` FK -> properties.id
- `image_url`
- `is_thumbnail`
- `sort_order`

### bookings
- `id`
- `property_id` FK -> properties.id
- `student_id` FK -> users.id
- `status` enum: `pending`, `approved`, `rejected`, `cancelled`
- `booking_date`
- `num_beds`
- `total_payment`
- `payment_method` enum: `ewallet`, `instapay`
- `created_at`
- `updated_at`

### favorites
- `id`
- `student_id` FK -> users.id
- `property_id` FK -> properties.id
- unique key on `(student_id, property_id)`

### chats
- `id`
- `type` enum: `support`, `direct`
- `created_at`
- `updated_at`

### chat_participants
- `id`
- `chat_id` FK -> chats.id
- `user_id` FK -> users.id
- `is_pinned`

### chat_messages
- `id`
- `chat_id` FK -> chats.id
- `sender_id` FK -> users.id
- `message`
- `message_type` enum: `text`, `system`
- `is_read`
- `created_at`

### notifications
- `id`
- `user_id` FK -> users.id
- `title`
- `message`
- `is_read`
- `created_at`

## Recommended API Endpoints

## Auth
- `POST /api/auth/login`
- `POST /api/auth/register`
- `POST /api/auth/logout`
- `GET /api/auth/me`

### Login response
```json
{
  "token": "access_token_here",
  "user": {
    "id": 1,
    "name": "Ahmed Ali",
    "email": "ahmed@email.com",
    "phone": "+20...",
    "role": "student",
    "avatar_url": "https://..."
  }
}
```

## Users
- `GET /api/users`
- `GET /api/users/{id}`
- `PATCH /api/users/{id}`
- `DELETE /api/users/{id}`
- `POST /api/users/{id}/avatar`

## Properties
- `GET /api/properties`
- `GET /api/properties/{id}`
- `POST /api/properties`
- `PATCH /api/properties/{id}`
- `DELETE /api/properties/{id}`
- `POST /api/properties/{id}/images`
- `PATCH /api/properties/{id}/thumbnail`
- `PATCH /api/properties/{id}/visibility`

### Property list response
```json
[
  {
    "id": 11,
    "name": "Wings Tower",
    "type": "Apartment",
    "location": "Minya",
    "price": 220,
    "rating": 4.9,
    "beds": 2,
    "baths": 1,
    "description": "Near university",
    "owner_id": 7,
    "owner_name": "Mathew Adam",
    "thumbnail_url": "https://...",
    "is_visible": true
  }
]
```

## Favorites
- `GET /api/favorites`
- `POST /api/favorites`
- `DELETE /api/favorites/{propertyId}`

## Bookings
- `GET /api/bookings`
- `GET /api/bookings/{id}`
- `POST /api/bookings`
- `PATCH /api/bookings/{id}/status`

### Create booking request body
```json
{
  "property_id": 11,
  "payment_method": "instapay",
  "num_beds": 1
}
```

### Update booking status body
```json
{
  "status": "approved"
}
```

## Chats
- `GET /api/chats`
- `POST /api/chats`
- `GET /api/chats/{id}/messages`
- `POST /api/chats/{id}/messages`
- `PATCH /api/chats/{id}/pin`

### Chat creation examples
- Support thread between admin/support team and user
- Direct thread between owner and student after booking

### Send message body
```json
{
  "message": "Your booking is approved.",
  "message_type": "text"
}
```

## Notifications
- `GET /api/notifications`
- `PATCH /api/notifications/read-all`
- `PATCH /api/notifications/{id}/read`

## Android Mapping Notes

### Replace local repository calls
Current Android app uses:
- `LocalRepository.getVisibleProperties()`
- `LocalRepository.createBooking(...)`
- `LocalRepository.getOwnerInbox(...)`
- `LocalRepository.setPropertyVisibility(...)`

Backend developer should expose repository/service methods that match these use cases:
- property listing
- favorites toggle
- booking create/update
- request listing by owner/admin
- chat thread list
- chat messages
- profile and property image upload

### Image upload expectations
- Use `multipart/form-data`
- Accept gallery images for:
  - user avatar
  - property gallery
  - property thumbnail selection
- Return stable public URLs

## Suggested Laravel Structure
- `AuthController`
- `UserController`
- `PropertyController`
- `PropertyImageController`
- `FavoriteController`
- `BookingController`
- `ChatController`
- `ChatMessageController`
- `NotificationController`
- `AdminController`

## Suggested Policies
- Student can favorite and book only visible properties.
- Owner can edit only their own properties.
- Owner can view only their own booking requests.
- Admin can manage users, property visibility, requests, and support chats.
- Direct owner-student chat should be allowed only if a booking exists.

## Suggested Realtime Options
- Laravel Echo + Pusher
- Laravel WebSockets
- Firebase only for chat if mixed architecture is acceptable

## Validation Rules

### Property
- `name` required
- `type` required
- `location` required
- `price` numeric and positive
- minimum 1 image recommended

### Booking
- `property_id` must exist and be visible
- `payment_method` must be `ewallet` or `instapay`
- prevent duplicate active booking requests for same student + property if needed

### Chat
- sender must belong to chat
- direct chat creation must check relationship rules

## Known Android-Side Expectation
- The current project cannot be fully rebuilt locally right now because `gradle/wrapper/gradle-wrapper.jar` is missing.
- Before backend integration testing starts, restore the Gradle wrapper jar or regenerate the wrapper.
