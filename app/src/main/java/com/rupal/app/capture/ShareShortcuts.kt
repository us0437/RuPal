package com.rupal.app.capture

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.rupal.app.MainActivity
import com.rupal.app.R

/**
 * Publishes the "Log expense" direct-share target, so RuPal appears in the top row of the share
 * sheet (where it can be pinned) when you share a GPay or PhonePe receipt.
 */
object ShareShortcuts {
    private const val CATEGORY = "com.rupal.app.category.LOG_EXPENSE"

    fun publish(context: Context) {
        val shortcut = ShortcutInfoCompat.Builder(context, "log_expense")
            .setShortLabel("Log expense")
            .setLongLabel("Log expense in RuPal")
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW))
            .setLongLived(true)
            .setCategories(setOf(CATEGORY))
            .build()
        ShortcutManagerCompat.pushDynamicShortcut(context, shortcut)
    }
}
