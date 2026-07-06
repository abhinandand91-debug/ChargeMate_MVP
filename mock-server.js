/**
 * ChargeMate MVP - Fast Local Mock Backend Server
 * 
 * Perfect for local testing and development. Designed to work directly with 
 * the ChargeMate Android App or clients like Postman.
 * 
 * HOW TO RUN:
 * 1. Make sure Node.js is installed on your computer.
 * 2. In your terminal, run:
 *    npm install express cors jsonwebtoken
 * 3. Start the server:
 *    node mock-server.js
 * 4. The server runs on http://localhost:3000
 */

const express = require('express');
const cors = require('cors');
const jwt = require('jsonwebtoken');

const app = express();
const PORT = 3000;
const JWT_SECRET = process.env.JWT_SECRET || "chargemate-super-secret-key-12345";

// Middleware
app.use(cors());
app.use(express.json());

// Log incoming API calls
app.use((req, res, next) => {
    console.log(`[${new Date().toISOString()}] ${req.method} ${req.url}`);
    next();
});

// Mock Database (In-Memory State)
let stations = [];

let bookings = [];
let walletBalances = {}; // userId -> balance (In-memory Wallet Map)

let stationIntents = {
    "station_seed_1": ["driver_23", "driver_45", "driver_67"],
    "station_seed_2": ["driver_12"],
    "station_seed_3": ["driver_8", "driver_9", "driver_10", "driver_11", "driver_12"]
};

// Authorization Middleware
const requireAuth = (req, res, next) => {
    const authHeader = req.headers['authorization'];
    if (!authHeader) {
        return res.status(401).json({
            success: false,
            message: "Authorization token required",
            errorCode: "AUTH_REQUIRED"
        });
    }
    if (!authHeader.startsWith('Bearer ')) {
        return res.status(401).json({
            success: false,
            message: "Authorization header must match Bearer token shape",
            errorCode: "INVALID_TOKEN_FORMAT"
        });
    }
    const token = authHeader.substring(7);
    try {
        const decoded = jwt.verify(token, JWT_SECRET);
        req.user = decoded;
        next();
    } catch (err) {
        return res.status(401).json({
            success: false,
            message: "Invalid or expired authorization token",
            errorCode: "INVALID_TOKEN"
        });
    }
};

// ==========================================
// 1. AUTHENTICATION SERVICE
// ==========================================
app.post('/api/v1/auth/login', (req, res) => {
    const { email, password, role } = req.body;

    if (!email || !password) {
        return res.status(400).json({
            status: "error",
            message: "Missing email or password."
        });
    }

    // Basic password validation
    if (password.length < 4) {
        return res.status(401).json({
            status: "error",
            message: "Password must be at least 4 characters long."
        });
    }

    const emailPrefix = email.split('@')[0];
    const uppercaseName = emailPrefix.charAt(0).toUpperCase() + emailPrefix.slice(1);
    const mockUserId = role === "DRIVER" ? `driver_${emailPrefix}` : `host_${emailPrefix}`;

    // Create a mock JSON Web Token (JWT)
    const token = jwt.sign({ id: mockUserId, email, role }, JWT_SECRET, { expiresIn: '24h' });

    console.log(`Successfully authenticated user: ${email} as ${role}`);

    const response = {
        status: "success",
        token: token,
        user: {
            id: `usr_${mockUserId}`,
            name: uppercaseName,
            email: email,
            role: role
        }
    };

    if (role === "DRIVER") {
        // Ensure wallet balance persists/syncs within server session
        let balance = walletBalances[mockUserId];
        if (balance === undefined) {
            balance = 85.50;
            walletBalances[mockUserId] = balance;
        }
        response.driverProfile = {
            id: mockUserId,
            vehiclePlate: "EV-999-CA",
            walletBalance: balance
        };
    } else {
        response.hostProfile = {
            id: mockUserId,
            rating: 4.8,
            joinedDate: new Date().toISOString()
        };
    }

    res.json(response);
});

// ==========================================
// 2. STATIONS SERVICE
// ==========================================
app.get('/api/v1/stations', requireAuth, (req, res) => {
    res.json(stations);
});

app.get('/api/v1/stations/intents', requireAuth, (req, res) => {
    res.json(stationIntents);
});

