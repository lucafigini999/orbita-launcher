package it.igizmo.orbita

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.provider.MediaStore
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.text.Collator
import java.util.Locale

data class AppEntry(
    val key: String,
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    /** Icona monocromatica (va colorata) oppure icona originale in scala di grigi. */
    val icon: ImageBitmap,
    val monochrome: Boolean,
)

class AppRepository(private val context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val iconPx = (context.resources.displayMetrics.density * 48).toInt()

    fun loadAll(): List<AppEntry> {
        val collator = Collator.getInstance(Locale.ITALIAN)
        return launcherApps.getActivityList(null, Process.myUserHandle())
            .filter { it.componentName.packageName != context.packageName }
            .map { toEntry(it) }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
    }

    private fun toEntry(info: LauncherActivityInfo): AppEntry {
        val drawable = info.getIcon(0)
        val mono = monochromeLayer(drawable)
        val bitmap = if (mono != null) renderMono(mono) else renderGray(drawable)
        return AppEntry(
            key = info.componentName.flattenToString(),
            label = info.label.toString(),
            component = info.componentName,
            user = info.user,
            icon = bitmap.asImageBitmap(),
            monochrome = mono != null,
        )
    }

    private fun monochromeLayer(d: Drawable): Drawable? =
        if (Build.VERSION.SDK_INT >= 33 && d is AdaptiveIconDrawable) d.monochrome else null

    /** Il livello monocromatico è disegnato su 108dp con 72dp visibili: lo ingrandiamo di conseguenza. */
    private fun renderMono(d: Drawable): Bitmap {
        val s = iconPx
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val pad = s * 18 / 72
        d.setBounds(-pad, -pad, s + pad, s + pad)
        d.draw(Canvas(bmp))
        return bmp
    }

    private fun renderGray(d: Drawable): Bitmap {
        val s = iconPx
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val copy = d.constantState?.newDrawable()?.mutate() ?: d.mutate()
        copy.setBounds(0, 0, s, s)
        copy.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
        copy.alpha = 220
        copy.draw(Canvas(bmp))
        return bmp
    }

    fun launch(app: AppEntry) {
        try {
            launcherApps.startMainActivity(app.component, app.user, null, null)
        } catch (_: Exception) {
        }
    }

    /** Moduli predefiniti: telefono, messaggi, posta, browser, fotocamera, galleria, mappe, agenda, note, musica, Claude, impostazioni. */
    fun defaultModules(all: List<AppEntry>): List<String> {
        val pm = context.packageManager
        val byPackage = all.groupBy { it.component.packageName }
        val picks = mutableListOf<String>()

        fun addPackage(pkg: String?) {
            if (pkg == null) return
            val entry = byPackage[pkg]?.firstOrNull() ?: return
            if (entry.key !in picks) picks += entry.key
        }

        fun resolve(intent: Intent): String? =
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName?.takeIf { it != "android" }

        fun category(cat: String) = resolve(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, cat))

        addPackage(resolve(Intent(Intent.ACTION_DIAL)))
        addPackage(category(Intent.CATEGORY_APP_MESSAGING))
        addPackage(category(Intent.CATEGORY_APP_EMAIL))
        addPackage(category(Intent.CATEGORY_APP_BROWSER))
        addPackage(resolve(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)))
        addPackage(category(Intent.CATEGORY_APP_GALLERY))
        addPackage(category(Intent.CATEGORY_APP_MAPS))
        addPackage(category(Intent.CATEGORY_APP_CALENDAR))
        addPackage("com.google.android.keep")
        addPackage(category(Intent.CATEGORY_APP_MUSIC))
        addPackage("com.anthropic.claude")
        addPackage(resolve(Intent(android.provider.Settings.ACTION_SETTINGS)))
        // Completa fino a 12 con le prime app in ordine alfabetico.
        for (e in all) {
            if (picks.size >= 12) break
            if (e.key !in picks) picks += e.key
        }
        return picks
    }
}
