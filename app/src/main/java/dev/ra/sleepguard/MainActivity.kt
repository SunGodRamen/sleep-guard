package dev.ra.sleepguard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.wear.compose.material.*
import dev.ra.sleepguard.ui.theme.SleepGuardTheme

class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.all { it.value }) {
            startSleepDetectionService()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            SleepGuardTheme {
                MainScreen(
                    onStartMonitoring = { checkPermissionsAndStart() },
                    onStopMonitoring = { stopSleepDetectionService() }
                )
            }
        }
    }

    private fun checkPermissionsAndStart() {
        val requiredPermissions = arrayOf(
            Manifest.permission.BODY_SENSORS,
            Manifest.permission.ACTIVITY_RECOGNITION,
            Manifest.permission.POST_NOTIFICATIONS
        )

        val missingPermissions = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isEmpty()) {
            startSleepDetectionService()
        } else {
            permissionLauncher.launch(missingPermissions.toTypedArray())
        }
    }

    private fun startSleepDetectionService() {
        val intent = Intent(this, SleepDetectionService::class.java)
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopSleepDetectionService() {
        val intent = Intent(this, SleepDetectionService::class.java)
        stopService(intent)
    }
}

@Composable
fun MainScreen(
    onStartMonitoring: () -> Unit,
    onStopMonitoring: () -> Unit
) {
    var isMonitoring by remember { mutableStateOf(false) }

    Scaffold(
        timeText = { TimeText() }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Sleep Guard",
                style = MaterialTheme.typography.title3,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Chip(
                onClick = {
                    if (isMonitoring) {
                        onStopMonitoring()
                    } else {
                        onStartMonitoring()
                    }
                    isMonitoring = !isMonitoring
                },
                label = {
                    Text(if (isMonitoring) "Stop" else "Start")
                },
                colors = ChipDefaults.chipColors(
                    backgroundColor = if (isMonitoring)
                        MaterialTheme.colors.error
                    else
                        MaterialTheme.colors.primary
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (isMonitoring) "Monitoring..." else "Tap to start",
                style = MaterialTheme.typography.caption1,
                color = MaterialTheme.colors.onSurfaceVariant
            )
        }
    }
}