app.post('/api/v1/stations/:id/intent', requireAuth, (req, res) => {
    const stationId = req.params.id;
    const driverId = req.user ? req.user.id : "driver_bob99";
    
    if (!stationIntents[stationId]) {
        stationIntents[stationId] = [];
    }
    
    const index = stationIntents[stationId].indexOf(driverId);
    let hasIntent = false;
    if (index > -1) {
        stationIntents[stationId].splice(index, 1);
    } else {
        // Driver can only express intent for one station at a time.
        // Remove driverId from any other stations first.
        Object.keys(stationIntents).forEach(sid => {
            if (sid !== stationId) {
                const idx = stationIntents[sid].indexOf(driverId);
                if (idx > -1) {
                    stationIntents[sid].splice(idx, 1);
                }
            }
        });
        stationIntents[stationId].push(driverId);
        hasIntent = true;
    }
    
    res.json({
        stationId: stationId,
        driverId: driverId,
        hasIntent: hasIntent,
        intentCount: stationIntents[stationId].length
    });
});

app.get('/api/v1/driver/stations', requireAuth, (req, res) => {
    res.json(stations);
});

app.get('/api/v1/host/stations', requireAuth, (req, res) => {
    const hostId = req.user ? req.user.id : "host_alice84";
    const hostStations = stations.filter(s => s.hostId === hostId);
    res.json(hostStations);
});

app.get('/api/v1/stations/:id', requireAuth, (req, res) => {
    const station = stations.find(s => s.id === req.params.id);
    if (!station) {
        return res.status(404).json({
            success: false,
            message: "Station not found",
            errorCode: "STATION_NOT_FOUND"
        });
    }
    res.json(station);
});

app.get('/api/v1/stations/:id/qr-validate', requireAuth, (req, res) => {
    const station = stations.find(s => s.id === req.params.id);
    if (!station) {
        return res.status(404).json({
            success: false,
            message: "Station not found or scanned code is unregistered.",
            errorCode: "QR_STATION_NOT_FOUND"
        });
    }

    // Check if there's any active booking (PENDING, APPROVED, or unexpired HOLD by ANOTHER driver)
    const now = Date.now();
    const activeBooking = bookings.find(b => {
        if (b.stationId !== req.params.id) return false;
        if (b.bookingStatus === "PENDING" || b.bookingStatus === "APPROVED") return true;
        if (b.bookingStatus === "HOLD") {
            const expires = new Date(b.expiresAt).getTime();
            const isMyOwnHold = req.user && b.driverId === req.user.id;
            return expires > now && !isMyOwnHold;
        }
        return false;
    });

    res.json({
        stationId: station.id,
        stationName: station.stationName,
        isAvailable: activeBooking ? false : station.isAvailable,
        currentLockStatus: activeBooking ? "LOCKED_IN_USE" : "UNLOCKED_READY",
        activeBookingId: activeBooking ? activeBooking.id : null,
        message: activeBooking 
            ? "Cannot proceed: The IoT power relay at this station is active and delivering energy to another vehicle."
            : "Physical charger is ready to be coupled."
    });
});

app.post('/api/v1/stations', requireAuth, (req, res) => {
    const { stationName, address, pricePerHour, pricePerKwh, isAvailable, chargerType, powerKw, latitude, longitude, imageUrl } = req.body;
    const price = pricePerHour !== undefined ? pricePerHour : pricePerKwh;
    
    const newStation = {
        id: `station_${Date.now()}`,
        hostId: req.user ? req.user.id : "host_alice84",
        stationName: stationName || "Unnamed Charger",
        address: address || "No Address Supplied",
        pricePerHour: parseFloat(price) || 3.00,
        pricePerKwh: parseFloat(price) || 3.00,
        isAvailable: isAvailable !== undefined ? isAvailable : true,
        chargerType: chargerType || "Level 2 (J1772)",
        powerKw: parseFloat(powerKw) || 11.0,
        latitude: parseFloat(latitude) || 18.5204,
        longitude: parseFloat(longitude) || 73.8567,
        imageUrl: imageUrl || req.body.photos || ""
    };

    stations.push(newStation);
    console.log(`New station added: ${newStation.stationName}`);
    res.status(201).json(newStation);
});

