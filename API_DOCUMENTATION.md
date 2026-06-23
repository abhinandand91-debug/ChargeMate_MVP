# ChargeMate MVP Backend API Specification

This document details the RESTful API endpoints required to support the modern, high-fidelity **ChargeMate MVP** Android application (Kotlin Jetpack Compose). 

---

## 1. Authentication & Session Services

### 1.1 Owner/Driver Authentication (Gateway Login)
Provides session management to distinguish between high-level roles (`EV Driver` and `Residential Host`).

* **Endpoint:** `POST /api/v1/auth/login`
* **Content-Type:** `application/json`
* **Headers:** `Accept: application/json`

**Request Payload:**
```json
{
  "email": "driver@chargemate.com",
  "password": "hashed_or_plain_password",
  "role": "DRIVER" // Options: "DRIVER" | "HOST"
}
```

**Successful Response (`200 OK`):**
```json
{
  "status": "success",
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "user": {
    "id": "usr_driver_john72",
    "name": "John Doe",
    "email": "driver@chargemate.com",
    "phone": "+15551234567",
    "role": "DRIVER"
  },
  "driverProfile": {
    "id": "driver_john72",
    "vehiclePlate": "EV-999-CA",
    "walletBalance": 50.00
  }
}
```

**Alternative Host Profile Response (`200 OK`):**
```json
{
  "status": "success",
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "user": {
    "id": "usr_host_alice84",
    "name": "Alice Smith",
    "email": "host@chargemate.com",
    "phone": "+15559876543",
    "role": "HOST"
  },
  "hostProfile": {
    "id": "host_alice84",
    "rating": 4.9,
    "joinedDate": "2026-01-15T08:00:00Z"
  }
}
```

**Error Response (`401 Unauthorized`):**
```json
{
  "status": "error",
  "errorCode": "INVALID_CREDENTIALS",
  "message": "Invalid server email or password combination."
}
```

---

## 2. Charging Stations Management

### 2.1 Retrieve All Available Charging Stations
Returns the active map-markers or list of nearby residential/commercial charging points.

* **Endpoint:** `GET /api/v1/stations`
* **Headers:** `Authorization: Bearer <token>`

**Successful Response (`200 OK`):**
```json
[
  {
    "id": "station_1",
    "hostId": "host_alice84",
    "stationName": "Sunnyvale Green Driveway Charge",
    "address": "148 S Sunnyvale Ave, Sunnyvale, CA 94086",
    "pricePerHour": 3.50,
    "isAvailable": true,
    "chargerType": "Level 2 (J1772)",
    "coordinates": {
      "latitude": 37.37123,
      "longitude": -122.03192
    }
  },
  {
    "id": "station_2",
    "hostId": "host_bob32",
    "stationName": "Metro Mall Commercial Hub",
    "address": "550 El Camino Real, Redwoods, CA 94087",
    "pricePerHour": 5.00,
    "isAvailable": true,
    "chargerType": "DC Fast (CCS)",
    "coordinates": {
      "latitude": 37.48412,
      "longitude": -122.22784
    }
  }
]
```

### 2.2 Retrieve Charging Station Details (Used during QR Scan & Details)
Obtains specific parameters of a charging station, normally mapped directly to scanning an active hardware/printed QR code.

* **Endpoint:** `GET /api/v1/stations/{stationId}`
* **Headers:** `Authorization: Bearer <token>`

**Successful Response (`200 OK`):**
```json
{
  "id": "station_1",
  "hostId": "host_alice84",
  "stationName": "Sunnyvale Green Driveway Charge",
  "address": "148 S Sunnyvale Ave, Sunnyvale, CA 94086",
  "pricePerHour": 3.50,
  "isAvailable": true,
  "hostName": "Alice Smith",
  "hostRating": 4.8
}
```

### 2.3 Register New Charging Station (Host flow)
Enables local hosts to declare, describe, and initialize their driveway/commercial chargers.

* **Endpoint:** `POST /api/v1/stations`
* **Content-Type:** `application/json`
* **Headers:** `Authorization: Bearer <token>`

**Request Payload:**
```json
{
  "stationName": "Oak Ridge Fast Charger",
  "address": "290 Oak Ridge Rd, San Jose, CA 95112",
  "pricePerHour": 4.25,
  "isAvailable": true
}
```

**Successful Response (`201 Created`):**
```json
{
  "id": "station_sj_9921",
  "hostId": "host_alice84",
  "stationName": "Oak Ridge Fast Charger",
  "address": "290 Oak Ridge Rd, San Jose, CA 95112",
  "pricePerHour": 4.25,
  "isAvailable": true
}
```

### 2.4 Update Charger Rate / Static Details
Provides a light patch operation for hosts modifying active charger billing pricing.

* **Endpoint:** `PATCH /api/v1/stations/{stationId}/rate`
* **Content-Type:** `application/json`
* **Headers:** `Authorization: Bearer <token>`

**Request Payload:**
```json
{
  "pricePerHour": 3.75
}
```

**Successful Response (`200 OK`):**
```json
{
  "id": "station_1",
  "pricePerHour": 3.75,
  "message": "Pricing update applied successfully."
}
```

---

## 3. Booking & Reservation Services

### 3.1 Book/Reserve a Charging Spot (Driver Flow)
Allows electronic queue reservation, scheduling slot hours, and locking total pre-calculated billing values.

* **Endpoint:** `POST /api/v1/bookings`
* **Content-Type:** `application/json`
* **Headers:** `Authorization: Bearer <token>`

**Request Payload:**
```json
{
  "stationId": "station_1",
  "selectedHours": 3.0,
  "pricePerHour": 3.50
}
```

**Successful Response (`201 Created`):**
```json
{
  "id": "booking_932a81",
  "driverId": "driver_john72",
  "stationId": "station_1",
  "selectedHours": 3.0,
  "pricePerHour": 3.50,
  "totalAmount": 10.50,
  "bookingStatus": "PENDING"
}
```

### 3.2 List All Current Bookings (Combined Flow)
Retrieve booking transaction logs. Query parameters help filters context.

* **Endpoint:** `GET /api/v1/bookings`
* **Headers:** `Authorization: Bearer <token>`
* **Parameters (Optional):**
  * `driverId` (e.g. `?driverId=driver_john72`)
  * `hostId` (e.g. `?hostId=host_alice84`)

**Successful Response (`200 OK`):**
```json
[
  {
    "id": "booking_932a81",
    "driverId": "driver_john72",
    "stationId": "station_1",
    "stationName": "Sunnyvale Green Driveway Charge",
    "selectedHours": 3.0,
    "pricePerHour": 3.50,
    "totalAmount": 10.50,
    "bookingStatus": "PENDING",
    "createdAt": "2026-06-23T11:00:00Z"
  }
]
```

### 3.3 Update Booking Status (Host Approval or Driver Complete)
Enables transitions through key reservation lifecycles (`PENDING` -> `APPROVED` -> `COMPLETED` or `CANCELLED`).

* **Endpoint:** `PATCH /api/v1/bookings/{bookingId}/status`
* **Content-Type:** `application/json`
* **Headers:** `Authorization: Bearer <token>`

**Request Payload:**
```json
{
  "bookingStatus": "APPROVED" // Options: "APPROVED" | "COMPLETED" | "CANCELLED"
}
```

**Successful Response (`200 OK`):**
```json
{
  "bookingId": "booking_932a81",
  "bookingStatus": "APPROVED",
  "updatedAt": "2026-06-23T11:15:30Z"
}
```
