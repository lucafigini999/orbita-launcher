package it.igizmo.orbita

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast

/** Azioni di sistema consentite a un'app normale (senza root). */
class Actions(private val ctx: Context) {

    private fun start(intent: Intent): Boolean = try {
        ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: Exception) {
        false
    }

    private fun startAny(vararg intents: Intent) {
        for (i in intents) if (start(i)) return
        Toast.makeText(ctx, "Funzione non disponibile su questo telefono", Toast.LENGTH_SHORT).show()
    }

    fun wifi() = startAny(Intent(Settings.Panel.ACTION_WIFI), Intent(Settings.ACTION_WIFI_SETTINGS))
    fun bluetooth() = startAny(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    fun mobileData() = startAny(
        Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY),
        Intent(Settings.ACTION_DATA_ROAMING_SETTINGS),
    )
    fun airplane() = startAny(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
    fun settings() = startAny(Intent(Settings.ACTION_SETTINGS))
    fun homeSettings() = startAny(Intent(Settings.ACTION_HOME_SETTINGS), Intent(Settings.ACTION_SETTINGS))

    /** Non disturbare: lo attiva direttamente se l'accesso è concesso, altrimenti chiede il permesso una volta. */
    fun toggleFocus() {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (!nm.isNotificationPolicyAccessGranted) {
            Toast.makeText(ctx, "Consenti a Orbita l'accesso a Non disturbare", Toast.LENGTH_LONG).show()
            startAny(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            return
        }
        val on = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        nm.setInterruptionFilter(
            if (on) NotificationManager.INTERRUPTION_FILTER_ALL
            else NotificationManager.INTERRUPTION_FILTER_PRIORITY
        )
    }

    // Torcia
    private val camera = ctx.getSystemService(CameraManager::class.java)
    private val torchId: String? = try {
        camera.cameraIdList.firstOrNull {
            camera.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    } catch (_: Exception) {
        null
    }

    fun registerTorch(onChange: (Boolean) -> Unit): CameraManager.TorchCallback? {
        if (torchId == null) return null
        val cb = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == torchId) onChange(enabled)
            }
        }
        camera.registerTorchCallback(cb, null)
        return cb
    }

    fun unregisterTorch(cb: CameraManager.TorchCallback?) {
        if (cb != null) camera.unregisterTorchCallback(cb)
    }

    fun setTorch(on: Boolean) {
        val id = torchId ?: return
        try {
            camera.setTorchMode(id, on)
        } catch (_: Exception) {
        }
    }

    // Luminosità e volume
    fun canWriteSettings(): Boolean = Settings.System.canWrite(ctx)

    fun requestWriteSettings() {
        Toast.makeText(ctx, "Consenti a Orbita di modificare le impostazioni di sistema", Toast.LENGTH_LONG).show()
        startAny(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + ctx.packageName)))
    }

    fun setBrightness(percent: Int) {
        if (!canWriteSettings()) return
        val cr = ctx.contentResolver
        Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, (percent.coerceIn(1, 100) * 255 / 100))
    }

    fun setVolume(percent: Int) {
        val audio = ctx.getSystemService(AudioManager::class.java)
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        try {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, (percent * max + 50) / 100, 0)
        } catch (_: Exception) {
        }
    }

    // Ricerca e voce
    fun voice() = startAny(
        Intent(Intent.ACTION_VOICE_COMMAND),
        Intent(Intent.ACTION_ASSIST),
    )

    fun webSearch(query: String) = startAny(
        Intent(Intent.ACTION_WEB_SEARCH).putExtra("query", query),
        Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(query))),
    )

    // Gestione app
    fun appInfo(pkg: String) = startAny(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
    )

    fun uninstall(pkg: String) = startAny(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")))

    fun setOrbitWallpaper() = startAny(
        Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            ComponentName(ctx, OrbitWallpaperService::class.java),
        ),
        Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER),
    )

    /** Apre la tendina delle notifiche di sistema (API nascosta ma stabile da anni). */
    @SuppressLint("WrongConstant")
    fun expandNotifications() {
        try {
            val sbm = ctx.getSystemService("statusbar")
            Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(sbm)
        } catch (_: Exception) {
        }
    }
}
