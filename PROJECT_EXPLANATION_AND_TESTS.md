# Houstd Platform - Comprehensive Developer Guide & Verification Report

This document serves as an exhaustive guide to help you understand the architecture, database layout, business logic, pending development work, and full verification results of the Houstd student housing booking platform.

---

## 1. Directory Structure & Codebase Overview

The Houstd platform is split into three main codebase directories, each serving a specific layer of the application:

### A. Backend REST API (`Houstd_API`)
Built using **Laravel 12** and **PHP 8.2+**, this service exposes JSON endpoints for the mobile client.
- **Routes (`routes/api.php`)**: Exposes public routes (`login`, `register`, `verifyOtp`, `forgot-password`, `ocr`, `cities`) and guarded routes partitioned by role prefix:
  - `/api/student/*` (for user role)
  - `/api/owner/*` (for owner role)
  - `/api/admin/*` (for admin role)
- **Controllers (`app/Http/Controllers/`)**:
  - `Auth/AuthController.php`: Registration, OTP, token generation (via Sanctum), password resets, and profile updates.
  - `Student/StudentController.php`: Browsing available properties, fuzzy semantic keyword searching, booking beds, cancelations, recording payments, and managing favorites/reviews.
  - `Owner/OwnerController.php`: Creating, updating, and deleting properties/rooms/beds, managing student requests, and viewing weekly listing views.
  - `Admin/AdminController.php`: Blocking/unblocking users, auditing user verifications, changing unit visibility, overriding bookings, and dashboard counts.
  - `ChatController.php`: Handles bot chats, direct student-owner threads, and escalations to support admins.
  - `OcrController.php`: Communicates with external OCR engines to extract text from ID images.
- **Validation (`app/Http/Requests/`)**: Strictly validates input rules for every request (e.g. `StoreUserRequest.php` enforces letters, mixed cases, numbers, and symbols in passwords).
- **Models & Migrations (`app/Models/` & `database/migrations/`)**: Declares database schemas and relationship methods (e.g., `Unit` has many `Room`, `Room` has many `Bed`).

### B. Android Native Client (`Figma Houstd`)
Developed in **Kotlin** targeting Android API 24+.
- **MVVM Architecture**: UI activities and fragments observe LiveData in ViewModels.
- **Remote Data Services (`app/src/main/java/com/houstd/app/data/remote/`)**:
  - `HoustdApiService.kt`: retrofit annotations mapping exactly to Laravel endpoints.
  - `ApiClient.kt`: configures the OkHttpClient, Gson, and sets base URLs.
  - `AuthInterceptor.kt`: automatically attaches the Sanctum bearer token to requests.
- **Local Fallback Data (`app/src/main/java/com/houstd/app/data/local/`)**:
  - `LocalRepository.kt` & `MockData.kt`: provides in-app state management and fallback lists for features that are still being migrated to the server.
- **Session Manager (`app/src/main/java/com/houstd/app/util/PrefsManager.kt`)**: Manages the logged-in user session, role classification, and auth tokens.

### C. AI Embedding Search (`Houstd_AI`)
A **FastAPI (Python)** server doing heavy NLP search lifting.
- **`main.py`**: Loads the pre-trained `sentence-transformers/all-MiniLM-L6-v2` model. It computes high-dimensional text embeddings for listings, computes cosine similarities, and applies gender/budget scoring rules to return matching IDs.

---

## 2. Database Schema & Relationships

The MySQL database contains tables linked via Eloquent ORM. Here is how they interact:

```text
  ┌──────────────┐         ┌──────────────┐
  │    users     │◄───────┐│ verifications│
  └──────┬───────┘        │└──────────────┘
         │                │
         │ 1:N            │ 1:N
         ▼                │
  ┌──────────────┐        │┌──────────────┐
  │    units     │◄───────┼┤  favorites   │
  └──────┬───────┘        │└──────────────┘
         │ 1:N            │
         ▼                │
  ┌──────────────┐        │┌──────────────┐
  │    rooms     │◄───────┼┤   reviews    │
  └──────┬───────┘        │└──────────────┘
         │ 1:N            │
         ▼                │
  ┌──────────────┐        │
  │     beds     │◄───────┘
  └──────┬───────┘
         │ 1:1
         ▼
  ┌──────────────┐         ┌──────────────┐
  │   bookings   │◄────────┤   payments   │
  └──────────────┘   1:1   └──────────────┘
```

- **`users` Table**: Contains details of students, owners, and admins. Stores OTPs, verification states (`pending`, `verified`, `rejected`, `blocked`), and file signatures.
- **`units` Table**: Owned by an owner `user`. Houses property descriptions, location strings, prices, and visibility toggle `status` (`APPROVED`, `PENDING`, `REJECTED`).
- **`rooms` Table**: Belongs to a `unit`. Tracks room numbers, air conditioning availability (`AC`), and bed counts.
- **`beds` Table**: Belongs to a `room`. Contains price and status (`available`, `booked`).
- **`bookings` Table**: Creates a link between `users` (student), `units`, `rooms`, and `beds`. Contains lease dates, status (`PENDING`, `APPROVED`, `REJECTED`), and paths to signatures.
- **`payments` Table**: Stores transactional details (`payment_method`, `amount`, `status`) tied to a `booking`.