app.post('/api/v1/host/stations', requireAuth, (req, res) => {
    const { stationName, address, pricePerHour, pricePerKwh, isAvailable, chargerType, powerKw, latitude, longitude, imageUrl } = req.body;
    const price = pricePerHour !== undefined ? pricePerHour : pricePerKwh;
    
    const newStation = {
        id: `station_${Date.now()}`,
        hostId: req.user ? req.user.id : "host_alice84",
        stationName: stationName || "Unnamed Charger",
        address: address || "No Address Supplied",
        pricePerHour: parseFloat(price) || 3.00,
        pricePerKwh: parseFloat(price) || 3.00,
        isAvailable: isAvailable !== undefined ? isAvailable : true,
        chargerType: chargerType || "Level 2 (J1772)",
        powerKw: parseFloat(powerKw) || 11.0,
        latitude: parseFloat(latitude) || 18.5204,
        longitude: parseFloat(longitude) || 73.8567,
        imageUrl: imageUrl || req.body.photos || ""
    };

    stations.push(newStation);
    console.log(`New station registered under host: ${newStation.stationName}`);
    res.status(201).json(newStation);
});

app.put('/api/v1/host/stations/:id', requireAuth, (req, res) => {
    const { pricePerHour, pricePerKwh, stationName, address, chargerType, powerKw, imageUrl, latitude, longitude } = req.body;
    
    const stationIndex = stations.findIndex(s => s.id === req.params.id);
    if (stationIndex === -1) {
        return res.status(404).json({
            success: false,
            message: "Station not found",
            errorCode: "STATION_NOT_FOUND"
        });
    }

    const incomingPrice = pricePerHour !== undefined ? pricePerHour : pricePerKwh;
    if (incomingPrice !== undefined) {
        const parsedPrice = parseFloat(incomingPrice);
        if (!isNaN(parsedPrice) && parsedPrice > 0) {
            stations[stationIndex].pricePerHour = parsedPrice;
            stations[stationIndex].pricePerKwh = parsedPrice;
        }
    }
    if (stationName !== undefined && stationName !== null) {
        stations[stationIndex].stationName = stationName;
    }
    if (address !== undefined && address !== null) {
        stations[stationIndex].address = address;
    }
    if (chargerType !== undefined && chargerType !== null) {
        stations[stationIndex].chargerType = chargerType;
    }
    if (powerKw !== undefined && powerKw !== null) {
        const parsedPower = parseFloat(powerKw);
        if (!isNaN(parsedPower)) {
            stations[stationIndex].powerKw = parsedPower;
        }
    }
    if (imageUrl !== undefined) {
        stations[stationIndex].imageUrl = imageUrl;
    }
    if (latitude !== undefined && latitude !== null) {
        const parsedLat = parseFloat(latitude);
        if (!isNaN(parsedLat)) {
            stations[stationIndex].latitude = parsedLat;
        }
    }
    if (longitude !== undefined && longitude !== null) {
        const parsedLng = parseFloat(longitude);
        if (!isNaN(parsedLng)) {
            stations[stationIndex].longitude = parsedLng;
        }
    }

    console.log(`Updated details and pricing for host station ${req.params.id}`);
    res.json({
        success: true,
        id: req.params.id,
        pricePerHour: stations[stationIndex].pricePerHour,
        pricePerKwh: stations[stationIndex].pricePerKwh || stations[stationIndex].pricePerHour,
        stationName: stations[stationIndex].stationName,
        address: stations[stationIndex].address,
        chargerType: stations[stationIndex].chargerType,
        powerKw: stations[stationIndex].powerKw,
        imageUrl: stations[stationIndex].imageUrl,
        latitude: stations[stationIndex].latitude,
        longitude: stations[stationIndex].longitude,
        message: "Station updated successfully."
    });
});

app.delete('/api/v1/host/stations/:id', requireAuth, (req, res) => {
    const stationIndex = stations.findIndex(s => s.id === req.params.id);
    if (stationIndex === -1) {
        return res.status(404).json({
            success: false,
            message: "Station not found",
            errorCode: "STATION_NOT_FOUND"
        });
    }

    stations.splice(stationIndex, 1);
    console.log(`Host deleted station: ${req.params.id}`);
    res.json({
        success: true,
        message: "Station deleted successfully."
    });
});

