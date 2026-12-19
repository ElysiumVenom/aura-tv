package com.aura.tv

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast

/**
 * The launcher's single screen. Registered for the HOME intent in the manifest.
 * No services and no receivers: the app list is refreshed only when the screen
 * comes back into view, so nothing runs while another app is in front.
 */
class MainActivity : Activity(), HomeUi.Listener {

    private lateinit var prefs: AuraPrefs
    private lateinit var repo: AppRepository
    private lateinit var ui: HomeUi

    private val main = Handler(Looper.getMainLooper())

    private var apps: List<AppEntry> = emptyList()
    @Volatile private var loaded = false
    @Volatile private var fingerprint = 0
    private var loading = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = AuraPrefs(this)
        repo = AppRepository(this)
        ui = HomeUi(this, this)
        setContentView(ui.root)
        render(resetFocus = true)
    }

    override fun onStart() {
        super.onStart()
        refresh()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        // HOME pressed while we are already the foreground launcher.
        ui.goHome()
    }

    @Deprecated("Back on a launcher just returns to the top.")
    override fun onBackPressed() {
        ui.goHome()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Hidden and the system is short on memory: drop cached icons; reloaded on return.
        if (level >= 40) {
            apps = emptyList()
            loaded = false
            ui.clear()
        }
    }

    // ---------------------------------------------------------------- loading

    private fun refresh() {
        if (loading) return
        loading = true
        Thread {
            val fp = repo.fingerprint()
            val fresh = if (!loaded || fp != fingerprint) repo.load() else null
            main.post {
                loading = false
                if (isDestroyed) return@post
                val firstLoad = !loaded
                if (fresh != null) {
                    apps = fresh
                    fingerprint = fp
                    loaded = true
                }
                render(resetFocus = firstLoad)
            }
        }.start()
    }

    private fun render(resetFocus: Boolean) {
        val focusKey = if (resetFocus) null else currentFocus?.tag as? String
        val frequent = apps
            .filter { prefs.launches(it.pkg) > 0 }
            .sortedByDescending { prefs.launches(it.pkg) }
            .take(6)
        ui.render(apps, pickFeatured(), frequent, prefs.accentIndex, loaded, focusKey)
    }

    private fun pickFeatured(): AppEntry? {
        if (apps.isEmpty()) return null
        val pinned = prefs.pinnedPackage
        if (pinned != null) {
            val match = apps.firstOrNull { it.pkg == pinned }
            if (match != null) return match
        }
        val top = apps.maxByOrNull { prefs.launches(it.pkg) }
        if (top != null && prefs.launches(top.pkg) > 0) return top
        for (pkg in PREFERRED_FEATURED) {
            val match = apps.firstOrNull { it.pkg == pkg }
            if (match != null) return match
        }
        return apps[0]
    }

    // ---------------------------------------------------------------- HomeUi.Listener

    override fun onOpen(app: AppEntry) {
        prefs.recordLaunch(app.pkg)
        val intent = Intent(Intent.ACTION_MAIN)
            .setComponent(app.component)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        try {
            startActivity(intent)
        } catch (e: Exception) {
            toast("Can't open " + app.label)
        }
    }

    override fun onMenu(app: AppEntry) {
        val names = ArrayList<String>()
        val actions = ArrayList<() -> Unit>()

        names.add("Open")
        actions.add { onOpen(app) }

        if (prefs.pinnedPackage == app.pkg) {
            names.add("Unpin from Featured")
            actions.add {
                prefs.pinnedPackage = null
                render(resetFocus = false)
            }
        } else {
            names.add("Pin as Featured")
            actions.add {
                prefs.pinnedPackage = app.pkg
                render(resetFocus = true)
            }
        }

        if (prefs.launches(app.pkg) > 0) {
            names.add("Remove from Frequently used")
            actions.add {
                prefs.clearLaunches(app.pkg)
                render(resetFocus = false)
            }
        }

        names.add("App info / Uninstall")
        actions.add {
            val info = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + app.pkg))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                startActivity(info)
            } catch (e: Exception) {
                toast("Not available on this TV")
            }
        }

        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(app.label)
            .setItems(names.toTypedArray()) { _, which -> actions[which]() }
            .show()
    }

    override fun onQuick(action: QuickAction) {
        try {
            startActivity(Intent(action.action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e2: Exception) {
                toast("Not available on this TV")
            }
        }
    }

    override fun onAccent() {
        prefs.accentIndex = (prefs.accentIndex + 1) % ACCENTS.size
        render(resetFocus = false)
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
