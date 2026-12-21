package com.example.wapianifica

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class SendService : AccessibilityService() {
    private var lastClick = 0L

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        val pkg = e.packageName?.toString() ?: return
        if (pkg != "com.whatsapp" && pkg != "com.whatsapp.w4b") return
        val root = rootInActiveWindow ?: return
        if (System.currentTimeMillis() - lastClick < 4000) return
        val btn = root.findAccessibilityNodeInfosByViewId("$pkg:id/send").firstOrNull() ?: return
        if (btn.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            lastClick = System.currentTimeMillis()
            Handler(Looper.getMainLooper()).postDelayed({ performGlobalAction(GLOBAL_ACTION_HOME) }, 1500)
        }
    }

    override fun onInterrupt() {}
}
