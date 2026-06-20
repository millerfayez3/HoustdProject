# Application and External API Architecture

This document provides visual architectural diagrams for the Houstd system, illustrating both the internal application structure and the integration with external APIs.

*Word Copy-Paste Tip: Paste the box-diagrams below into Microsoft Word, select them, and set the font to a monospaced font like **Consolas** or **Courier New** to maintain perfect alignment.*

---

## 1. Application Architecture

The Application Architecture describes the internal components of the Houstd platform and how they communicate with each other. The system is distributed across a mobile frontend, a main backend API, an AI microservice, and a relational database.

```text
  ╔═══════════════════════════════════════════════════════════════╗
  ║                      Android Client App                       ║
  ║                   (Native Kotlin Mobile UI)                   ║
  ╚══════════════════════════════╦════════════════════════════════╝
                                 ║
                                 ║ REST API (JSON) via Retrofit
                                 ║ Authentication: Sanctum Tokens
                                 ▼
  ╔═══════════════════════════════════════════════════════════════╗
  ║                      Laravel Backend API                      ║
  ║                         (PHP 8.2+)                            ║
  ╚══════════════════╦───────────────────────╦════════════════════╝
                     ║                       ║
        Eloquent ORM ║                       ║ HTTP Requests
       (Reads/Writes)║                       ║ (Semantic Search)
                     ▼                       ▼
           ┌───────────────────┐   ┌───────────────────┐
           │     MySQL DB      │   │  Houstd AI Engine │
           │(Data Persistence) │◄──│ (FastAPI / Python)│
           └───────────────────┘   └───────────────────┘
```

### Components Summary:
*   **Android App**: The native mobile client built with Kotlin using the MVVM pattern. It communicates with the backend via Retrofit.
*   **Laravel Backend API**: The core business logic and routing center. Handles authentication (Sanctum), validation, and data persistence.
*   **Houstd AI Engine**: A specialized Python microservice (FastAPI) handling heavy AI workloads like semantic search.
*   **MySQL Database**: The central data store managed via Laravel Eloquent ORM.

---

## 2. External API Architecture

The External API Architecture details how the Houstd system communicates with third-party services to offload specific tasks like document verification and email delivery.

```text
                               ┌───────────────────────────────────┐
                               │       Houstd Backend API          │
                               │        (Core Web Service)         │
                               └─────────────────┬─────────────────┘
                                                 │
            ┌────────────────────────────────────┼────────────────────────────────────┐
            │                                    │                                    │
    POST /parse/image                       Sends Email                     Processes Transactions
   (National ID Scan)                     (OTP Verification)                (Booking Payments)
            │                                    │                                    │
            ▼                                    ▼                                    ▼
  ╔═══════════════════╗                ╔═══════════════════╗                ╔═══════════════════╗
  ║   OCR.space API   ║                ║    SMTP Server    ║                ║  Payment Gateway  ║
  ║ (Text Extraction) ║                ║   (e.g., Gmail)   ║                ║ (e.g., Paymob)    ║
  ╚═══════════════════╝                ╚═══════════════════╝                ╚═══════════════════╝
```

### External Services Details:
*   **OCR.space API**: Used by the `OcrController` to extract text from uploaded identification documents (e.g., National ID) for fast and automated user verification.
*   **SMTP Service**: Used to dispatch One-Time Passwords (OTPs) to users securely during the registration and verification flow.
*   **Payment Gateway**: Handles financial transactions when a student pays to book a bed (represented as a standard integration based on the existing booking payment flow).