app.patch('/api/v1/stations/:id/rate', requireAuth, (req, res) => {
    const { pricePerHour, stationName, address, chargerType, powerKw, imageUrl, latitude, longitude } = req.body;
    const parsedPrice = parseFloat(pricePerHour);
    if (isNaN(parsedPrice) || parsedPrice <= 0) {
        return res.status(400).json({
            success: false,
            message: "Price per hour must be a positive number",
            errorCode: "INVALID_PRICE"
        });
    }

    const stationIndex = stations.findIndex(s => s.id === req.params.id);
    if (stationIndex === -1) {
        return res.status(404).json({
            success: false,
            message: "Station not found",
            errorCode: "STATION_NOT_FOUND"
        });
    }

    stations[stationIndex].pricePerHour = parsedPrice;
    if (stationName !== undefined && stationName !== null) {
        stations[stationIndex].stationName = stationName;
    }
    if (address !== undefined && address !== null) {
        stations[stationIndex].address = address;
    }
    if (chargerType !== undefined && chargerType !== null) {
        stations[stationIndex].chargerType = chargerType;
    }
    if (powerKw !== undefined && powerKw !== null) {
        const parsedPower = parseFloat(powerKw);
        if (!isNaN(parsedPower)) {
            stations[stationIndex].powerKw = parsedPower;
        }
    }
    if (imageUrl !== undefined) {
        stations[stationIndex].imageUrl = imageUrl;
    }
    if (latitude !== undefined && latitude !== null) {
        const parsedLat = parseFloat(latitude);
        if (!isNaN(parsedLat)) {
            stations[stationIndex].latitude = parsedLat;
        }
    }
    if (longitude !== undefined && longitude !== null) {
        const parsedLng = parseFloat(longitude);
        if (!isNaN(parsedLng)) {
            stations[stationIndex].longitude = parsedLng;
        }
    }

    console.log(`Updated details and pricing for station ${req.params.id} to $${parsedPrice}/hr`);
    res.json({
        success: true,
        id: req.params.id,
        pricePerHour: stations[stationIndex].pricePerHour,
        stationName: stations[stationIndex].stationName,
        address: stations[stationIndex].address,
        chargerType: stations[stationIndex].chargerType,
        powerKw: stations[stationIndex].powerKw,
        imageUrl: stations[stationIndex].imageUrl,
        latitude: stations[stationIndex].latitude,
        longitude: stations[stationIndex].longitude,
        message: "Station updated successfully."
    });
});

// ==========================================
// 3. BOOKINGS SERVICE
// ==========================================
app.post('/api/v1/bookings', requireAuth, (req, res) => {
    const { stationId, selectedHours, selectedKwh, pricePerHour, pricePerKwh } = req.body;
    const driverId = req.user ? req.user.id : "driver_john";
    const now = Date.now();
    
    // Check if the station already has an active (APPROVED or PENDING) booking to prevent conflicts
    const alreadyBooked = bookings.some(b => b.stationId === stationId && (b.bookingStatus === "PENDING" || b.bookingStatus === "APPROVED"));
    if (alreadyBooked) {
        return res.status(409).json({
            status: "error",
            message: "Conflict: This charging station has already been booked by another driver!"
        });
    }

    // Check if there is a HOLD booking on this station for a DIFFERENT driver that is still unexpired
    const otherDriverHold = bookings.some(b => b.stationId === stationId && b.bookingStatus === "HOLD" && b.driverId !== driverId && new Date(b.expiresAt).getTime() > now);
    if (otherDriverHold) {
        return res.status(409).json({
            status: "error",
            message: "Conflict: This charging station is currently held by another driver in their checkout flow!"
        });
    }

    const inputHours = selectedHours !== undefined ? selectedHours : selectedKwh;
    const inputPrice = pricePerHour !== undefined ? pricePerHour : pricePerKwh;

    const parsedHours = parseFloat(inputHours) || 2.0;
    const parsedPrice = parseFloat(inputPrice) || 3.0;

    // Promote the existing HOLD booking for this driver on this station if it exists and is unexpired
    const existingHold = bookings.find(b => b.stationId === stationId && b.bookingStatus === "HOLD" && b.driverId === driverId && new Date(b.expiresAt).getTime() > now);
    if (existingHold) {
        existingHold.bookingStatus = "PENDING";
        existingHold.selectedHours = parsedHours;
        existingHold.selectedKwh = parsedHours;
        existingHold.pricePerHour = parsedPrice;
        existingHold.pricePerKwh = parsedPrice;
        existingHold.totalAmount = parsedHours * parsedPrice;
        existingHold.createdAt = new Date().toISOString();
        delete existingHold.expiresAt;
        console.log(`Promoted HOLD booking ${existingHold.id} to PENDING`);
        return res.status(201).json(existingHold);
    }
    
    const currentStation = stations.find(s => s.id === stationId);
    const stationName = currentStation ? currentStation.stationName : "Unknown Station";

    const newBooking = {
        id: `booking_${Math.random().toString(36).substr(2, 6)}`,
        driverId: driverId,
        stationId: stationId,
        stationName: stationName,
        selectedHours: parsedHours,
        selectedKwh: parsedHours,
        pricePerHour: parsedPrice,
        pricePerKwh: parsedPrice,
        totalAmount: parsedHours * parsedPrice,
        bookingStatus: "PENDING",
        createdAt: new Date().toISOString()
    };

    bookings.push(newBooking);
    console.log(`New booking created: ${newBooking.id} for station: ${stationName}`);
    res.status(201).json(newBooking);
});

