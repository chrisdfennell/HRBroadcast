package com.hrbroadcast.wear

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Stop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import com.hrbroadcast.wear.broadcast.HeartRateBroadcastService
import com.hrbroadcast.wear.state.BroadcastState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WearApp() }
    }
}

@Composable
private fun WearApp() {
    MaterialTheme {
        Scaffold(timeText = { TimeText() }) {
            HeartRateScreen()
        }
    }
}

@Composable
private fun HeartRateScreen() {
    val context = LocalContext.current
    val running by BroadcastState.running.collectAsState()
    val sample by BroadcastState.latestSample.collectAsState()
    val clients by BroadcastState.connectedClients.collectAsState()
    val error by BroadcastState.lastError.collectAsState()
    val acquiring by BroadcastState.acquiring.collectAsState()

    var permissionsGranted by remember { mutableStateOf(hasAllPermissions(context)) }

    val requestPermissions = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        permissionsGranted = grants.values.all { it }
        if (permissionsGranted) HeartRateBroadcastService.start(context)
    }

    LaunchedEffect(Unit) { permissionsGranted = hasAllPermissions(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val bpm = sample?.bpm ?: 0
        Text(
            text = if (bpm > 0) "$bpm" else "--",
            fontSize = 56.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colors.primary,
        )
        Text(
            text = "BPM",
            fontSize = 12.sp,
            color = Color.LightGray,
        )

        if (running) {
            val statusText = when {
                error != null -> error!!
                acquiring && sample == null -> "Acquiring sensor…"
                clients > 0 -> "Bike connected ($clients)"
                else -> "Advertising…"
            }
            val statusColor = if (error != null) Color.Red else Color.LightGray
            Text(
                text = statusText,
                fontSize = 12.sp,
                color = statusColor,
                modifier = Modifier.padding(top = 4.dp),
            )
        } else {
            error?.let { Text(text = it, fontSize = 11.sp, color = Color.Red) }
        }

        Box(modifier = Modifier.padding(top = 12.dp)) {
            if (running) {
                Button(
                    onClick = { HeartRateBroadcastService.stop(context) },
                    modifier = Modifier.size(56.dp).clip(CircleShape),
                    colors = ButtonDefaults.primaryButtonColors(backgroundColor = Color(0xFFB00020)),
                ) {
                    Icon(Icons.Default.Stop, contentDescription = "Stop")
                }
            } else {
                Button(
                    onClick = {
                        if (permissionsGranted) {
                            HeartRateBroadcastService.start(context)
                        } else {
                            requestPermissions.launch(requiredPermissions())
                        }
                    },
                    modifier = Modifier.size(56.dp).clip(CircleShape),
                ) {
                    Icon(Icons.Default.Favorite, contentDescription = "Start")
                }
            }
        }
    }
}

private fun requiredPermissions(): Array<String> = buildList {
    add(Manifest.permission.BODY_SENSORS)
    add(Manifest.permission.BLUETOOTH_ADVERTISE)
    add(Manifest.permission.BLUETOOTH_CONNECT)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(Manifest.permission.POST_NOTIFICATIONS)
    }
}.toTypedArray()

private fun hasAllPermissions(context: android.content.Context): Boolean =
    requiredPermissions().all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }
