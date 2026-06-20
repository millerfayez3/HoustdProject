# Entity-Relationship Diagram (ERD) - Houstd System

This document provides the Entity-Relationship Diagram (ERD) for the Houstd project. It illustrates the database schema, including all major entities, their attributes, and the relationships between them. This serves as a critical reference for understanding the system's data architecture.

## Overview of Key Domains

The database is structured to support a comprehensive student housing platform. The main domains include:

1. **User Accounts & Verification**: Users can be students (tenants) or landlords (owners). The system stores personal details, preferences, ID verification paths, and session tokens.
2. **Properties & Units**: Units represent the housing properties. A unit can contain multiple rooms, and rooms contain multiple beds. Units are linked to utilities, photos, and availability schedules.
3. **Bookings & Payments**: Connects a User to a Unit/Room/Bed for a specific timeframe. Includes pricing, agreements, digital signatures, and payment transactions.
4. **Communication (Chat & Notifications)**: Enables messaging between users (e.g., student and landlord) and system-wide push notifications.
5. **Engagement (Reviews & Favorites)**: Allows users to save favorite units, log search queries, submit complaints, and leave reviews.

---

## Complete ERD Diagram

The diagram below represents the exact structure and relationships in the database schema.

```mermaid
erDiagram
  beds {
    bigint id
    bigint unit_id
    bigint room_id
    int bed_number
    decimal price
    enum status
    timestamp created_at
    timestamp updated_at
  }
  beds }|--|| rooms : "room_id"
  beds }|--|| units : "unit_id"
  
  bookings {
    bigint id
    bigint unit_id
    bigint user_id
    bigint room_id
    bigint bed_id
    date start_date
    date end_date
    decimal total_price
    tinyint agreement
    varchar signature_path
    varchar id_front_path
    varchar id_back_path
    enum status
    timestamp created_at
    timestamp updated_at
  }
  bookings }|--|| beds : "bed_id"
  bookings }|--|| rooms : "room_id"
  bookings }|--|| units : "unit_id"
  bookings }|--|| users : "user_id"
  
  chat_messages {
    bigint id
    bigint chat_thread_id
    bigint sender_id
    text text
    tinyint is_read
    timestamp created_at
    timestamp updated_at
  }
  chat_messages }|--|| chat_threads : "chat_thread_id"
  chat_messages }|--|| users : "sender_id"
  
  chat_threads {
    bigint id
    bigint participant_1_id
    bigint participant_2_id
    enum type
    timestamp created_at
    timestamp updated_at
  }
  chat_threads }|--|| users : "participant_1_id"
  chat_threads }|--|| users : "participant_2_id"
  
  cities {
    bigint id
    varchar name
    timestamp created_at
    timestamp updated_at
  }
  
  complaints {
    bigint id
    bigint user_id
    bigint unit_id
    bigint booking_id
    text message
    enum status
    timestamp created_at
    timestamp updated_at
  }
  complaints }|--|| bookings : "booking_id"
  complaints }|--|| units : "unit_id"
  complaints }|--|| users : "user_id"
  
  favorites {
    bigint id
    bigint unit_id
    bigint user_id
    timestamp created_at
    timestamp updated_at
  }
  favorites }|--|| units : "unit_id"
  favorites }|--|| users : "user_id"
  
  notifications {
    bigint id
    bigint user_id
    varchar title
    text message
    varchar type
    longtext data
    tinyint is_read
    timestamp created_at
    timestamp updated_at
  }
  notifications }|--|| users : "user_id"
  
  password_reset_tokens {
    varchar email
    varchar token
    timestamp created_at
  }
  
  payments {
    bigint id
    bigint booking_id
    enum payment_method
    decimal amount
    enum status
    varchar transaction_id
    timestamp created_at
    timestamp updated_at
  }
  payments }|--|| bookings : "booking_id"
  
  personal_access_tokens {
    bigint id
    varchar tokenable_type
    bigint tokenable_id
    text name
    varchar token
    text abilities
    timestamp last_used_at
    timestamp expires_at
    timestamp created_at
    timestamp updated_at
  }
  
  reviews {
    bigint id
    bigint unit_id
    bigint user_id
    tinyint rating
    text comment
    timestamp created_at
    timestamp updated_at
  }
  reviews }|--|| units : "unit_id"
  reviews }|--|| users : "user_id"
  
  rooms {
    bigint id
    bigint unit_id
    int room_number
    int beds_count
    tinyint AC
    enum status
    timestamp created_at
    timestamp updated_at
  }
  rooms }|--|| units : "unit_id"
  
  search_logs {
    bigint id
    varchar query
    longtext ai_params
    timestamp created_at
    timestamp updated_at
  }
  
  sessions {
    varchar id
    bigint user_id
    varchar ip_address
    text user_agent
    longtext payload
    int last_activity
  }
  sessions }|--|| users : "user_id"
  
  units {
    bigint id
    bigint owner_id
    varchar type
    varchar city
    varchar area
    varchar street
    decimal latitude
    decimal longitude
    int building_no
    int floor
    varchar unit_no
    int rooms_count
    int bathrooms_count
    text description
    text terms_conditions
    decimal price_per_month
    decimal price_per_term
    enum allowed_gender
    tinyint available
    enum status
    bigint views
    timestamp created_at
    timestamp updated_at
    tinyint delete_requested
  }
  units }|--|| users : "owner_id"
  
  unit_availability {
    bigint id
    bigint unit_id
    date date
    enum status
    decimal price_override
  }
  unit_availability }|--|| units : "unit_id"
  
  unit_photos {
    bigint id
    bigint unit_id
    varchar photo_path
    tinyint is_main
    timestamp created_at
    timestamp updated_at
  }
  unit_photos }|--|| units : "unit_id"
  
  unit_utility {
    bigint id
    bigint unit_id
    bigint utility_id
  }
  unit_utility }|--|| units : "unit_id"
  unit_utility }|--|| utilities : "utility_id"
  
  unit_views {
    bigint id
    bigint unit_id
    timestamp created_at
    timestamp updated_at
  }
  unit_views }|--|| units : "unit_id"
  
  users {
    bigint id
    enum role
    enum status
    varchar name
    varchar email
    timestamp email_verified_at
    varchar password
    enum gender
    varchar photo
    varchar phone
    varchar remember_token
    timestamp created_at
    timestamp updated_at
    varchar otp
    timestamp otp_expires_at
    longtext preferences
    varchar signature
    varchar id_front
    varchar id_back
  }
  
  user_verifications {
    bigint id
    bigint user_id
    enum type
    varchar photo_path
    enum status
    timestamp created_at
    timestamp updated_at
  }
  user_verifications }|--|| users : "user_id"
  
  utilities {
    bigint id
    varchar name
    timestamp created_at
    timestamp updated_at
  }
```

## Reading the ERD
* **Entities (Boxes)**: Represent tables in the database (e.g., `users`, `units`). Attributes and data types are listed inside.
* **Lines and Symbols**: Represent the foreign key constraints and cardinality.
  * `}|--||` means **"Many-to-One"**. For example, `bookings }|--|| users` means many bookings can belong to one single user.
  * A unit connects deeply with multiple tables like `unit_photos`, `unit_utility`, `rooms`, and `beds`, effectively mapping out the complete physical structure of the property.
