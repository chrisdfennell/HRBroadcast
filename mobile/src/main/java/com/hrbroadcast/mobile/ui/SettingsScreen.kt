package com.hrbroadcast.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hrbroadcast.shared.HeartRateZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: HeartRateViewModel,
    onBack: () -> Unit,
) {
    val config by viewModel.config.collectAsState()

    var maxHrText by remember { mutableStateOf(config.maxHr.toString()) }
    var zone by remember { mutableStateOf(config.targetZone) }
    var alerts by remember { mutableStateOf(config.alertsEnabled) }
    var zoneExpanded by remember { mutableStateOf(value = false) }

    LaunchedEffect(config) {
        maxHrText = config.maxHr.toString()
        zone = config.targetZone
        alerts = config.alertsEnabled
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = maxHrText,
                onValueChange = { maxHrText = it.filter(Char::isDigit).take(3) },
                label = { Text("Max heart rate (BPM)") },
                supportingText = { Text("Default estimate: 220 − your age") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            ExposedDropdownMenuBox(
                expanded = zoneExpanded,
                onExpandedChange = { zoneExpanded = !zoneExpanded },
            ) {
                OutlinedTextField(
                    value = zone.displayName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Target zone") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = zoneExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(type = MenuAnchorType.PrimaryNotEditable, enabled = true),
                )
                ExposedDropdownMenu(
                    expanded = zoneExpanded,
                    onDismissRequest = { zoneExpanded = false },
                ) {
                    HeartRateZone.entries.forEach { z ->
                        DropdownMenuItem(
                            text = { Text(z.displayName) },
                            onClick = {
                                zone = z
                                zoneExpanded = false
                            },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Out-of-zone alerts")
                    Text(
                        text = "Notify when HR leaves target zone",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(checked = alerts, onCheckedChange = { alerts = it })
            }

            Spacer(Modifier.weight(1f))

            Button(
                onClick = {
                    val parsed = maxHrText.toIntOrNull()?.coerceIn(60, 230) ?: 185
                    viewModel.saveZoneConfig(parsed, zone, alerts)
                    onBack()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text("Save")
            }
        }
    }
}
