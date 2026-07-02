# ChargeMate: Backend Integration Documentation

This document serves as the official specification for the ChargeMate REST API. It outlines the architectural patterns, security controls, database expectations, and exact request/response schemas for both **Host (Provider)** and **Driver (User)** flows.

---

## 1. System Architecture & Flow

ChargeMate operates on a hardware-software bridge model where physical charging connectors are outfitted with uniquely generated QR codes containing deep links (`chargemate://station/{stationId}`). 

### The Security & Relay Lock Handshake
To prevent double-charging conflicts, safety hazards, and grid overloads, the platform enforces a **State-Check-Before-Unlock** flow:
1. **Host registers a station** -> The backend generates a secure unique ID and a QR code with `chargemate://station/{stationId}`.
2. **Driver scans QR code** -> The app initiates a real-time status check with the backend.
3. **Backend checks IoT lock state** -> If the station's relay state is active (`isAvailable == false` or an active `APPROVED` booking exists), the backend returns a locked response.
4. **App blocks payment/selection** -> The UI alerts the driver with a *"Charger Already in Use"* error.
5. **Session unlock** -> If free, the driver completes the selection and payment. The backend triggers the physical IoT relay to unlock, changing status to occupied.

---

## 2. Global Request/Response Headers

All requests to the ChargeMate API must contain the following headers:

| Header Name | Type | Description | Required |
| :--- | :--- | :--- | :--- |
| `Content-Type` | String | Must be `application/json` | Yes |
| `Authorization` | String | Bearer authentication token (`Bearer <jwt_token>`) | Yes (except Auth routes) |
| `X-Device-Id` | String | Unique identifier of the driver's phone or host terminal | Yes |

---

## 3. Data Models (JSON Schema Representation)

### ChargingStation
```json
{
  "id": "stat_9a2b81ce",
  "hostId": "host_4f11a9cd",
  "stationName": "Pune Central Mall Pier-A",
  "address": "S B Road, Shivaji Nagar, Pune, MH, 411016",
  "pricePerHour": 120.00,
  "isAvailable": true,
  "chargerType": "CCS Type 2",
  "powerKw": 22.0,
  "latitude": 18.5204,
  "longitude": 73.8567,
  "imageUrl": "https://images.chargemate.com/stations/stat_9a2b81ce.jpg"
}
```

### EVProfile
```json
{
  "id": "ev_p_7d81f211",
  "userId": "user_3b1180fa",
  "brand": "Tata",
  "model": "Nexon EV",
  "variant": "Max Lux",
  "connectors": ["Type 2", "CCS2"],
  "maxACPowerKw": 7.2,
  "maxDCPowerKw": 50.0
}
```

### ChargingBooking
```json
{
  "id": "book_e762c901",
  "driverId": "user_3b1180fa",
  "stationId": "stat_9a2b81ce",
  "selectedHours": 2.0,
  "pricePerHour": 120.00,
  "totalAmount": 240.00,
  "bookingStatus": "APPROVED", 
  "createdAt": "2026-07-02T11:45:00Z"
}
```
*Note: `bookingStatus` values can be: `"PENDING"`, `"APPROVED"`, `"COMPLETED"`, `"CANCELLED"`.*

---

## 4. Endpoints Reference

### 4.1 Authentication Endpoints

#### `POST /api/v1/auth/login`
Authenticates a User (Host or Driver).
* **Request:**
  ```json
  {
    "email": "user@example.com",
    "password": "hashed_password"
  }
  ```
* **Response (Success - 200 OK):**
  ```json
  {
    "token": "eyJhbGciOiJIUzI1NiIsIn...",
    "user": {
      "id": "user_3b1180fa",
      "name": "Arjun Sharma",
      "email": "user@example.com",
      "phone": "+919876543210"
    },
    "role": "DRIVER" 
  }
  ```

---

### 4.2 Station Management (Host Flow)

