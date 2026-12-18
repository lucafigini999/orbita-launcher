package it.igizmo.orbita

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Grotesk = FontFamily(
    Font(R.font.space_grotesk_light, FontWeight.Light),
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
)

val Mono = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
)

/** Etichetta in stile telemetria: mono, maiuscolo, spaziato. */
fun telemetry(color: Color = Palette.Muted, spacing: Float = 2f) = TextStyle(
    fontFamily = Mono,
    fontSize = 11.sp,
    letterSpacing = spacing.sp,
    color = color,
)

/** Icona a tratto sottile da un path SVG su griglia 24x24, come nella mockup. */
fun strokeIcon(path: String, width: Float = 1.5f): ImageVector =
    ImageVector.Builder(
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(
        pathData = addPathNodes(path),
        fill = null,
        stroke = SolidColor(Color.White),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()

object Glyphs {
    val Sliders = strokeIcon("M4 7h10M18 7h2M4 17h2M10 17h10M16 5a2 2 0 1 0 0 4 2 2 0 0 0 0-4zM8 15a2 2 0 1 0 0 4 2 2 0 0 0 0-4z")
    val Close = strokeIcon("M5 5l14 14M19 5L5 19")
    val Search = strokeIcon("M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM20 20l-4-4")
    val Mic = strokeIcon("M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3zM5 11a7 7 0 0 0 14 0M12 18v3", 1.8f)
    val Wifi = strokeIcon("M2 9a15 15 0 0 1 20 0M5 12.5a10 10 0 0 1 14 0M8.5 16a5 5 0 0 1 7 0M12 19.5h.01")
    val Bluetooth = strokeIcon("M7 7l10 10-5 5V2l5 5L7 17")
    val Signal = strokeIcon("M6 20v-4M10 20v-8M14 20v-12M18 20V4")
    val Torch = strokeIcon("M8 2h8v5l-2 3v12h-4V10L8 7z")
    val Plane = strokeIcon("M10 13L3 11l1-2 7 1 4-7h2l-1 7 5 1v2l-5 1 1 6h-2l-4-6z")
    val Moon = strokeIcon("M12 3a9 9 0 1 0 9 9 7 7 0 0 1-9-9z")
    val Bell = strokeIcon("M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 21h4")
    val Orbit = strokeIcon("M12 4a8 8 0 1 0 0 16 8 8 0 0 0 0-16zM12 1.5v2")
    val Gear = strokeIcon("M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M5 19l2-2M17 7l2-2")
    val Home = strokeIcon("M4 11l8-7 8 7v9H4zM10 20v-5h4v5")
}
