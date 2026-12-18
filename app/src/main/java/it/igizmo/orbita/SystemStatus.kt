package it.igizmo.orbita

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Status(
    val battery: Int = 0,
    val charging: Boolean = false,
    val memoryUsed: Int = 0,
    val storageUsed: Int = 0,
    val network: String = "—",
    val nextAlarm: String? = null,
    val wifiOn: Boolean = false,
    val bluetoothOn: Boolean = false,
    val mobileData: Boolean = false,
    val airplane: Boolean = false,
    val focus: Boolean = false,
    val brightness: Int = 50,
    val volume: Int = 50,
)

object SystemStatus {
    fun read(ctx: Context): Status {
        val batt = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batt?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = batt?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val plugged = (batt?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0

        val am = ctx.getSystemService(ActivityManager::class.java)
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val memUsed = if (mi.totalMem > 0) (100 - mi.availMem * 100 / mi.totalMem).toInt() else 0

        val stat = StatFs(Environment.getDataDirectory().path)
        val storUsed = if (stat.totalBytes > 0) (100 - stat.availableBytes * 100 / stat.totalBytes).toInt() else 0

        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        val net = when {
            caps == null -> "OFFLINE"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WI-FI"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "DATI MOBILI"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ETHERNET"
            else -> "CONNESSO"
        }

        val alarm = ctx.getSystemService(AlarmManager::class.java).nextAlarmClock?.let {
            SimpleDateFormat("EEE HH:mm", Locale.ITALIAN).format(Date(it.triggerTime)).uppercase(Locale.ITALIAN)
        }

        val wifi = try {
            ctx.applicationContext.getSystemService(WifiManager::class.java).isWifiEnabled
        } catch (_: Exception) { false }
        val bt = try {
            ctx.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == true
        } catch (_: Exception) { false }
        val airplane = Settings.Global.getInt(ctx.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val focus = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN

        val bright = Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
        val audio = ctx.getSystemService(AudioManager::class.java)
        val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val vol = audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / maxVol

        return Status(
            battery = if (scale > 0) level * 100 / scale else level,
            charging = plugged,
            memoryUsed = memUsed,
            storageUsed = storUsed,
            network = net,
            nextAlarm = alarm,
            wifiOn = wifi,
            bluetoothOn = bt,
            mobileData = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true,
            airplane = airplane,
            focus = focus,
            brightness = (bright * 100 / 255).coerceIn(0, 100),
            volume = vol,
        )
    }
}