#### `GET /api/v1/host/stations`
Retrieves all charging stations registered by the authenticated host.
* **Response (Success - 200 OK):**
  ```json
  [
    {
      "id": "stat_9a2b81ce",
      "hostId": "host_4f11a9cd",
      "stationName": "Pune Central Mall Pier-A",
      "address": "S B Road, Shivaji Nagar, Pune, MH, 411016",
      "pricePerHour": 120.0,
      "isAvailable": true,
      "chargerType": "CCS Type 2",
      "powerKw": 22.0,
      "latitude": 18.5204,
      "longitude": 73.8567,
      "imageUrl": "https://images.chargemate.com/stations/stat_9a2b81ce.jpg"
    }
  ]
  ```

#### `POST /api/v1/host/stations`
Registers a new manless charging station on the network.
* **Request:**
  ```json
  {
    "stationName": "Koregaon Park Plaza Base-B",
    "address": "Lane 5, Koregaon Park, Pune, MH, 411001",
    "pricePerHour": 150.00,
    "chargerType": "CCS2",
    "powerKw": 50.0,
    "latitude": 18.5362,
    "longitude": 73.8930
  }
  ```
* **Response (Created - 211 Created):**
  ```json
  {
    "id": "stat_5d9c12bb",
    "hostId": "host_4f11a9cd",
    "stationName": "Koregaon Park Plaza Base-B",
    "address": "Lane 5, Koregaon Park, Pune, MH, 411001",
    "pricePerHour": 150.00,
    "isAvailable": true,
    "chargerType": "CCS2",
    "powerKw": 50.0,
    "latitude": 18.5362,
    "longitude": 73.8930,
    "imageUrl": null
  }
  ```

#### `PUT /api/v1/host/stations/{stationId}`
Updates structural details (such as price, power, address) for an existing station.
* **Request:**
  ```json
  {
    "stationName": "Koregaon Park Plaza Base-B (High Speed)",
    "address": "Lane 5, Koregaon Park, Pune, MH, 411001",
    "pricePerHour": 180.00,
    "chargerType": "CCS2",
    "powerKw": 60.0
  }
  ```
* **Response (Success - 200 OK):**
  ```json
  {
    "id": "stat_5d9c12bb",
    "hostId": "host_4f11a9cd",
    "stationName": "Koregaon Park Plaza Base-B (High Speed)",
    "address": "Lane 5, Koregaon Park, Pune, MH, 411001",
    "pricePerHour": 180.00,
    "isAvailable": true,
    "chargerType": "CCS2",
    "powerKw": 60.0,
    "latitude": 18.5362,
    "longitude": 73.8930,
    "imageUrl": null
  }
  ```

#### `DELETE /api/v1/host/stations/{stationId}`
Removes a station from the grid database.
* **Response (Success - 204 No Content):** `Empty Body`

---

### 4.3 QR Code Validation & Lock Check (Driver Flow)

#### `GET /api/v1/stations/{stationId}/qr-validate`
Validates a QR Code scanned by the Driver before entering the billing, payment, or duration screens. Checks if the station's physically connected relay is free or locked.
* **Response (Success/Free - 200 OK):**
  ```json
  {
    "stationId": "stat_9a2b81ce",
    "stationName": "Pune Central Mall Pier-A",
    "isAvailable": true,
    "currentLockStatus": "UNLOCKED_READY",
    "message": "Physical charger is ready to be coupled."
  }
  ```
* **Response (Locked/Occupied - 423 Locked):**
  ```json
  {
    "stationId": "stat_9a2b81ce",
    "stationName": "Pune Central Mall Pier-A",
    "isAvailable": false,
    "currentLockStatus": "LOCKED_IN_USE",
    "activeBookingId": "book_e762c901",
    "message": "Cannot proceed: The IoT power relay at this station is active and delivering energy to another vehicle."
  }
  ```

---

### 4.4 Stations Query & Compatibility Filtering (Driver Flow)

#### `GET /api/v1/driver/stations`
Retrieves charging stations for map visualization. Supports coordinate bounding box filtering and active vehicle compatibility filtering based on the Driver's registered EV profile.

* **Parameters:**
  * `lat`: Float (Current Driver Center Latitude)
  * `lon`: Float (Current Driver Center Longitude)
  * `radiusKm`: Double (Default: 10.0)
  * `compatibleWithProfile`: String (Optional EVProfile ID for compatibility check)
  * `carryingOwnCharger`: Boolean (Optional, default: `false`. When `true`, enables BYOC mode, bypassing connector checks for universal socket-based chargers)

