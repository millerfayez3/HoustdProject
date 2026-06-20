# Use Case Diagram - Houstd System

This document provides the Use Case Diagram for the Houstd platform. It maps out the primary interactions between the different actors (users) and the system, illustrating what each role can accomplish within the application.

## Actors Definition

The system supports three primary actors:
1. **Student / Tenant**: A user looking for student housing, searching for units, and booking accommodations.
2. **Owner / Landlord**: A user who owns or manages properties, listing them on the platform and managing bookings.
3. **Admin**: A system administrator responsible for moderation, conflict resolution, and overall platform management.

---

## Use Case Diagram

The following diagram illustrates the key use cases for each actor.

```mermaid
flowchart LR
    %% Define Actors
    Student(fa:fa-user Student / Tenant)
    Owner(fa:fa-building Owner / Landlord)
    Admin(fa:fa-shield-halved Admin)

    %% Define Use Cases
    subgraph Houstd System
        %% General Use Cases
        UC1([Register & Login])
        UC2([Edit Profile & Preferences])
        
        %% Student specific
        UC3([Search & Filter Units])
        UC4([View Unit Details])
        UC5([Request a Booking])
        UC6([Make Payment])
        UC7([Leave Review])
        
        %% Owner specific
        UC8([Add/Edit Properties])
        UC9([Manage Unit Availability])
        UC10([Approve/Reject Bookings])
        
        %% Shared Student/Owner
        UC11([Chat & Messaging])
        UC12([Submit Complaint])
        
        %% Admin specific
        UC13([Manage Users & Content])
        UC14([Resolve Escalated Complaints])
        UC15([View System Analytics])
    end

    %% Connect Student to Use Cases
    Student --- UC1
    Student --- UC2
    Student --- UC3
    Student --- UC4
    Student --- UC5
    Student --- UC6
    Student --- UC7
    Student --- UC11
    Student --- UC12

    %% Connect Owner to Use Cases
    Owner --- UC1
    Owner --- UC2
    Owner --- UC8
    Owner --- UC9
    Owner --- UC10
    Owner --- UC11
    Owner --- UC12

    %% Connect Admin to Use Cases
    Admin --- UC1
    Admin --- UC13
    Admin --- UC14
    Admin --- UC15
```

---

## Use Case Descriptions

### General Authentication & Profile
* **Register & Login:** Users can create an account, verify their identity via OTP/Email, and log in securely.
* **Edit Profile & Preferences:** Users can update their personal information, upload ID documents, and manage their system preferences.

### Student / Tenant Operations
* **Search & Filter Units:** Search for properties using complex filters (location, price, amenities, AI-powered semantic search).
* **View Unit Details:** View photos, descriptions, room/bed configurations, and reviews for a specific unit.
* **Request a Booking:** Initiate a booking request for a specific room or bed over a certain time frame.
* **Make Payment:** Securely pay the required booking fees or rent terms.
* **Leave Review:** Submit a star rating and written review for a unit they have stayed in.

### Owner / Landlord Operations
* **Add/Edit Properties:** List new properties by specifying location, rooms, beds, utilities, and uploading photos.
* **Manage Unit Availability:** Update the real-time availability of rooms and beds, and set custom pricing overrides for certain dates.
* **Approve/Reject Bookings:** Review incoming booking requests from students and choose to approve or deny them.

### Shared Operations (Student & Owner)
* **Chat & Messaging:** Engage in real-time, threaded conversations to ask questions or discuss booking details.
* **Submit Complaint:** File a formal complaint regarding a booking or an issue with another user.

### Administrative Operations
* **Manage Users & Content:** Block abusive users, remove inappropriate listings, and moderate reviews.
* **Resolve Escalated Complaints:** Intervene in disputes between students and landlords.
* **View System Analytics:** Monitor platform health, booking volume, and search logs.
