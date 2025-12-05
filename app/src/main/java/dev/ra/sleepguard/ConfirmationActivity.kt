package dev.ra.sleepguard

import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.*
import dev.ra.sleepguard.ui.theme.SleepGuardTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ConfirmationActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val vibrator = getSystemService(Vibrator::class.java)
        val pattern = longArrayOf(0, 500, 200, 500)
        vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))

        Log.d(TAG, "ConfirmationActivity started")

        setContent {
            SleepGuardTheme {
                ConfirmationScreen(
                    onConfirmed = {
                        Log.d(TAG, "User confirmed they are awake")
                        finish()
                    },
                    onTimeout = {
                        Log.d(TAG, "Confirmation timeout reached, sending broadcast")
                        // Notify phone via broadcast to service
                        sendBroadcast(android.content.Intent(ACTION_SLEEP_TIMEOUT))
                        finish()
                    }
                )
            }
        }
    }

    companion object {
        private const val TAG = "SleepGuard"
        const val ACTION_SLEEP_TIMEOUT = "dev.ra.sleepguard.SLEEP_TIMEOUT"
    }
}

@Composable
fun ConfirmationScreen(
    onConfirmed: () -> Unit,
    onTimeout: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(10) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        scope.launch {
            repeat(10) {
                delay(1000)
                secondsLeft--
            }
            onTimeout()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Still awake?",
                style = MaterialTheme.typography.title2,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Chip(
                onClick = onConfirmed,
                label = { Text("Yes") },
                colors = ChipDefaults.chipColors(
                    backgroundColor = MaterialTheme.colors.primary
                )
            )

            Text(
                text = "Auto-sleep in ${secondsLeft}s",
                color = Color.Gray,
                fontSize = 12.sp
            )
        }
    }
}