// Create/renew a HOLD booking when driver enters time selection
app.post('/api/v1/bookings/hold', requireAuth, (req, res) => {
    const { stationId, selectedHours, selectedKwh } = req.body;
    const driverId = req.user ? req.user.id : "driver_john";
    const now = Date.now();
    const inputHours = selectedHours !== undefined ? selectedHours : selectedKwh;
    const hours = parseFloat(inputHours) || 1.0;
    const durationMs = hours * 60 * 60 * 1000; // Configurable duration!

    // Check if there's already an active PENDING, APPROVED, or HOLD booking by ANOTHER driver
    const existingActiveBooking = bookings.find(b => {
        if (b.stationId !== stationId) return false;
        if (b.bookingStatus === "PENDING" || b.bookingStatus === "APPROVED") return true;
        if (b.bookingStatus === "HOLD") {
            const expires = new Date(b.expiresAt).getTime();
            return expires > now && b.driverId !== driverId;
        }
        return false;
    });

    if (existingActiveBooking) {
        return res.status(409).json({
            status: "error",
            message: "Conflict: This charging station is currently locked/held by another driver during checkout or is already booked!"
        });
    }

    // Check if this same driver already has a hold on this station
    const sameDriverHold = bookings.find(b => b.stationId === stationId && b.bookingStatus === "HOLD" && b.driverId === driverId);
    if (sameDriverHold) {
        sameDriverHold.selectedHours = hours;
        sameDriverHold.selectedKwh = hours;
        sameDriverHold.totalAmount = hours * (sameDriverHold.pricePerHour || 3.5);
        sameDriverHold.expiresAt = new Date(now + durationMs).toISOString();
        console.log(`Renewed HOLD booking: ${sameDriverHold.id} for station: ${stationId} for ${hours} hours`);
        return res.status(200).json(sameDriverHold);
    }

    const currentStation = stations.find(s => s.id === stationId);
    const stationName = currentStation ? currentStation.stationName : "Unknown Station";
    const rate = currentStation ? (currentStation.pricePerHour || currentStation.pricePerKwh || 3.0) : 3.0;

    const holdBooking = {
        id: `booking_hold_${Math.random().toString(36).substr(2, 6)}`,
        driverId: driverId,
        stationId: stationId,
        stationName: stationName,
        selectedHours: hours,
        selectedKwh: hours,
        pricePerHour: rate,
        pricePerKwh: rate,
        totalAmount: hours * rate,
        bookingStatus: "HOLD",
        createdAt: new Date(now).toISOString(),
        expiresAt: new Date(now + durationMs).toISOString()
    };

    bookings.push(holdBooking);
    console.log(`New HOLD booking created: ${holdBooking.id} for station: ${stationName} (expires in ${hours} hours)`);
    res.status(201).json(holdBooking);
});

app.get('/api/v1/bookings', requireAuth, (req, res) => {
    res.json(bookings);
});

