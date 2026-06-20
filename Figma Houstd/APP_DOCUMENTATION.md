# Houstd App Documentation

## Overview
Houstd is a role-based Android booking app for student housing. The app has 3 user roles:

1. Student
2. Property Owner
3. Admin

The current Android app now works as a connected local demo using shared in-app state. That means bookings, favorites, owner requests, admin approvals, and chats now update together inside the app even before the Laravel backend is connected.

## Student Flow

### Sign in
- Use any mock student email from the app with password `pass123`.
- Example student accounts are stored in `MockData.kt`.

### Home
- Browse visible apartments and houses.
- Tap any apartment card to open full property details.
- Use the property type chips to filter listings.

### Property Details
- View name, price, location, beds, baths, description, and owner name.
- Tap the heart icon to add or remove a property from favorites.
- Tap the chat icon to start a direct chat with the owner.
- Tap `Book Now` to open the payment page.

### Payment
- Students can choose:
  - `E-Wallet`
  - `InstaPay`
- After confirming, the booking request is created and sent to the owner.

### My Bookings
- Shows all student booking requests.
- Filter by `All`, `Pending`, or `Approved`.
- Tap a booking to open its details.
- From approved bookings, the student can continue chatting with the owner.

### Favorites
- Shows all apartments the student saved.
- Tapping a favorite opens that apartment again.

### Profile
- Student can open profile actions:
  - Edit profile
  - Change password
  - Notifications
- Student can add a profile photo directly from the phone gallery.

## Owner Flow

### Home
- Shows owner apartments at the top.
- Tapping an apartment opens the edit screen.
- Shows student requests below with cleaner text and working navigation.

### Requests
- Owners can open every booking request.
- The request screen now shows:
  - Property name
  - Student name
  - Correct owner name
  - Booking date
  - Payment method
  - Status
- `Accept and chat with student`:
  - marks the booking approved
  - opens direct chat with the student
- `Reject` marks the request rejected

### Add / Edit Property
- Owner can add a property with:
  - name
  - type
  - location
  - price
  - description
- Owner can pick photos from the phone.
- Owner can choose which photo becomes the thumbnail.
- Existing properties can be edited from the owner home screen.

### Owner Chat
- Owner chat now behaves like an inbox.
- `Call Center` is pinned at the top.
- Student chats appear underneath.

## Admin Flow

### Dashboard
- Shows live counts for:
  - total users
  - total properties
  - pending requests
  - approved property scans
- Recent requests appear in the dashboard list.

### Users
- Search by name or email.
- Filter by:
  - All
  - Students
  - Owners
- Tap a user to view details.
- Admin can:
  - open chat with the user
  - remove the user

### Requests
- Admin can open every booking request.
- Admin can inspect details and open support chat with the student.

### Scans
- Admin reviews property listings.
- Admin can inspect property details and:
  - approve visibility
  - reject visibility

### Messages
- Admin sees support threads for students and owners.
- Opening a thread launches the full chat screen.

## Chat System
- Student bot chat still works for basic help.
- When needed, users can move into support chat.
- Owner and student direct chat is linked to bookings.
- Admin and owner support inboxes now open real threads instead of placeholders.

## Phone Compatibility Notes
- The app still targets Android API 24+ and is suitable for the POCO X3 NFC.
- Image pickers use Android gallery selection, so profile photos and property photos can be chosen from the phone.

## Current Local Demo Limitations
- Phone calling is still placeholder UI until backend or native dial intent policy is finalized.
- Data is shared locally in the running app session and prepared for backend replacement.
- Build verification is currently blocked because the project is missing `gradle/wrapper/gradle-wrapper.jar`.

## Important Files
- Shared local app state: `app/src/main/java/com/houstd/app/data/local/LocalRepository.kt`
- Student payment: `app/src/main/java/com/houstd/app/ui/student/PaymentActivity.kt`
- Owner requests: `app/src/main/java/com/houstd/app/ui/owner/RequestDetailActivity.kt`
- Chat host: `app/src/main/java/com/houstd/app/ui/chat/ChatHostActivity.kt`

