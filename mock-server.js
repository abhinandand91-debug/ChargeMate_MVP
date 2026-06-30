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
const JWT_SECRET = "chargemate-super-secret-key-12345";

// Middleware
app.use(cors());
app.use(express.json());

// Log incoming API calls (similar to Unity's Debug.Log)
app.use((req, res, next) => {
    console.log(`[${new Date().toISOString()}] ${req.method} ${req.url}`);
    next();
});

// Mock Database (In-Memory State)
let stations = [
    {
        id: "station_1",
        hostId: "host_alice84",
        stationName: "Sunnyvale Green Driveway Charge",
        address: "148 S Sunnyvale Ave, Sunnyvale, CA 94086",
        pricePerHour: 3.50,
        isAvailable: true,
        chargerType: "Level 2 (J1772)"
    },
    {
        id: "station_2",
        hostId: "host_bob32",
        stationName: "Metro Mall Commercial Hub",
        address: "550 El Camino Real, Redwoods, CA 94087",
        pricePerHour: 5.00,
        isAvailable: true,
        chargerType: "DC Fast (CCS)"
    },
    {
        id: "station_3",
        hostId: "host_alice84",
        stationName: "Residential Driveway Charger",
        address: "812 Mary Ave, Sunnyvale, CA 94086",
        pricePerHour: 2.25,
        isAvailable: false,
        chargerType: "Level 1"
    }
];

let bookings = [];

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
        response.driverProfile = {
            id: mockUserId,
            vehiclePlate: "EV-999-CA",
            walletBalance: 85.50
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
app.get('/api/v1/stations', (req, res) => {
    res.json(stations);
});

app.get('/api/v1/stations/:id', (req, res) => {
    const station = stations.find(s => s.id === req.params.id);
    if (!station) {
        return res.status(404).json({ status: "error", message: "Station not found" });
    }
    res.json(station);
});

app.post('/api/v1/stations', (req, res) => {
    const { stationName, address, pricePerHour, isAvailable } = req.body;
    
    const newStation = {
        id: `station_${Date.now()}`,
        hostId: "host_alice84", // default fallback simulated host
        stationName: stationName || "Unnamed Charger",
        address: address || "No Address Supplied",
        pricePerHour: parseFloat(pricePerHour) || 3.00,
        isAvailable: isAvailable !== undefined ? isAvailable : true,
        chargerType: "Level 2 (J1772)"
    };

    stations.push(newStation);
    console.log(`New station added: ${newStation.stationName}`);
    res.status(201).json(newStation);
});

app.patch('/api/v1/stations/:id/rate', (req, res) => {
    const { pricePerHour } = req.body;
    const stationIndex = stations.findIndex(s => s.id === req.params.id);

    if (stationIndex === -1) {
        return res.status(404).json({ status: "error", message: "Station not found" });
    }

    stations[stationIndex].pricePerHour = parseFloat(pricePerHour);
    console.log(`Updated pricing for station ${req.params.id} to $${pricePerHour}/hr`);
    res.json({
        id: req.params.id,
        pricePerHour: stations[stationIndex].pricePerHour,
        message: "Pricing updated successfully."
    });
});

// ==========================================
// 3. BOOKINGS SERVICE
// ==========================================
app.post('/api/v1/bookings', (req, res) => {
    const { stationId, selectedHours, pricePerHour } = req.body;
    
    const currentStation = stations.find(s => s.id === stationId);
    const stationName = currentStation ? currentStation.stationName : "Unknown Station";

    const newBooking = {
        id: `booking_${Math.random().toString(36).substr(2, 6)}`,
        driverId: "driver_john",
        stationId: stationId,
        stationName: stationName,
        selectedHours: parseFloat(selectedHours) || 2.0,
        pricePerHour: parseFloat(pricePerHour) || 3.0,
        totalAmount: (parseFloat(selectedHours) || 2.0) * (parseFloat(pricePerHour) || 3.0),
        bookingStatus: "PENDING",
        createdAt: new Date().toISOString()
    };

    bookings.push(newBooking);
    console.log(`New booking created: ${newBooking.id} for station: ${stationName}`);
    res.status(201).json(newBooking);
});

app.get('/api/v1/bookings', (req, res) => {
    res.json(bookings);
});

app.patch('/api/v1/bookings/:id/status', (req, res) => {
    const { bookingStatus } = req.body;
    const bookingIndex = bookings.findIndex(b => b.id === req.params.id);

    if (bookingIndex === -1) {
        return res.status(404).json({ status: "error", message: "Booking not found" });
    }

    bookings[bookingIndex].bookingStatus = bookingStatus;
    console.log(`Updated booking status for ${req.params.id} to ${bookingStatus}`);
    res.json({
        bookingId: req.params.id,
        bookingStatus: bookingStatus,
        updatedAt: new Date().toISOString()
    });
});

// Start Server
app.listen(PORT, '0.0.0.0', () => {
    console.log(`\n⚡️ [ChargeMate BackEnd] Mock server successfully running!`);
    console.log(`👉 Local:   http://localhost:${PORT}`);
    console.log(`👉 Network: http://192.168.29.191:${PORT} (or your Mac's current Wi-Fi IP)`);
    console.log(`👉 Press CTRL+C to stop the server\n`);
});