app.patch('/api/v1/bookings/:id/status', requireAuth, (req, res) => {
    const { bookingStatus } = req.body;
    const validStatuses = ["APPROVED", "COMPLETED", "CANCELLED"];
    if (!validStatuses.includes(bookingStatus)) {
        return res.status(400).json({
            success: false,
            message: `Invalid booking status. Must be one of: ${validStatuses.join(", ")}`,
            errorCode: "INVALID_STATUS"
        });
    }

    const bookingIndex = bookings.findIndex(b => b.id === req.params.id);
    if (bookingIndex === -1) {
        return res.status(404).json({
            success: false,
            message: "Booking not found",
            errorCode: "BOOKING_NOT_FOUND"
        });
    }

    bookings[bookingIndex].bookingStatus = bookingStatus;
    console.log(`Updated booking status for ${req.params.id} to ${bookingStatus}`);
    
    // Automatically update associated station's availability based on booking status
    const stationId = bookings[bookingIndex].stationId;
    const stationIndex = stations.findIndex(s => s.id === stationId);
    if (stationIndex !== -1) {
        if (bookingStatus === "APPROVED") {
            stations[stationIndex].isAvailable = false;
            console.log(`[IoT TRIGGER] Starting power supply relay for Station ${stationId}. Status set to BUSY (In Use).`);
        } else if (bookingStatus === "COMPLETED" || bookingStatus === "CANCELLED") {
            stations[stationIndex].isAvailable = true;
            console.log(`[IoT TRIGGER] Stopping/locking power supply relay for Station ${stationId}. Status set to AVAILABLE.`);
        }
    }

    res.json({
        success: true,
        bookingId: req.params.id,
        bookingStatus: bookingStatus,
        updatedAt: new Date().toISOString()
    });
});

// ==========================================
// 4. WALLET SERVICE
// ==========================================
app.post('/api/v1/wallet/topup', requireAuth, (req, res) => {
    const { userId, amount } = req.body;
    const parsedAmount = parseFloat(amount);
    if (isNaN(parsedAmount) || parsedAmount <= 0) {
        return res.status(400).json({
            success: false,
            message: "Invalid top-up amount. Must be a positive number.",
            errorCode: "INVALID_AMOUNT"
        });
    }
    const targetUserId = userId || (req.user ? req.user.id : null);
    if (!targetUserId) {
        return res.status(400).json({
            success: false,
            message: "Missing target userId",
            errorCode: "MISSING_USER_ID"
        });
    }
    
    let currentBalance = walletBalances[targetUserId];
    if (currentBalance === undefined) {
        currentBalance = 85.50;
    }
    walletBalances[targetUserId] = currentBalance + parsedAmount;
    console.log(`Wallet topped up for ${targetUserId} by $${parsedAmount}. New balance: $${walletBalances[targetUserId]}`);
    res.json({
        success: true,
        status: "SUCCESS",
        userId: targetUserId,
        walletBalance: walletBalances[targetUserId],
        message: "Wallet topped up successfully."
    });
});


// ==========================================
// 5. SMART EV COMPATIBILITY SERVICE
// ==========================================
const evModels = [
  {
    "id": "tata_nexon_ev",
    "brand": "Tata",
    "model": "Nexon EV",
    "variant": "MR/LR",
    "connectors": ["Type2", "CCS2"],
    "maxACPowerKw": 7.2,
    "maxDCPowerKw": 50
  },
  {
    "id": "tata_punch_ev",
    "brand": "Tata",
    "model": "Punch EV",
    "variant": "Standard/LR",
    "connectors": ["Type2", "CCS2"],
    "maxACPowerKw": 7.2,
    "maxDCPowerKw": 50
  },
  {
    "id": "mg_zs_ev",
    "brand": "MG",
    "model": "ZS EV",
    "variant": "India",
    "connectors": ["Type2", "CCS2"],
    "maxACPowerKw": 7.4,
    "maxDCPowerKw": 50
  },
  {
    "id": "mg_windsor_ev",
    "brand": "MG",
    "model": "Windsor EV",
    "variant": "India",
    "connectors": ["Type2", "CCS2"],
    "maxACPowerKw": 7.4,
    "maxDCPowerKw": 50
  },
  {
    "id": "mahindra_xuv400",
    "brand": "Mahindra",
    "model": "XUV400 EV",
    "variant": "EC/EL",
    "connectors": ["Type2", "CCS2"],
    "maxACPowerKw": 7.2,
    "maxDCPowerKw": 50
  },
  {
    "id": "hyundai_kona_ev",
    "brand": "Hyundai",
    "model": "Kona Electric",
    "variant": "India",
    "connectors": ["Type2", "CCS2"],
    "maxACPowerKw": 7.2,
    "maxDCPowerKw": 50
  },
  {
    "id": "tesla_model_y_nacs",
    "brand": "Tesla",
    "model": "Model Y (NACS)",
    "variant": "Long Range",
    "connectors": ["NACS"],
    "maxACPowerKw": 11.5,
    "maxDCPowerKw": 250
  }
];

