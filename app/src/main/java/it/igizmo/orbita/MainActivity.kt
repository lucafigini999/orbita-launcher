package it.igizmo.orbita

import android.content.Intent
import android.content.pm.LauncherApps
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.os.UserHandle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Overlay { None, Drawer, Controls }

class MainActivity : ComponentActivity() {

    private lateinit var store: Store
    private lateinit var repo: AppRepository
    lateinit var actions: Actions
        private set

    var apps by mutableStateOf<List<AppEntry>>(emptyList())
        private set
    var pinned by mutableStateOf<List<String>>(emptyList())
        private set
    var accentIndex by mutableIntStateOf(0)
        private set
    var status by mutableStateOf(Status())
        private set
    var torchOn by mutableStateOf(false)
        private set
    var overlay by mutableStateOf(Overlay.None)
    var searchFocus by mutableIntStateOf(0)
        private set

    private var torchCallback: CameraManager.TorchCallback? = null

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = reload()
        override fun onPackageAdded(packageName: String, user: UserHandle) = reload()
        override fun onPackageChanged(packageName: String, user: UserHandle) = reload()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = reload()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = reload()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        store = Store(this)
        repo = AppRepository(this)
        actions = Actions(this)
        accentIndex = store.accentIndex

        getSystemService(LauncherApps::class.java).registerCallback(packageCallback)
        torchCallback = actions.registerTorch { torchOn = it }
        reload()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    status = withContext(Dispatchers.Default) { SystemStatus.read(this@MainActivity) }
                    delay(4000)
                }
            }
        }

        setContent { OrbitaApp(this) }
    }

    override fun onDestroy() {
        getSystemService(LauncherApps::class.java).unregisterCallback(packageCallback)
        actions.unregisterTorch(torchCallback)
        super.onDestroy()
    }

    /** Il tasto Home premuto mentre Orbita è già in primo piano chiude i pannelli. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        overlay = Overlay.None
    }

    private fun reload() {
        lifecycleScope.launch {
            val list = withContext(Dispatchers.Default) { repo.loadAll() }
            apps = list
            val keys = list.map { it.key }.toSet()
            val saved = store.pinned
            pinned = (saved ?: repo.defaultModules(list)).filter { it in keys }
        }
    }

    fun refreshStatus() {
        lifecycleScope.launch {
            status = withContext(Dispatchers.Default) { SystemStatus.read(this@MainActivity) }
        }
    }

    fun launch(app: AppEntry) {
        repo.launch(app)
        overlay = Overlay.None
    }

    fun togglePin(app: AppEntry) {
        val now = pinned.toMutableList()
        if (app.key in now) now.remove(app.key)
        else if (now.size < Store.MAX_MODULES) now.add(app.key)
        else {
            android.widget.Toast.makeText(this, "Massimo ${Store.MAX_MODULES} moduli", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        pinned = now
        store.pinned = now
    }

    fun movePin(app: AppEntry, delta: Int) {
        val now = pinned.toMutableList()
        val i = now.indexOf(app.key)
        val j = i + delta
        if (i < 0 || j !in now.indices) return
        now.removeAt(i)
        now.add(j, app.key)
        pinned = now
        store.pinned = now
    }

    fun setAccent(index: Int) {
        accentIndex = index
        store.accentIndex = index
    }

    fun openDrawer(withSearch: Boolean) {
        overlay = Overlay.Drawer
        if (withSearch) searchFocus++
    }

    fun toggleTorch() = actions.setTorch(!torchOn)
}
