package xyz.draumaz.wearosexpandnotif

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * On the watch face, Wear OS shows a new notification full screen. Inside an app it only
 * shows a small icon at the bottom of the screen (the "HUN" icon), which you have to tap
 * to see the notification.
 *
 * This service watches for that icon and taps it as soon as it appears, so a notification
 * opens full screen wherever you are, the same way it does on the watch face.
 */
class AutoExpandService : AccessibilityService() {

    private lateinit var prefs: Prefs
    private val main = Handler(Looper.getMainLooper())

    /** When we last tapped an icon, so one notification is not tapped twice. */
    private var lastExpandAt = 0L

    /**
     * The icon's window can show up a moment before its views are laid out, so after each
     * window change we look again a few times over the next second.
     */
    private var burstStep = 0
    private val scan = object : Runnable {
        override fun run() {
            if (tryExpand()) {
                burstStep = BURST_DELAYS.size
                return
            }
            if (++burstStep < BURST_DELAYS.size) {
                main.postDelayed(this, BURST_DELAYS[burstStep] - BURST_DELAYS[burstStep - 1])
            }
        }
    }

    override fun onServiceConnected() {
        prefs = Prefs(this)
        Log.i(TAG, "connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!prefs.enabled) return
        val pkg = event.packageName?.toString()
        // Window-list changes carry no package; everything else must come from system UI.
        if (event.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED && pkg != SYSUI_PKG) return
        startBurst()
    }

    private fun startBurst() {
        main.removeCallbacks(scan)
        burstStep = 0
        main.post(scan)
    }

    /** Taps the notification icon if it is on screen. Returns true when it did. */
    private fun tryExpand(): Boolean {
        if (SystemClock.uptimeMillis() - lastExpandAt < DEBOUNCE_MS) return false
        val icon = findHunIcon() ?: return false

        val bounds = Rect().also(icon::getBoundsInScreen)
        if (bounds.isEmpty) return false

        lastExpandAt = SystemClock.uptimeMillis()
        val clicked = icon.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        Log.i(TAG, "expanding notification (click=$clicked) at $bounds")
        if (!clicked) tap(bounds.exactCenterX(), bounds.exactCenterY())
        return true
    }

    private fun findHunIcon(): AccessibilityNodeInfo? {
        val roots = runCatching { windows.mapNotNull { it.root } }.getOrDefault(emptyList())
        for (root in roots) {
            if (root.packageName?.toString() != SYSUI_PKG) continue
            val hit = root.findAccessibilityNodeInfosByViewId(HUN_ICON_ID)
                .firstOrNull { it.isVisibleToUser }
            if (hit != null) return hit
        }
        return null
    }

    private fun tap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 50)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        main.removeCallbacks(scan)
        super.onDestroy()
    }

    private companion object {
        const val TAG = "AutoExpand"
        const val SYSUI_PKG = "com.google.android.wearable.sysui"
        const val HUN_ICON_ID = "$SYSUI_PKG:id/hun_icon"
        const val DEBOUNCE_MS = 1500L
        val BURST_DELAYS = longArrayOf(0, 80, 200, 400, 700, 1100)
    }
}
