# ChargeMate - Backend Developer Integration & Migration Guide

This document is a comprehensive guide for the **Backend (BE) Developer** to transition the **ChargeMate** Android application from its current local falling-back mock network client to a production-ready cloud backend.

---

## 1. Global Specifications & System Requirements

1. **Protocol:** RESTful JSON APIs over HTTPS.
2. **Currency Standard:** All amounts, wallet balances, and pricing rates MUST be processed and stored in **Indian Rupees (₹)**.
3. **Authentication Scheme:** JSON Web Token (JWT) Bearer Authentication.
   * Header format: `Authorization: Bearer <JWT_TOKEN>`
4. **Dates & Timestamps:** ISO-8601 UTC format: `YYYY-MM-DDTHH:mm:ss.SSSZ`.
5. **Real-time Lifecycle State:** Stations can dynamically transition between `Available` and `Occupied (Charging)`. This status is derived by checking if there is an active `APPROVED` booking for the station at the current system time.

---

## 2. Complete REST API Specifications

### 2.1 Authentication & Profile Services

All endpoints below do not require an active Bearer Token, except the user profile updates.

#### 2.1.1 User Login
* **Endpoint:** `POST /api/v1/auth/login`
* **Content-Type:** `application/json`

**Request Payload:**
```json
{
  "email": "driver@chargemate.in",
  "password": "plain_or_hashed_password",
  "role": "DRIVER" // Options: "DRIVER" | "HOST"
}
```

**Successful Response (`200 OK` - DRIVER Role):**
```json
{
  "status": "success",
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJkcml2ZXJfMTIzIiwiZXhwIjoxNzE5ODAzMjAwfQ...",
  "user": {
    "id": "usr_driver_john_99",
    "name": "John Doe",
    "email": "driver@chargemate.in",
    "role": "DRIVER"
  },
  "driverProfile": {
    "id": "driver_john_99",
    "vehiclePlate": "MH-12-EV-2026",
    "walletBalance": 500.00
  },
  "message": "Login successful"
}
```

**Successful Response (`200 OK` - HOST Role):**
```json
{
  "status": "success",
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJob3N0XzQ1NiIsImV4cCI6MTcxOTgwMzIwMH0...",
  "user": {
    "id": "usr_host_amit_44",
    "name": "Amit Sharma",
    "email": "host@chargemate.in",
    "role": "HOST"
  },
  "hostProfile": {
    "id": "host_amit_44",
    "rating": 4.9,
    "joinedDate": "2026-01-10T05:30:00.000Z"
  },
  "message": "Login successful"
}
```

#### 2.1.2 Driver Wallet Top-Up
* **Endpoint:** `POST /api/v1/driver/topup`
* **Headers:** `Authorization: Bearer <token>`
* **Content-Type:** `application/json`

**Request Payload:**
```json
{
  "userId": "usr_driver_john_99",
  "amount": 200.00
}
```

**Successful Response (`200 OK`):**
```json
{
  "status": "success",
  "userId": "usr_driver_john_99",
  "walletBalance": 700.00,
  "message": "Wallet topped up successfully by ₹200.00."
}
```

---

### 2.2 Charging Stations Management (Host & Driver APIs)

All station endpoints require headers with `Authorization: Bearer <token>`.

#### 2.2.1 Retrieve All Available Charging Stations (Map and List View)
Returns a list of all active charging stations with coordinate mappings.
* **Endpoint:** `GET /api/v1/stations`

**Successful Response (`200 OK`):**
```json
[
  {
    "id": "station_pune_1",
    "hostId": "host_amit_44",
    "stationName": "Deccan Gymkhana Green Station",
    "address": "Block 4, Deccan Road, Pune, Maharashtra 411004",
    "pricePerHour": 150.00,
    "isAvailable": true,
    "chargerType": "DC Fast (CCS2)",
    "powerKw": 50.0,
    "latitude": 18.5204,
    "longitude": 73.8567,
    "imageUrl": "https://images.unsplash.com/photo-1563720223185-11003d516935?w=500"
  },
  {
    "id": "station_pune_2",
    "hostId": "host_bob_88",
    "stationName": "Koregaon Park Residential Charger",
    "address": "Lane 5, Koregaon Park, Pune, Maharashtra 411001",
    "pricePerHour": 95.00,
    "isAvailable": false,
    "chargerType": "AC Type 2",
    "powerKw": 11.0,
    "latitude": 18.5362,
    "longitude": 73.8930,
    "imageUrl": null
  }
]
```

#### 2.2.2 Register a New Charging Station (Host Flow)
* **Endpoint:** `POST /api/v1/stations`
* **Content-Type:** `application/json`

**Request Payload:**
```json
{
  "stationName": "Kothrud Express Charging Point",
  "address": "DP Road, Kothrud, Pune 411038",
  "pricePerHour": 120.00,
  "isAvailable": true,
  "chargerType": "DC Fast (CCS2)",
  "powerKw": 30.0,
  "latitude": 18.5074,
  "longitude": 73.8077,
  "imageUrl": "https://example.com/images/kothrud_charger.jpg"
}
```

