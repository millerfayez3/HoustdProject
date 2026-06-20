# Houstd API Documentation for Postman Testing

This file contains all API endpoints with required data for testing in Postman.

## General Notes
- **Base URL**: `http://your-domain.com/api/`
- **Authentication**: Use `Authorization: Bearer {token}` header for protected routes
- **Content-Type**: `application/json` for JSON requests
- **Response Format**: All responses follow `{"status": true/false, "message": "string", "data": {}}`

---

## 1. Guest Routes (No Authentication Required)

### 1.1 Register User
**Method**: POST  
**URL**: `/register`  
**Headers**: None  
**Body** (JSON):
```json
{
  "role": "user",
  "name": "John Doe",
  "email": "john@example.com",
  "password": "StrongPass123!",
  "password_confirmation": "StrongPass123!",
  "gender": "male",
  "phone": 1234567890
}
```
**Expected Response**: OTP sent to email, or error if email exists

### 1.2 Verify OTP
**Method**: POST  
**URL**: `/verifyOtp`  
**Headers**: None  
**Body** (JSON):
```json
{
  "email": "john@example.com",
  "otp": "123456"
}
```
**Expected Response**: Token if verified

### 1.3 Login
**Method**: POST  
**URL**: `/login`  
**Headers**: None  
**Body** (JSON):
```json
{
  "email": "john@example.com",
  "password": "StrongPass123!"
}
```
**Expected Response**: Token if verified

### 1.4 Get All Available Units
**Method**: GET  
**URL**: `/units`  
**Headers**: None  
**Body**: None  
**Expected Response**: List of available units

### 1.5 Get Unit Details
**Method**: GET  
**URL**: `/unit/{id}` (replace {id} with unit ID)  
**Headers**: None  
**Body**: None  
**Expected Response**: Unit details with rooms and beds

---

## 2. User Routes (Student - Requires Authentication)

### 2.1 Get Unit Details (Authenticated)
**Method**: GET  
**URL**: `/unit/{id}`  
**Headers**: `Authorization: Bearer {token}`  
**Body**: None  
**Expected Response**: Unit details

### 2.2 Book Unit
**Method**: POST  
**URL**: `/user/book/{unit_id}` (replace {unit_id} with unit ID)  
**Headers**: `Authorization: Bearer {token}`  
**Body** (JSON):
```json
{
  "start_date": "2026-05-01",
  "end_date": "2026-05-05",
  "total_price": 500.00,
  "agreement": true
}
```
**Note**: If the unit has terms_conditions, agreement must be true
**Expected Response**: Booking created

### 2.3 Rate Unit
**Method**: POST  
**URL**: `/unit/rate/{unit_id}`  
**Headers**: `Authorization: Bearer {token}`  
**Body** (JSON):
```json
{
  "rating": 5,
  "comment": "Great place!"
}
```
**Expected Response**: Review created

### 2.4 Cancel Booking
**Method**: DELETE  
**URL**: `/unit/book/{booking_id}`  
**Headers**: `Authorization: Bearer {token}`  
**Body**: None  
**Expected Response**: Booking cancelled

### 2.5 Logout
**Method**: POST  
**URL**: `/logout`  
**Headers**: `Authorization: Bearer {token}`  
**Body**: None  
**Expected Response**: Logged out

---

## 3. Owner Routes (Requires Owner Authentication)

### 3.1 Get Owner's Units
**Method**: GET  
**URL**: `/unit`  
**Headers**: `Authorization: Bearer {token}`  
**Body**: None  
**Expected Response**: Owner's units list

### 3.2 Get Unit Details
**Method**: GET  
**URL**: `/unit/{unit_id}`  
**Headers**: `Authorization: Bearer {token}`  
**Body**: None  
**Expected Response**: Unit details

