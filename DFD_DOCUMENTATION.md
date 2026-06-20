# Data Flow Diagram (DFD) - Houstd System

This document outlines the Data Flow Diagrams for the Houstd project, which is a platform for student housing. It includes two levels: Level 0 (Context Diagram) and Level 1 (Detailed Processes).

## Level 0: Context Diagram

The Context Diagram provides a high-level view of the entire system. It shows the system as a single process interacting with external entities (User/Student, Owner/Landlord, and Admin).

```mermaid
graph TD
    %% External Entities
    User((User / Student))
    Owner((Owner / Landlord))
    Admin((System Admin))

    %% Main Process
    System[Houstd System]

    %% Data Flows: User <--> System
    User -- "Search queries, Booking requests, Payments, Reviews" --> System
    System -- "Search results, Booking status, Notifications" --> User

    %% Data Flows: Owner <--> System
    Owner -- "Unit details, Availability updates, Approvals" --> System
    System -- "Booking requests, Payment info, Feedback" --> Owner

    %% Data Flows: Admin <--> System
    Admin -- "Moderation actions, Settings" --> System
    System -- "System logs, Reports, Escalated Complaints" --> Admin

    %% Two-way communication
    User <--"Chat Messages"--> System
    System <--"Chat Messages"--> Owner
```

---

## Level 1: System Processes

The Level 1 DFD breaks down the main system into its primary sub-processes and shows the data stores used by these processes.

### Core Processes:
1. **User Management**: Handles authentication, profiles, and verification.
2. **Unit Management**: Handles creation, updates, availability, and search for properties.
3. **Booking & Payments**: Manages the lifecycle of a booking and handles financial transactions.
4. **Communication**: Manages chat messages and system notifications.
5. **Feedback System**: Handles reviews, ratings, and complaints.

```mermaid
graph TD
    %% Entities
    U((User))
    O((Owner))

    %% Processes
    P1(1. User Management)
    P2(2. Unit Management)
    P3(3. Booking & Payments)
    P4(4. Communication)
    P5(5. Feedback System)

    %% Data Stores
    D1[(D1: Users DB)]
    D2[(D2: Units & Rooms DB)]
    D3[(D3: Bookings DB)]
    D4[(D4: Messages DB)]
    D5[(D5: Reviews DB)]

    %% User Management Flows
    U -- "Registration, ID Docs" --> P1
    O -- "Registration, ID Docs" --> P1
    P1 -- "User Data" --> D1
    P1 -- "Auth Token" --> U
    P1 -- "Auth Token" --> O

    %% Unit Management Flows
    O -- "Create/Update Unit" --> P2
    P2 -- "Unit Data" --> D2
    U -- "Search Criteria" --> P2
    D2 -- "Unit Details" --> P2
    P2 -- "Search Results" --> U

    %% Booking & Payments Flows
    U -- "Booking Request & Payment" --> P3
    P3 -- "Verify Availability" --> D2
    P3 -- "Save Booking" --> D3
    P3 -- "Notify Owner" --> O
    O -- "Approve/Reject" --> P3
    P3 -- "Update Status" --> U

    %% Communication Flows
    U -- "Send Message" --> P4
    O -- "Send Message" --> P4
    P4 -- "Store Message" --> D4
    D4 -- "Retrieve Messages" --> P4
    P4 -- "Notification/Message" --> U
    P4 -- "Notification/Message" --> O

    %% Feedback Flows
    U -- "Submit Review/Complaint" --> P5
    P5 -- "Save Feedback" --> D5
    D5 -- "Get Ratings" --> P2
```

## Description of Data Stores
* **D1: Users DB**: Stores user profiles, roles, authentication details, preferences, and verification documents.
* **D2: Units & Rooms DB**: Stores property details, photos, utility mappings, room/bed configurations, and real-time availability.
* **D3: Bookings DB**: Stores booking agreements, statuses, and payment transaction records.
* **D4: Messages DB**: Stores chat threads, chat messages, and push notifications.
* **D5: Reviews DB**: Stores unit reviews, user ratings, and escalated complaints.
