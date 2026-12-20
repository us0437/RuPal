package com.rupal.app

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import com.rupal.app.capture.ShareShortcuts
import com.rupal.app.security.AppLock
import com.rupal.app.ui.LockScreen
import com.rupal.app.ui.RuPalBackground
import com.rupal.app.ui.SpikeScreen
import com.rupal.app.ui.theme.RuPalTheme

class MainActivity : FragmentActivity() {

    private var unlocked by mutableStateOf(false)
    private var lockMessage by mutableStateOf<String?>(null)
    private var noScreenLock by mutableStateOf(false)
    private var autoPrompted = false
    private var backgroundedAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // No screenshots, and a blank preview in the recent-apps screen.
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        ShareShortcuts.publish(this)
        setContent {
            RuPalTheme {
                RuPalBackground {
                    if (unlocked) SpikeScreen(noScreenLock = noScreenLock)
                    else LockScreen(message = lockMessage, onUnlock = ::requestUnlock)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (backgroundedAt != 0L && SystemClock.elapsedRealtime() - backgroundedAt > RELOCK_AFTER_MS) {
            unlocked = false
            autoPrompted = false
        }
        backgroundedAt = 0L
        if (!unlocked && !autoPrompted) {
            autoPrompted = true
            requestUnlock()
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) backgroundedAt = SystemClock.elapsedRealtime()
    }

    private fun requestUnlock() {
        if (!AppLock.isAvailable(this)) {
            // The phone has no screen lock, so there's nothing to verify against.
            noScreenLock = true
            unlocked = true
            return
        }
        AppLock.prompt(
            this,
            onUnlocked = { unlocked = true; lockMessage = null },
            onFailed = { lockMessage = it },
        )
    }

    private companion object {
        /** Coming back within 30 seconds (e.g. from Settings) doesn't ask again. */
        const val RELOCK_AFTER_MS = 30_000L
    }
}