### 3.3 Create Unit
**Method**: POST  
**URL**: `/unit`  
**Headers**: `Authorization: Bearer {token}`  
**Body** (JSON):
```json
{
  "city_id": 1,
  "area": "Downtown",
  "street": "Main Street",
  "building_no": 123,
  "floor": 5,
  "unit_no": "A5",
  "rooms_count": 3,
  "bathrooms_count": 2,
  "description": "Spacious apartment",
  "terms_conditions": "No smoking, no pets allowed",
  "price_per_month": 1000.00,
  "price_per_term": 3000.00,
  "status": "available"
}
```
**Expected Response**: Unit created with rooms_count

### 3.4 Update Room with Beds
**Method**: PATCH  
**URL**: `/room/{room_id}` (replace {room_id} with room ID)  
**Headers**: `Authorization: Bearer {token}`  
**Body** (JSON):
```json
{
  "beds": [
    {
      "bed_number": 1,
      "price": 50.00,
      "status": "available"
    },
    {
      "bed_number": 2,
      "price": 50.00,
      "status": "available"
    }
  ]
}
```
**Expected Response**: Room updated with beds

### 3.5 Update Unit
**Method**: PATCH  
**URL**: `/unit/{unit_id}`  
**Headers**: `Authorization: Bearer {token}`  
**Body** (JSON):
```json
{
  "description": "Updated description",
  "terms_conditions": "Updated terms",
  "price_per_month": 1200.00
}
```
**Expected Response**: Unit updated

### 3.6 Delete Unit
**Method**: DELETE  
**URL**: `/unit/{unit_id}`  
**Headers**: `Authorization: Bearer {token}`  
**Body**: None  
**Expected Response**: Unit deleted

### 3.8 Get Notifications
**Method**: GET  
**URL**: `/notifications`  
**Headers**: `Authorization: Bearer {token}`  
**Body**: None  
**Expected Response**: Notifications list

### 3.9 Mark Notification as Read
**Method**: PATCH  
**URL**: `/notifications/{notification_id}/read`  
**Headers**: `Authorization: Bearer {token}`  
**Body**: None  
**Expected Response**: Notification marked as read

### 3.10 Logout
**Method**: POST  
**URL**: `/logout`  
**Headers**: `Authorization: Bearer {token}`  
**Body**: None  
**Expected Response**: Logged out

---

## 4. Admin Routes (Requires Admin Authentication)

### 4.1 Get All Users
**Method**: GET  
**URL**: `/admin/users`  
**Headers**: `Authorization: Bearer {token}`  
**Body**: None  
**Expected Response**: Users list

### 4.2 Update User Status
**Method**: PATCH  
**URL**: `/admin/users/{user_id}/status`  
**Headers**: `Authorization: Bearer {token}`  
**Body** (JSON):
```json
{
  "status": "active"
}
```
**Expected Response**: User status updated

### 4.3 Get All Units
**Method**: GET  
**URL**: `/admin/units`  
**Headers**: `Authorization: Bearer {token}`  
**Body**: None  
**Expected Response**: Units list

### 4.4 Update Unit Status
**Method**: PATCH  
**URL**: `/admin/units/{unit_id}/status`  
**Headers**: `Authorization: Bearer {token}`  
**Body** (JSON):
```json
{
  "status": "available"
}
```
**Expected Response**: Unit status updated

### 4.5 Get All Bookings
**Method**: GET  
**URL**: `/admin/bookings`  
**Headers**: `Authorization: Bearer {token}`  
**Body**: None  
**Expected Response**: Bookings list

---

## Sample Data for Testing

### Cities (for reference)
- ID: 1, Name: "Cairo"
- ID: 2, Name: "Alexandria"

### Users
- Admin: email: "admin@houstd.com", password: "admin123"
- Owner: email: "owner@houstd.com", password: "owner123"
- User: email: "user@houstd.com", password: "user123"

### Units
- Use IDs returned from API calls

### Testing Flow
1. Register/Login to get token
2. Use token in Authorization header
3. Test endpoints based on user role
4. Check response status and data structure</content>
<parameter name="filePath">d:\Finail Project\Houstd_API\API_Postman_Documentation.md