---

## 3. Business Logic Mapping (Airbnb & Booking.com Comparisons)

Houstd uses business patterns adapted for student tenancy:

### A. Atomic Booking Lock (Comparison: Airbnb)
- **Problem**: Multiple students might attempt to book the same bed concurrently.
- **Houstd Logic**: When a booking request is posted (`/api/student/book`), a database transaction is launched. It verifies the bed status is `'available'` and locks the bed by setting status to `'booked'` atomically.
- **Airbnb Similarity**: Airbnb locks calendar dates upon payment intent to avoid double bookings. In Houstd, the bed is locked immediately upon booking request, reserving it while the owner reviews the application. If the owner rejects the booking, the bed is atomically marked `'available'` again.

### B. Tenancy Constraints (Comparison: Student Housing)
- **Problem**: A student must not book multiple properties at once.
- **Houstd Logic**: Before allowing a booking, the API verifies if the student already has an active booking (status `PENDING` or `APPROVED`). If they do, the request is rejected with a `422 Unprocessable Entity` status.

### C. Know Your Customer / Document Audit (Comparison: Booking.com)
- **Problem**: False owners or unverified students listing or renting properties.
- **Houstd Logic**: During registration, users upload ID front/back photos and digital signatures. The OCR scans details for initial checks. Admins must inspect files via `/api/admin/verifications` and approve them. Only when all documents are marked `approved` is the user status elevated to `verified`, allowing access.

### D. Chat Escalation
- **Logic**: Students chat with an automated Bot. If they mention "call center" or "support", the `ChatController` intercepts the message, creates a direct thread between the student and an active admin, and instructs the mobile client to switch to the admin support thread.

---

## 4. Backend & Frontend Integration Handoff Tasks

To completely transition from the local offline demo to a production-ready application, implement these items:

### Backend Actions Needed
1. **Configure Production SMTP server**:
   - In `.env`, replace SMTP credentials with a production service (like Mailgun, SendGrid, or AWS SES) to ensure OTPs deliver instantly.
2. **Setup File Storage Disk**:
   - The file upload logic (in `AuthController.php` and `StudentController.php`) uses the local public disk `public`. In production, configure an external cloud disk (like AWS S3) in `config/filesystems.php` to handle secure uploads.

### Frontend (Android) Actions Needed
1. **Connect Notification Activity**:
   - Change `NotificationsActivity.kt` to load list items using `HoustdApiService.notifications()` instead of `LocalRepository.getNotifications()`.
2. **Connect Favorites Fragment**:
   - Change `FavoritesFragment.kt` to bind favorites through `HoustdApiService.getFavorites()` and toggle favorites using `HoustdApiService.toggleFavorite(unitId)`.
3. **Connect Chat Fragment Inbox**:
   - Replace local lists in `ChatFragment.kt` and `AdminChatInboxFragment.kt` with threads from `HoustdApiService.getChatThreads()`.
4. **Remove Demo Fallback Modes**:
   - Strip references to `MockData.kt` and ensure Retrofit callbacks update ViewModels directly.

---

## 5. Verification & Testing Outcomes

The system has been verified using a dual backend and frontend compile check.

### A. Backend Automated Tests (43 Passed)
We developed a suite of Pest tests covering all controllers under the `tests/Feature` directory. They run on an in-memory SQLite database (`:memory:`) to ensure data is clean and isolated:
- **`AuthControllerTest.php`**: Verified valid registration, OTP verification, login guards, blocked accounts, password resets (accepting both `'otp'` and `'code'` parameter formats), and profile updates.
- **`StudentControllerTest.php`**: Verified property list retrievals, detail view increments, booking restrictions, cancellations, payments, ratings, and favorites toggling.
- **`OwnerControllerTest.php`**: Verified property creation with room/bed parameters, room additions, deleting rooms (prevented if bookings are active), and accepting/rejecting bookings.
- **`AdminControllerTest.php`**: Verified fetching users, blocking accounts, verifications approval, unit visibilities, and dashboard statistics.
- **`ChatControllerTest.php`**: Verified bot sessions, automated replies, support escalations, and direct messaging.

*All 43 tests passed in 2.28s, asserting 173 conditions correctly.*

### B. Resolved Parameter Mismatch Bug
During code audits, we discovered that the Android client's `NewPasswordActivity.kt` submits password resets using the key `"code"` for the verification OTP, whereas the Laravel backend validator expected `"otp"`. We implemented a backwards-compatible fix in `AuthController.php@resetPassword` to validate and accept either parameter key seamlessly, and added a specific integration test confirming the fix works.

### C. Android Compile Check (Successful)
We executed the Gradle compilation task on the Android client using:
`.\gradlew.bat compileDebugUnitTestSources --no-daemon`
- **Result**: `BUILD SUCCESSFUL` indicating zero compile errors in Kotlin classes, bindings, or network configurations.

### D. Formatting and Pint Analysis
We ran Laravel Pint (`vendor/bin/pint --dirty`) which inspected changed files and fixed style issues across 50 files, ensuring compliance with coding conventions.