**Successful Response (`201 Created`):**
```json
{
  "id": "station_pune_99",
  "hostId": "host_amit_44",
  "stationName": "Kothrud Express Charging Point",
  "address": "DP Road, Kothrud, Pune 411038",
  "pricePerHour": 120.00,
  "isAvailable": true,
  "chargerType": "DC Fast (CCS2)",
  "powerKw": 30.0,
  "latitude": 18.5074,
  "longitude": 73.8077,
  "imageUrl": "https://example.com/images/kothrud_charger.jpg"
}
```

#### 2.2.3 Update Station Details (Edit All Details)
Allows comprehensive modification of station fields, including location pins, rates, and naming.
* **Endpoint:** `PATCH /api/v1/stations/{id}/rate`
* **Content-Type:** `application/json`

**Request Payload:**
```json
{
  "pricePerHour": 135.00,
  "stationName": "Kothrud Superfast Charging Point",
  "address": "DP Road, Near Petrol Pump, Kothrud, Pune 411038",
  "chargerType": "DC Fast (CCS2)",
  "powerKw": 50.0,
  "latitude": 18.5074,
  "longitude": 73.8077,
  "imageUrl": "https://example.com/images/kothrud_charger_upgraded.jpg"
}
```

**Successful Response (`200 OK`):**
```json
{
  "id": "station_pune_99",
  "pricePerHour": 135.00,
  "stationName": "Kothrud Superfast Charging Point",
  "address": "DP Road, Near Petrol Pump, Kothrud, Pune 411038",
  "chargerType": "DC Fast (CCS2)",
  "powerKw": 50.0,
  "latitude": 18.5074,
  "longitude": 73.8077,
  "imageUrl": "https://example.com/images/kothrud_charger_upgraded.jpg",
  "message": "Station details updated successfully."
}
```

---

### 2.3 Booking & Session Operations

#### 2.3.1 Create a Booking (Driver Checkout Flow)
Initiates a spot reservation. The driver wallet balance will lock equivalent total credits.
* **Endpoint:** `POST /api/v1/bookings`
* **Content-Type:** `application/json`

**Request Payload:**
```json
{
  "stationId": "station_pune_1",
  "selectedHours": 2.5,
  "pricePerHour": 150.00
}
```

**Successful Response (`201 Created`):**
```json
{
  "id": "booking_chg_8912",
  "driverId": "driver_john_99",
  "stationId": "station_pune_1",
  "stationName": "Deccan Gymkhana Green Station",
  "selectedHours": 2.5,
  "pricePerHour": 150.00,
  "totalAmount": 375.00,
  "bookingStatus": "PENDING",
  "createdAt": "2026-07-01T08:45:00.000Z"
}
```

#### 2.3.2 List Bookings (Combined Driver & Host History)
* **Endpoint:** `GET /api/v1/bookings`

**Successful Response (`200 OK`):**
```json
[
  {
    "id": "booking_chg_8912",
    "driverId": "driver_john_99",
    "stationId": "station_pune_1",
    "stationName": "Deccan Gymkhana Green Station",
    "selectedHours": 2.5,
    "pricePerHour": 150.00,
    "totalAmount": 375.00,
    "bookingStatus": "APPROVED",
    "createdAt": "2026-07-01T08:45:00.000Z"
  }
]
```

#### 2.3.3 Update Booking Status (Approval, Cancellations & Completion)
Transitions the session lifecycle. Options: `APPROVED`, `COMPLETED`, `CANCELLED`.
* **Endpoint:** `PATCH /api/v1/bookings/{id}/status`
* **Content-Type:** `application/json`

**Request Payload:**
```json
{
  "bookingStatus": "APPROVED"
}
```

**Successful Response (`200 OK`):**
```json
{
  "bookingId": "booking_chg_8912",
  "bookingStatus": "APPROVED",
  "updatedAt": "2026-07-01T08:50:00.000Z"
}
```

---

## 3. How the Android App Connects to the Live Server

The client application is 100% structured with standard Retrofit/Moshi interfaces mapped perfectly to the above JSON contracts. To switch the client from local fallback to your live API:

1. **Configure Environment:** In the `.env` file (configured in the AI Studio Secrets panel), supply the production base URL:
   ```env
   BASE_URL=https://api.yourdomain.com/
   ```
2. **Implementation Reference:**
   * **API Interface:** `com.example.data.network.ChargeMateApiService` declares all matching routes, parameters, and payloads.
   * **Networking Client:** `com.example.data.network.NetworkClient` initializes the standard Retrofit instance utilizing OkHttpClient with interceptor loggers and token headers.
   * **Repository Swapping:** To enforce server synchronization globally, ensure `com.example.data.repository.ApiChargingRepository` is injected instead of `DummyChargingRepository`.

The current client codebase is fully ready to synchronize with this API without any client-side layout adjustments.
