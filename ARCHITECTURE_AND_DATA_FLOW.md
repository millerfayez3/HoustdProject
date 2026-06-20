# Houstd System Architecture & Data Flow

This document details the architecture design and key transactional data flows of the Houstd role-based student housing booking platform.

---

## 1. System Architecture

*Word Copy-Paste Tip: Paste the box-diagram below into Microsoft Word, select it, and set the font to a monospaced font like **Consolas** or **Courier New** to maintain perfect alignment.*

```text
  ╔═══════════════════════════════════════════════════════════════╗
  ║                      Android Client App                       ║
  ║                   (Native Kotlin Mobile UI)                   ║
  ╚══════════════════════════════╦════════════════════════════════╝
                                 ║
                                 ║ Retrofit (REST API / JSON)
                                 ▼
  ╔═══════════════════════════════════════════════════════════════╗
  ║                      Laravel Backend API                      ║ ════► [ OCR.Space API ]
  ║                         (PHP 8.2+)                            ║       (ID Document Scan)
  ╚══════════════════╦───────────────────────╦════════════════════╝
                     ║                       ║
        Eloquent ORM ║                       ║ HTTP Client
                     ▼                       ▼
           ┌───────────────────┐   ┌───────────────────┐
           │     MySQL DB      │   │     Houstd AI     │
           │(Data Persistence) │   │(FastAPI Vector)   │
           └───────────────────┘   └───────────────────┘
```

### Modules
1. **Frontend App (`Figma Houstd`)**:
   - Native Android application built in **Kotlin** (supporting Android API 24+).
   - Follows the MVVM (Model-View-ViewModel) architectural pattern.
   - Restful JSON communications powered by **Retrofit**.
   - Authenticated session storage via plain-text tokens using **Laravel Sanctum**.

2. **Backend API (`Houstd_API`)**:
   - Web service developed with **PHP Laravel 12**.
   - Handles route guarding, authentication, and core database interactions.
   - Enforces validation layers via specialized **Form Requests**.
   - Interacts with **MySQL** for data persistence.

3. **AI Search Assistant (`Houstd_AI`)**:
   - Lightweight semantic search service written in **FastAPI (Python)**.
   - Integrates `SentenceTransformer` ('all-MiniLM-L6-v2') locally to map text description vector embeddings.
   - Uses cosine similarities with gender penalty filters and budget boosts to rank available properties.

4. **External Services**:
   - **OCR.space API**: Performs text processing on registration documents (National ID).
   - **Gmail SMTP Mailer**: Dispatches One-Time Password (OTP) validation codes.

---

## 2. Core Data Flows

### A. User Authentication & OTP Flow
Tracks the process of user registration, verification via email OTP, and token generation.

```text
┌───────────────┐              ┌───────────────┐              ┌───────────────┐
│  Android App  │              │  Laravel API  │              │  SMTP Server  │
└───────┬───────┘              └───────┬───────┘              └───────┬───────┘
        │                              │                              │
        │── 1. POST /api/register ────►│                              │
        │   (fields, signature, IDs)   │                              │
        │                              │── [Save User (Pending)]      │
        │                              │   & Generate 6-digit OTP ──┐ │
        │                              │◄───────────────────────────┘ │
        │                              │                              │
        │                              │── 2. Send OTP Email ────────►│
        │◄─ 3. Response: OTP Sent ─────│                              │
        │                              │                              │
        │── 4. POST /api/verifyOtp ───►│                              │
        │   (email + 6-digit OTP code) │                              │
        │                              │── [Match OTP & mark verified]│
        │                              │   & Generate Sanctum Token ┐ │
        │                              │◄───────────────────────────┘ │
        │◄─ 5. Token + User Response ──│                              │
        │                              │                              │
```

---

### B. Bed Booking & Payment Flow
Illustrates how students reserve available beds, submit payments, and how property owners review the requests.

```text
┌───────────────┐              ┌───────────────┐              ┌───────────────┐
│  Student App  │              │  Laravel API  │              │   Owner App   │
└───────┬───────┘              └───────┬───────┘              └───────┬───────┘
        │                              │                              │
        │── 1. POST /student/book ────►│                              │
        │   (unit_id, room_id, bed_id) │                              │
        │                              │── [Verify bed availability]  │
        │                              │   & set bed_status='booked'─┐│
        │                              │◄────────────────────────────┘│
        │◄─ 2. Booking (PENDING) ──────│                              │
        │                              │                              │
        │── 3. POST /bookings/{id}/pay►│                              │
        │   (payment_method, txn_id)   │                              │
        │                              │── [Save payment (paid status)│
        │                              │   & trigger notifications] ┐ │
        │                              │◄───────────────────────────┘ │
        │                              │─────────────────────────────►│ (New Payment)
        │◄─ 4. Payment Recorded ───────│                              │
        │                              │                              │
        │                              │◄─ 5. PATCH /requests/{id} ───│ (Approve/Reject)
        │                              │                              │
        │                              │── [If APPROVED: booking=appr.│
        │                              │    If REJECTED: bed=available]
        │◄─ 6. Notification (Status) ──│                              │
```

---

### C. Chatbot & Support Flow
Shows how conversations with the automated chatbot are directed or escalated to support agents.

```text
┌───────────────┐              ┌───────────────┐              ┌───────────────┐
│  User App     │              │  Laravel API  │              │  Houstd Bot   │
└───────┬───────┘              └───────┬───────┘              └───────┬───────┘
        │                              │                              │
        │── 1. POST /chat/threads/msg─►│                              │
        │   (message text payload)     │                              │
        │                              │── [Check Thread Type & text] │
        │                              │                              │
        │                              │   [If type = 'bot']          │
        │                              │   Check for "call center" ──┐│
        │                              │◄────────────────────────────┘│
        │                              │                              │
        │                              │── -- If keywords MATCH:      │
        │                              │      Assign admin & thread ┐ │
        │                              │◄───────────────────────────┘ │
        │◄─ 2. Action: TRANSFER_ADMIN ─│                              │
        │                              │                              │
        │                              │── -- If NOT MATCHED:         │
        │                              │      Send query text ───────►│
        │                              │◄───── Return response ───────│
        │◄─ 3. Message + Bot Reply ────│                              │
```

---

### D. Document Verification Flow
Shows how admin audits verification documents uploaded by property owners.

```text
┌───────────────┐              ┌───────────────┐              ┌───────────────┐
│   Owner App   │              │  Laravel API  │              │  Admin Board  │
└───────┬───────┘              └───────┬───────┘              └───────┬───────┘
        │                              │                              │
        │── 1. POST /verifications ───►│                              │
        │   (type + image photo files) │                              │
        │                              │── [Save UserVerification]    │
        │                              │   (status = 'pending') ────┐ │
        │                              │◄───────────────────────────┘ │
        │◄─ 2. Response: Submitted ────│                              │
        │                              │                              │
        │                              │◄─ 3. GET /admin/verification │
        │                              │── 4. Return pending list ───►│
        │                              │                              │
        │                              │◄─ 5. PATCH /verification/{id}│ (Approve/Reject)
        │                              │                              │
        │                              │── [If all documents approved,│
        │                              │    set user='verified'] ───┐ │
        │                              │◄───────────────────────────┘ │
        │                              │── 6. Verification Response ─►│
```
