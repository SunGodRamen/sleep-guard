package dev.ra.sleepguard

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import kotlin.math.pow
import kotlin.math.sqrt

class SleepDetectionService : Service() {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private lateinit var sensorManager: SensorManager
    private val httpClient = OkHttpClient()

    private var lastMovementTime = System.currentTimeMillis()
    private var currentHR = 70f
    private var baselineHR = 70f

    // 🔔 BroadcastReceiver for confirmation timeout
    private val timeoutReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            Log.d(TAG, "timeoutReceiver.onReceive called with intent=$intent")
            if (intent?.action == ConfirmationActivity.ACTION_SLEEP_TIMEOUT) {
                Log.d(TAG, "Timeout received, notifying phone")
                notifyPhone()
            } else {
                Log.d(TAG, "Received unexpected action: ${intent?.action}")
            }
        }
    }

    private val accelListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val magnitude = sqrt(
                event.values[0].toDouble().pow(2) +
                        event.values[1].toDouble().pow(2) +
                        event.values[2].toDouble().pow(2)
            )

            if (magnitude > Config.MOVEMENT_THRESHOLD) {
                lastMovementTime = System.currentTimeMillis()
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "SleepDetectionService.onCreate")

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager

        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sensor ->
            sensorManager.registerListener(
                accelListener,
                sensor,
                SensorManager.SENSOR_DELAY_NORMAL
            )
            Log.d(TAG, "Accelerometer listener registered")
        }

        // 🔔 Register receiver for sleep timeout broadcast
        val filter = IntentFilter(ConfirmationActivity.ACTION_SLEEP_TIMEOUT)
        Log.d(TAG, "Registering timeoutReceiver for action=${ConfirmationActivity.ACTION_SLEEP_TIMEOUT}")
        registerReceiver(
            timeoutReceiver,
            filter,
            Context.RECEIVER_NOT_EXPORTED
        )

        startMonitoring()
    }

    private fun startMonitoring() {
        Log.d(TAG, "startMonitoring() called")
        scope.launch {
            while (isActive) {
                checkSleepCondition()
                delay(5000)
            }
        }
    }

    private fun checkSleepCondition() {
        val inactiveDuration = System.currentTimeMillis() - lastMovementTime
        val hrDrop = baselineHR - currentHR
        Log.v(TAG, "checkSleepCondition: inactive=${inactiveDuration}ms, hrDrop=$hrDrop")
        if (inactiveDuration > Config.INACTIVE_DURATION_MS && hrDrop > Config.HR_DROP_THRESHOLD) {
            Log.d(TAG, "Sleep condition met, launching ConfirmationActivity")
            triggerConfirmation()
        }
    }

    private fun triggerConfirmation() {
        val intent = Intent(this, ConfirmationActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(intent)
    }

    fun notifyPhone() {
        scope.launch(Dispatchers.IO) {
            val timestamp = System.currentTimeMillis()
            try {
                val json = """{"event":"sleep_timeout","timestamp":$timestamp}"""
                Log.d(TAG, "notifyPhone() called, sending payload: $json")

                val request = Request.Builder()
                    .url("http://${Config.PHONE_IP}:${Config.PHONE_PORT}/sleep-event")
                    .post(json.toRequestBody("application/json".toMediaType()))
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        Log.d(TAG, "Phone notified successfully at $timestamp")
                    } else {
                        Log.w(TAG, "Phone notify failed: HTTP ${response.code}")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to notify phone: ${e.message}", e)
            }
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Sleep Detection",
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification() = NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentTitle("Sleep Guard Active")
        .setContentText("Monitoring for sleep...")
        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
        .build()

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "SleepDetectionService.onDestroy")
        sensorManager.unregisterListener(accelListener)
        unregisterReceiver(timeoutReceiver)
        scope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "sleep_detection"
        private const val NOTIFICATION_ID = 1
        private const val TAG = "SleepGuard"
    }
}
