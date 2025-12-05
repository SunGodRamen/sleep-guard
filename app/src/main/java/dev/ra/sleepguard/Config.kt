package dev.ra.sleepguard

object Config {
    // TODO: Update with your phone's IP after setting up Termux service
    const val PHONE_IP = "192.168.1.100"
    const val PHONE_PORT = 3000

    // Sleep detection thresholds
    const val MOVEMENT_THRESHOLD = 1.5f // m/s²
    const val INACTIVE_DURATION_MS = 180_000L // 3 minutes
    const val HR_DROP_THRESHOLD = 10f // bpm
    const val CONFIRMATION_TIMEOUT_MS = 10_000L // 10 seconds
}