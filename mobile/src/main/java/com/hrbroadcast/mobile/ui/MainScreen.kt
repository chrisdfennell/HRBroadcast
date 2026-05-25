package com.hrbroadcast.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hrbroadcast.shared.HeartRateZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: HeartRateViewModel,
    onOpenSettings: () -> Unit,
) {
    val sample by viewModel.sample.collectAsState()
    val status by viewModel.status.collectAsState()
    val config by viewModel.config.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("HR Broadcast") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val bpm = sample?.bpm ?: 0
            val zone = if (bpm > 0) HeartRateZone.forHr(bpm, config.maxHr) else null
            val zoneColor = zone?.color() ?: Color.DarkGray

            HrCircle(bpm = bpm, zoneColor = zoneColor)
            Spacer(Modifier.height(16.dp))
            Text(
                text = zone?.displayName ?: "No signal",
                color = zoneColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
            )

            Spacer(Modifier.height(24.dp))
            StatusCard(status = status, targetLow = config.lowerBpm(), targetHigh = config.upperBpm())

            Spacer(Modifier.weight(1f))

            if (status.broadcasting) {
                Button(
                    onClick = { viewModel.stop() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB00020)),
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Stop broadcasting")
                }
            } else {
                Button(
                    onClick = { viewModel.start() },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Start broadcasting on watch")
                }
            }
        }
    }
}

@Composable
private fun HrCircle(bpm: Int, zoneColor: Color) {
    Box(
        modifier = Modifier
            .size(220.dp)
            .clip(CircleShape)
            .background(zoneColor.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = zoneColor,
                modifier = Modifier.size(32.dp),
            )
            Text(
                text = if (bpm > 0) bpm.toString() else "--",
                fontSize = 76.sp,
                fontWeight = FontWeight.Bold,
                color = zoneColor,
            )
            Text(text = "BPM", color = Color.LightGray, fontSize = 14.sp)
        }
    }
}

@Composable
private fun StatusCard(
    status: com.hrbroadcast.shared.BroadcastStatus,
    targetLow: Int,
    targetHigh: Int,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val (icon, label) = when {
                    !status.broadcasting -> Icons.Default.BluetoothDisabled to "Watch idle"
                    status.subscribedClients > 0 -> Icons.Default.Bluetooth to "Bike connected (${status.subscribedClients})"
                    else -> Icons.Default.Bluetooth to "Advertising — waiting for bike"
                }
                Icon(icon, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text(label, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Target zone: $targetLow – $targetHigh BPM",
                color = Color.LightGray,
                fontSize = 13.sp,
            )
        }
    }
}

private fun HeartRateZone.color(): Color = when (this) {
    HeartRateZone.REST -> Color(0xFF9E9E9E)
    HeartRateZone.WARMUP -> Color(0xFF4FC3F7)
    HeartRateZone.FAT_BURN -> Color(0xFF66BB6A)
    HeartRateZone.AEROBIC -> Color(0xFFFFEB3B)
    HeartRateZone.THRESHOLD -> Color(0xFFFF9800)
    HeartRateZone.MAX -> Color(0xFFE53935)
}
