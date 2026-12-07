package com.ambient.weatherlauncher.viewmodel

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

data class DeviceTelemetrySnapshot(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val chargeSource: String = "Battery",
    val batteryTempCelsius: Float = 0f,
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val storageFreeGb: Double = 0.0,
    val storageTotalGb: Double = 0.0,
    val networkLabel: String = "Offline",
    val downBandwidthMbps: Int = 0,
    val upBandwidthMbps: Int = 0,
    val signalPercent: Int? = null,
    val signalDbm: Int? = null,
    val signalBars: Int = 0,
    val mediaVolumePercent: Int = 0,
    val audioOutputRoute: String = "Speaker",
    val activeAudioDeviceName: String? = null,
    val ringerMode: Int = AudioManager.RINGER_MODE_NORMAL,
    val isDndActive: Boolean = false,
    val isVpnActive: Boolean = false,
    val isPowerSaveMode: Boolean = false,
    val isAirplaneMode: Boolean = false,
    val nextAlarmEpochMs: Long? = null
)

internal data class NetworkSignalReading(
    val percent: Int?,
    val dbm: Int?,
    val bars: Int
)

internal fun mapNetworkSignalReading(
    signalStrengthDbm: Int,
    isWifi: Boolean,
    isCellular: Boolean,
    isConnected: Boolean,
    downMbps: Int
): NetworkSignalReading {
    if (!isConnected) {
        return NetworkSignalReading(percent = 0, dbm = null, bars = 0)
    }
    if (signalStrengthDbm != Int.MIN_VALUE && signalStrengthDbm in -140..-1) {
        val percent = if (isWifi) {
            // Wi-Fi RSSI generally spans -95 dBm (edge) to -45 dBm (strong)
            (((signalStrengthDbm + 95f) / 50f) * 100f).roundToInt().coerceIn(5, 100)
        } else if (isCellular) {
            // Cellular RSRP/RSSI typically spans -120 dBm to -65 dBm
            (((signalStrengthDbm + 120f) / 55f) * 100f).roundToInt().coerceIn(5, 100)
        } else {
            (((signalStrengthDbm + 110f) / 55f) * 100f).roundToInt().coerceIn(5, 100)
        }
        val bars = when {
            percent >= 78 -> 4
            percent >= 52 -> 3
            percent >= 28 -> 2
            percent > 0 -> 1
            else -> 0
        }
        return NetworkSignalReading(percent = percent, dbm = signalStrengthDbm, bars = bars)
    }

    // Fallback when OEM/network hides exact dBm from NetworkCapabilities
    val bars = when {
        downMbps >= 40 -> 4
        downMbps >= 10 -> 3
        downMbps >= 2 -> 2
        else -> 3
    }
    return NetworkSignalReading(percent = null, dbm = null, bars = bars)
}

object DeviceTelemetryReader {

    @Volatile
    private var cachedSnapshot: DeviceTelemetrySnapshot? = null
    @Volatile
    private var lastReadElapsedMs: Long = 0L

    /**
     * Returns a cached snapshot if read within [minFreshnessMs], avoiding duplicate system-service
     * IPC calls when multiple widgets (Status Bar, Mini Widgets, Drawer Telemetry) poll simultaneously.
     */
    fun readCachedOrFresh(
        context: Context,
        minFreshnessMs: Long = 7_500L
    ): DeviceTelemetrySnapshot {
        val now = SystemClock.elapsedRealtime()
        val existing = cachedSnapshot
        if (existing != null && (now - lastReadElapsedMs) in 0L until minFreshnessMs) {
            return existing
        }
        val fresh = read(context)
        cachedSnapshot = fresh
        lastReadElapsedMs = now
        return fresh
    }