#### Compatibility Filtering Logic (Mandatory Backend Implementation):
When `compatibleWithProfile` is supplied, the backend must execute the following database query logic:
1. Fetch the `EVProfile` associated with the provided ID.
2. Filter the stations to only include those where:
   - **Direct Connector Match:** At least one connector in the station's configuration (`chargerType`) matches the driver's list of `connectors` (case-insensitive, ignores spacing).
   - **BYOC Socket Match (Bring Your Own Cable):** If `carryingOwnCharger` is `true`, and the station's `chargerType` is a universal socket type (e.g. "Wall Outlet", "Type 2", "Universal Socket", or contains "outlet", "socket" or "type2" case-insensitively), it is treated as matching because the driver can use their own adapter/cable.
   - **Power Suitability:** The station's peak delivery speed (`powerKw`) is less than or equal to the vehicle's maximum capability:
     - If `chargerType` is AC (e.g. Type 2, AC Charger): Compare against `maxACPowerKw` (bypass if BYOC is used, as the portable charger handles throttling safely).
     - If `chargerType` is DC (e.g. CCS2, DC Fast Charger): Compare against `maxDCPowerKw`.

* **Request Example:**
  `GET /api/v1/driver/stations?lat=18.5204&lon=73.8567&radiusKm=5&compatibleWithProfile=ev_p_7d81f211`

* **Response (Success - 200 OK):**
  ```json
  [
    {
      "id": "stat_9a2b81ce",
      "hostId": "host_4f11a9cd",
      "stationName": "Pune Central Mall Pier-A",
      "address": "S B Road, Shivaji Nagar, Pune, MH, 411016",
      "pricePerHour": 120.0,
      "isAvailable": true,
      "chargerType": "CCS Type 2",
      "powerKw": 22.0,
      "latitude": 18.5204,
      "longitude": 73.8567,
      "imageUrl": "https://images.chargemate.com/stations/stat_9a2b81ce.jpg"
    }
  ]
  ```

---

### 4.5 Booking & Energy Delivery Session

#### `POST /api/v1/bookings`
Creates an energy booking session. Once verified, the server signals the hardware relay of the charging station via WebSockets or MQTT to supply power.
* **Request:**
  ```json
  {
    "stationId": "stat_9a2b81ce",
    "selectedHours": 2.0,
    "paymentMethod": "WALLET"
  }
  ```
* **Response (Success - 201 Created):**
  ```json
  {
    "id": "book_e762c901",
    "driverId": "user_3b1180fa",
    "stationId": "stat_9a2b81ce",
    "selectedHours": 2.0,
    "pricePerHour": 120.00,
    "totalAmount": 240.00,
    "bookingStatus": "APPROVED",
    "createdAt": "2026-07-02T11:45:00Z"
  }
  ```

#### `POST /api/v1/bookings/{bookingId}/stop`
Manually terminates the charging session early. The backend sends a cutoff instruction to the physical IoT relay and calculates the actual refund based on precise energy delivered.
* **Response (Success - 200 OK):**
  ```json
  {
    "id": "book_e762c901",
    "bookingStatus": "COMPLETED",
    "actualChargedHours": 1.25,
    "refundAmount": 90.00,
    "walletBalanceAfterRefund": 140.00
  }
  ```

---

## 5. IoT Hardware Communication Integration

The physical charging controllers utilize an ESP32 or Raspberry Pi Pico W gateway communicating over **MQTT (Message Queuing Telemetry Transport)**.

### MQTT Topic Topology:
* **Relay Cutoff/Unlock Commands (Server -> Hardware):**
  `chargemate/stations/{stationId}/control`
  * Payload to Unlock: `{"relay": 1, "durationMinutes": 120}`
  * Payload to Lock/Cutoff: `{"relay": 0}`

* **Relay Telemetry Status (Hardware -> Server):**
  `chargemate/stations/{stationId}/status`
  * Payload: `{"online": true, "relayState": 1, "currentDrawAmps": 16.5, "deliveredKwh": 8.42}`

Backend developers must implement an MQTT broker connection (e.g. HiveMQ, EMQX) to handle real-time relay telemetry and align it with database states.
