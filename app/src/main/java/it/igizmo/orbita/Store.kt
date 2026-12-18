package it.igizmo.orbita

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color

/** Colori d'accento disponibili, gli stessi della mockup. */
val Accents = listOf(
    "Ambra" to Color(0xFFE8A33D),
    "Ciano" to Color(0xFF5AD1E6),
    "Bianco" to Color(0xFFE6E1D6),
    "Allarme" to Color(0xFFFF6B4A),
)

object Palette {
    val Void = Color(0xFF050505)
    val Panel = Color(0xFF0D0C0B)
    val Line = Color(0xFF2A2723)
    val LineSoft = Color(0xFF1D1B18)
    val Text = Color(0xFFE9E4DA)
    val Muted = Color(0xFF9A9388)
}

/** Preferenze persistenti: accento e moduli fissati in Home. */
class Store(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("orbita", Context.MODE_PRIVATE)

    var accentIndex: Int
        get() = prefs.getInt("accent", 0).coerceIn(0, Accents.lastIndex)
        set(value) = prefs.edit().putInt("accent", value).apply()

    /** null = mai configurati: la Home usa i moduli predefiniti. */
    var pinned: List<String>?
        get() = prefs.getString("pinned", null)?.split('|')?.filter { it.isNotBlank() }
        set(value) = prefs.edit().putString("pinned", value?.joinToString("|")).apply()

    companion object {
        const val MAX_MODULES = 16
    }
}
