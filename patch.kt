    if (showFavorites) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showFavorites = false },
            containerColor = androidx.compose.ui.graphics.Color.White,
            title = { androidx.compose.material3.Text("Favorite Stations", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
            text = { androidx.compose.material3.Text("Your favorite charging stations will be displayed here.") },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { showFavorites = false }) { androidx.compose.material3.Text("Close") } }
        )
    }
    if (showAboutUs) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showAboutUs = false },
            containerColor = androidx.compose.ui.graphics.Color.White,
            title = { androidx.compose.material3.Text("About Us", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
            text = { androidx.compose.material3.Text("ChargeMate is a decentralized EV charging network enabling hosts to share their chargers with drivers.") },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { showAboutUs = false }) { androidx.compose.material3.Text("Close") } }
        )
    }
    if (showPrivacy) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showPrivacy = false },
            containerColor = androidx.compose.ui.graphics.Color.White,
            title = { androidx.compose.material3.Text("Privacy Policy", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
            text = { androidx.compose.material3.Text("Your privacy is important to us. We securely store your EV profiles and charging history.") },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { showPrivacy = false }) { androidx.compose.material3.Text("Close") } }
        )
    }
    if (showTerms) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showTerms = false },
            containerColor = androidx.compose.ui.graphics.Color.White,
            title = { androidx.compose.material3.Text("Terms of Use", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
            text = { androidx.compose.material3.Text("By using ChargeMate, you agree to our terms of service regarding fair use of host stations.") },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { showTerms = false }) { androidx.compose.material3.Text("Close") } }
        )
    }
    if (showRefund) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showRefund = false },
            containerColor = androidx.compose.ui.graphics.Color.White,
            title = { androidx.compose.material3.Text("Refund Policy", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
            text = { androidx.compose.material3.Text("Refunds are processed automatically for canceled bookings within 24 hours.") },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { showRefund = false }) { androidx.compose.material3.Text("Close") } }
        )
    }
    if (showCancellation) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showCancellation = false },
            containerColor = androidx.compose.ui.graphics.Color.White,
            title = { androidx.compose.material3.Text("Cancellation Policy", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
            text = { androidx.compose.material3.Text("You can cancel any booking up to 15 minutes before the scheduled time with no penalty.") },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { showCancellation = false }) { androidx.compose.material3.Text("Close") } }
        )
    }
