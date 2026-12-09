package com.focusguard.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.focusguard.app.BlockShieldActivity
import com.focusguard.app.data.BlockRepository

class AppBlockerService : AccessibilityService() {

    private lateinit var repository: BlockRepository
    private var lastTriggerTime = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        repository = BlockRepository(applicationContext)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkgName = event.packageName?.toString() ?: return

        if (pkgName == packageName || pkgName == "com.android.systemui") return

        val activeSchedule = repository.getActiveBlockingSchedule(pkgName) ?: return

        val now = System.currentTimeMillis()
        if (now - lastTriggerTime < 800L) return
        lastTriggerTime = now

        performGlobalAction(GLOBAL_ACTION_HOME)

        val shieldIntent = Intent(this, BlockShieldActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(BlockShieldActivity.EXTRA_BLOCKED_PACKAGE, pkgName)
            putExtra(BlockShieldActivity.EXTRA_SCHEDULE_LABEL, activeSchedule.label)
            putExtra(BlockShieldActivity.EXTRA_SCHEDULE_TIME, activeSchedule.formattedTimeRange())
        }
        startActivity(shieldIntent)
    }

    override fun onInterrupt() {
        // No-op
    }
}
