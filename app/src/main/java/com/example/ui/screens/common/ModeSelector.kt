package com.example.ui.screens.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DriveEta
import androidx.compose.material.icons.filled.EvStation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.AppMode

@Composable
fun ModeSelector(
    currentMode: AppMode,
    onModeSelected: (AppMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .shadow(4.dp, RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f))
            .padding(4.dp)
            .height(52.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val driverBackground by animateColorAsState(
            targetValue = if (currentMode == AppMode.DRIVER) MaterialTheme.colorScheme.primary else Color.Transparent,
            animationSpec = spring(), label = "driverBg"
        )
        val driverTextAndIconColor by animateColorAsState(
            targetValue = if (currentMode == AppMode.DRIVER) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = spring(), label = "driverColor"
        )

        val hostBackground by animateColorAsState(
            targetValue = if (currentMode == AppMode.HOST) MaterialTheme.colorScheme.tertiary else Color.Transparent,
            animationSpec = spring(), label = "hostBg"
        )
        val hostTextAndIconColor by animateColorAsState(
            targetValue = if (currentMode == AppMode.HOST) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = spring(), label = "hostColor"
        )

        // Driver Mode Tab
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(20.dp))
                .background(driverBackground)
                .clickable { onModeSelected(AppMode.DRIVER) }
                .testTag("mode_selector_driver_tab"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DriveEta,
                    contentDescription = "Driver Mode",
                    tint = driverTextAndIconColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "EV Driver",
                    color = driverTextAndIconColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Host Mode Tab
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(20.dp))
                .background(hostBackground)
                .clickable { onModeSelected(AppMode.HOST) }
                .testTag("mode_selector_host_tab"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EvStation,
                    contentDescription = "Host Mode",
                    tint = hostTextAndIconColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Charger Host",
                    color = hostTextAndIconColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
