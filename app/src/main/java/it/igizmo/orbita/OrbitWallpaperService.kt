package it.igizmo.orbita

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.compose.ui.graphics.toArgb
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Sfondo animato per blocco e Home: anelli orbitali con un satellite che gira lento. */
class OrbitWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = OrbitEngine()

    inner class OrbitEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var accent = Accents[0].second.toArgb()
        private val drawRunnable = Runnable { draw() }

        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; color = Color.rgb(0x2A, 0x27, 0x23)
        }
        private val dashed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; color = Color.rgb(0x1D, 0x1B, 0x18)
        }
        private val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
        }
        private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
        private val tick = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0x2A, 0x27, 0x23) }

        override fun onVisibilityChanged(v: Boolean) {
            visible = v
            if (v) {
                accent = Accents[Store(applicationContext).accentIndex].second.toArgb()
                draw()
            } else handler.removeCallbacks(drawRunnable)
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visible = false
            handler.removeCallbacks(drawRunnable)
            super.onSurfaceDestroyed(holder)
        }

        private fun draw() {
            val holder = surfaceHolder
            var c: Canvas? = null
            try {
                c = holder.lockCanvas()
                if (c != null) paint(c)
            } catch (_: Exception) {
            } finally {
                if (c != null) try { holder.unlockCanvasAndPost(c) } catch (_: Exception) {}
            }
            handler.removeCallbacks(drawRunnable)
            if (visible) handler.postDelayed(drawRunnable, 50)
        }

        private fun paint(c: Canvas) {
            val w = c.width.toFloat()
            val h = c.height.toFloat()
            val d = resources.displayMetrics.density
            c.drawColor(Color.rgb(5, 5, 5))

            val cx = w / 2
            val cy = h * 0.40f
            val r = min(w, h) * 0.40f

            ring.strokeWidth = 1 * d
            dashed.strokeWidth = 1 * d
            dashed.pathEffect = DashPathEffect(floatArrayOf(2 * d, 6 * d), 0f)
            arc.strokeWidth = 2 * d
            arc.color = accent
            dot.color = accent

            c.drawCircle(cx, cy, r, ring)
            c.drawCircle(cx, cy, r * 0.88f, dashed)
            c.drawCircle(cx, cy, r * 1.18f, dashed)

            // Arco che "respira" lentamente
            val t = SystemClock.uptimeMillis()
            val sweep = 200f + 40f * sin(t / 6000.0).toFloat()
            c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -90f, sweep, false, arc)

            // Tacche ogni 30 gradi sull'anello esterno
            for (i in 0 until 12) {
                val a = Math.toRadians(i * 30.0)
                val x = cx + (r * 1.18f) * sin(a).toFloat()
                val y = cy - (r * 1.18f) * cos(a).toFloat()
                c.drawCircle(x, y, 1.6f * d, tick)
            }

            // Satellite: un giro ogni 24 secondi
            val ang = Math.toRadians((t % 24_000L) / 24_000.0 * 360.0)
            c.drawCircle(cx + r * sin(ang).toFloat(), cy - r * cos(ang).toFloat(), 4 * d, dot)

            // Secondo satellite sull'orbita esterna, più lento e in verso opposto
            val ang2 = Math.toRadians(360.0 - (t % 90_000L) / 90_000.0 * 360.0)
            dot.alpha = 140
            c.drawCircle(cx + r * 1.18f * sin(ang2).toFloat(), cy - r * 1.18f * cos(ang2).toFloat(), 2.5f * d, dot)
            dot.alpha = 255
        }
    }
}