let evProfiles = []; // Array of EVProfile objects

app.get('/ev-models', (req, res) => {
    res.json(evModels);
});

app.get('/driver/ev-profiles', requireAuth, (req, res) => {
    const userId = req.user.id;
    const profiles = evProfiles.filter(p => p.userId === userId);
    res.json(profiles);
});

app.post('/driver/ev-profiles', requireAuth, (req, res) => {
    const userId = req.user.id;
    const { brand, model, variant, connectors, maxACPowerKw, maxDCPowerKw } = req.body;
    
    const newProfile = {
        id: `profile_${Date.now()}`,
        userId: userId,
        brand: brand || "Generic",
        model: model || "EV",
        variant: variant || "Standard",
        connectors: connectors || ["Type2", "CCS2"],
        maxACPowerKw: parseFloat(maxACPowerKw) || 7.2,
        maxDCPowerKw: parseFloat(maxDCPowerKw) || 50
    };
    
    evProfiles.push(newProfile);
    console.log(`New EV Profile added for user ${userId}: ${newProfile.brand} ${newProfile.model}`);
    res.status(201).json(newProfile);
});

app.put('/driver/ev-profiles/:id', requireAuth, (req, res) => {
    const userId = req.user.id;
    const profileId = req.params.id;
    const { brand, model, variant, connectors, maxACPowerKw, maxDCPowerKw } = req.body;
    
    const profileIndex = evProfiles.findIndex(p => p.id === profileId && p.userId === userId);
    if (profileIndex === -1) {
        return res.status(404).json({
            success: false,
            message: "Profile not found or not owned by user"
        });
    }
    
    evProfiles[profileIndex] = {
        ...evProfiles[profileIndex],
        brand: brand !== undefined ? brand : evProfiles[profileIndex].brand,
        model: model !== undefined ? model : evProfiles[profileIndex].model,
        variant: variant !== undefined ? variant : evProfiles[profileIndex].variant,
        connectors: connectors !== undefined ? connectors : evProfiles[profileIndex].connectors,
        maxACPowerKw: maxACPowerKw !== undefined ? parseFloat(maxACPowerKw) : evProfiles[profileIndex].maxACPowerKw,
        maxDCPowerKw: maxDCPowerKw !== undefined ? parseFloat(maxDCPowerKw) : evProfiles[profileIndex].maxDCPowerKw
    };
    
    console.log(`EV Profile updated: ${profileId}`);
    res.json(evProfiles[profileIndex]);
});

app.delete('/driver/ev-profiles/:id', requireAuth, (req, res) => {
    const userId = req.user.id;
    const profileId = req.params.id;
    
    const profileIndex = evProfiles.findIndex(p => p.id === profileId && p.userId === userId);
    if (profileIndex === -1) {
        return res.status(404).json({
            success: false,
            message: "Profile not found or not owned by user"
        });
    }
    
    evProfiles.splice(profileIndex, 1);
    console.log(`EV Profile deleted: ${profileId}`);
    res.json({ success: true, message: "Profile deleted successfully" });
});

// Start Server
app.listen(PORT, '0.0.0.0', () => {
    const { networkInterfaces } = require('os');
    const nets = networkInterfaces();
    const wifiIp = Object.values(nets).flat().find(n => n.family === 'IPv4' && !n.internal)?.address || 'your-machine-ip';

    console.log(`\n⚡️ [ChargeMate BackEnd] Mock server successfully running!`);
    console.log(`👉 Local:   http://localhost:${PORT}`);
    console.log(`👉 Network: http://${wifiIp}:${PORT}`);
    console.log(`👉 Press CTRL+C to stop the server\n`);
});