    fun read(context: Context): DeviceTelemetrySnapshot {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt() else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val chargeSource = when {
            status == BatteryManager.BATTERY_STATUS_FULL -> "Full"
            (plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> "AC"
            (plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> "USB"
            (plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> "Wireless"
            else -> "Battery"
        }
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = tempTenths / 10f

        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val availRamMb = memInfo.availMem / (1024L * 1024L)
        val usedRamMb = (totalRamMb - availRamMb).coerceAtLeast(0L)

        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalStorageBytes = statFs.blockSizeLong * statFs.blockCountLong
        val freeStorageBytes = statFs.blockSizeLong * statFs.availableBlocksLong
        val gbDivisor = 1024.0 * 1024.0 * 1024.0

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isCellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val isConnected = caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val netLabel = when {
            caps == null -> "Offline"
            isWifi -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            isCellular -> "Cellular"
            else -> "Online"
        }
        val downMbps = ((caps?.linkDownstreamBandwidthKbps ?: 0) / 1000).coerceAtLeast(0)
        val upMbps = ((caps?.linkUpstreamBandwidthKbps ?: 0) / 1000).coerceAtLeast(0)
        val rawSignal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && caps != null) {
            caps.signalStrength
        } else {
            Int.MIN_VALUE
        }
        val signalReading = mapNetworkSignalReading(
            signalStrengthDbm = rawSignal,
            isWifi = isWifi,
            isCellular = isCellular,
            isConnected = isConnected,
            downMbps = downMbps
        )

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val curVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        val maxVol = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 1
        val volPct = ((curVol * 100f) / maxVol).roundToInt()

        val outputDevices = runCatching {
            audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.toList().orEmpty()
        }.getOrDefault(emptyList())

        val bluetoothDevice = outputDevices.firstOrNull { dev ->
            dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                        dev.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
        }
        val wiredDevice = outputDevices.firstOrNull { dev ->
            dev.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                dev.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                dev.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                dev.type == AudioDeviceInfo.TYPE_USB_DEVICE
        }
        val audioRoute = when {
            bluetoothDevice != null -> "Bluetooth"
            wiredDevice != null -> "Wired"
            else -> "Speaker"
        }
        val activeAudioName = (bluetoothDevice ?: wiredDevice)
            ?.productName
            ?.toString()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        val ringerMode = runCatching {
            audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val isDndActive = runCatching {
            nm != null && nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        }.getOrDefault(false)

        val isVpnActive = runCatching {
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        }.getOrDefault(false)

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isPowerSaveMode = runCatching { pm?.isPowerSaveMode == true }.getOrDefault(false)
        val isAirplaneMode = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val nextAlarmEpochMs = runCatching { alarmManager?.nextAlarmClock?.triggerTime }.getOrNull()

        return DeviceTelemetrySnapshot(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            chargeSource = chargeSource,
            batteryTempCelsius = tempC,
            ramUsedMb = usedRamMb,
            ramTotalMb = totalRamMb,
            storageFreeGb = freeStorageBytes / gbDivisor,
            storageTotalGb = totalStorageBytes / gbDivisor,
            networkLabel = netLabel,
            downBandwidthMbps = downMbps,
            upBandwidthMbps = upMbps,
            signalPercent = signalReading.percent,
            signalDbm = signalReading.dbm,
            signalBars = signalReading.bars,
            mediaVolumePercent = volPct,
            audioOutputRoute = audioRoute,
            activeAudioDeviceName = activeAudioName,
            ringerMode = ringerMode,
            isDndActive = isDndActive,
            isVpnActive = isVpnActive,
            isPowerSaveMode = isPowerSaveMode,
            isAirplaneMode = isAirplaneMode,
            nextAlarmEpochMs = nextAlarmEpochMs
        )
    }
}

/**
 * Computes battery-friendly telemetry polling delay, slowing down automatically when Android
 * Power Saver is enabled.
 */
internal fun computeTelemetryPollIntervalMs(
    baseIntervalMs: Long,
    isPowerSaveMode: Boolean
): Long {
    val safeBase = baseIntervalMs.coerceAtLeast(3_000L)
    return if (isPowerSaveMode) (safeBase * 2L).coerceAtMost(30_000L) else safeBase
}

/**
 * Lifecycle-aware, off-main-thread, shared-cache device telemetry reader.
 * Stops polling completely when the launcher is not RESUMED (backgrounded or screen off) and
 * shares one cached system-service read across all active telemetry widgets.
 */
@Composable
fun rememberLifecycleDeviceTelemetry(
    context: Context,
    enabled: Boolean = true,
    intervalMs: Long = 10_000L
): DeviceTelemetrySnapshot {
    val lifecycleOwner = LocalLifecycleOwner.current
    var snapshot by remember(context, enabled) {
        mutableStateOf(
            if (enabled) DeviceTelemetryReader.readCachedOrFresh(context) else DeviceTelemetrySnapshot()
        )
    }

    LaunchedEffect(context, enabled, intervalMs, lifecycleOwner) {
        if (!enabled) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val fresh = withContext(Dispatchers.Default) {
                    DeviceTelemetryReader.readCachedOrFresh(
                        context = context,
                        minFreshnessMs = (intervalMs * 3L / 4L).coerceAtLeast(2_500L)
                    )
                }
                snapshot = fresh
                delay(computeTelemetryPollIntervalMs(intervalMs, fresh.isPowerSaveMode))
            }
        }
    }

    return snapshot
}
