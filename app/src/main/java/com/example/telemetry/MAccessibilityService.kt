package com.example.telemetry

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.example.model.AppActivity
import com.example.model.InAppAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AccessibilityAppContext(
    val packageName: String,
    val appActivity: AppActivity,
    val inAppAction: InAppAction,
    val lastTypingMillis: Long = 0L,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

/**
 * AccessibilityService enabled optionally by the user so M can detect which app is open
 * and the current in-app context (typing, chatting, watching video, listening to music, or call)
 * in real time without storing or transmitting private text.
 */
class MAccessibilityService : AccessibilityService() {

    private var lastPackage: String = ""
    private var lastTypingAt: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        _isServiceEnabled.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return
        // Ignore system input method keyboards and transient system overlays
        if (pkg.contains("inputmethod") || pkg == "com.android.systemui") return

        val now = System.currentTimeMillis()
        val app = AppActivity.fromPackageName(pkg)
        val className = event.className?.toString().orEmpty().lowercase()

        if (event.eventType == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED) {
            lastTypingAt = now
        } else if (pkg != lastPackage) {
            lastTypingAt = 0L
        }
        lastPackage = pkg

        val recentlyTyped = (now - lastTypingAt) < 4000L
        val action = classifyInAppAction(app, className, event.eventType, recentlyTyped)

        _liveContext.value =
            AccessibilityAppContext(
                packageName = pkg,
                appActivity = app,
                inAppAction = action,
                lastTypingMillis = lastTypingAt,
                updatedAtMillis = now,
            )
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        _isServiceEnabled.value = false
        super.onDestroy()
    }

    private fun classifyInAppAction(
        app: AppActivity,
        className: String,
        eventType: Int,
        recentlyTyped: Boolean,
    ): InAppAction {
        if (className.contains("voip") || className.contains("call")) {
            return InAppAction.IN_CALL
        }
        if (recentlyTyped || eventType == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED) {
            return InAppAction.TYPING
        }
        return when (app) {
            AppActivity.WHATSAPP, AppActivity.TELEGRAM -> {
                if (className.contains("status") || className.contains("story")) InAppAction.WATCHING_VIDEO
                else InAppAction.CHATTING
            }
            AppActivity.LARK_PLAYER, AppActivity.SPOTIFY, AppActivity.YOUTUBE_MUSIC ->
                InAppAction.LISTENING_MUSIC
            AppActivity.YOUTUBE, AppActivity.TIKTOK -> InAppAction.WATCHING_VIDEO
            AppActivity.INSTAGRAM, AppActivity.FACEBOOK -> {
                if (className.contains("reel") || className.contains("video") || className.contains("story")) {
                    InAppAction.WATCHING_VIDEO
                } else if (className.contains("direct") || className.contains("chat") || className.contains("thread")) {
                    InAppAction.CHATTING
                } else {
                    InAppAction.BROWSING
                }
            }
            AppActivity.CHROME -> InAppAction.BROWSING
            AppActivity.M_APP -> InAppAction.ACTIVE
            AppActivity.IDLE -> InAppAction.ACTIVE
            AppActivity.OTHER -> InAppAction.BROWSING
        }
    }

    companion object {
        private val _isServiceEnabled = MutableStateFlow(false)
        val isServiceEnabled: StateFlow<Boolean> = _isServiceEnabled.asStateFlow()

        private val _liveContext = MutableStateFlow<AccessibilityAppContext?>(null)
        val liveContext: StateFlow<AccessibilityAppContext?> = _liveContext.asStateFlow()
    }
}
