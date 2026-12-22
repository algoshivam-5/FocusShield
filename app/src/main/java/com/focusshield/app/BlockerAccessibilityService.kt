package com.focusshield.app

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

class BlockerAccessibilityService : AccessibilityService() {

    private lateinit var prefs: PrefsManager
    private var lastBlockTime = 0L
    private val mainHandler = Handler(Looper.getMainLooper())

    private val browserPackages = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "org.mozilla.firefox",
        "com.brave.browser",
        "com.microsoft.emmx",
        "com.sec.android.app.sbrowser",
        "com.opera.browser",
        "com.opera.mini.native",
        "com.duckduckgo.mobile.android",
        "com.UCMobile.intl",
        "com.mi.globalbrowser"
    )

    private val adultKeywords = listOf(
        "pornhub", "xvideos", "xnxx", "xhamster", "redtube", "youporn",
        "spankbang", "brazzers", "bangbros", "eporner", "tnaflix",
        "chaturbate", "stripchat", "cam4", "livejasmin", "onlyfans",
        "hentai", "rule34", "nhentai", "porn", "xxx", "sexvideo",
        "desisex", "indianporn", "adultvideo", "freesex"
    )

    private val instagramReelsIds = listOf(
        "com.instagram.android:id/clips_viewer_view_pager",
        "com.instagram.android:id/clips_video_container",
        "com.instagram.android:id/reel_viewer_root"
    )

    private val youtubeShortsIds = listOf(
        "com.google.android.youtube:id/reel_player_page_container",
        "com.google.android.youtube:id/reel_watch_fragment_root",
        "com.google.android.youtube:id/reel_recycler"
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = PrefsManager(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        val root = rootInActiveWindow ?: return

        try {
            // 1. Strict anti-bypass guard: prevent disabling in Settings while locked
            if (prefs.antiBypass && prefs.isStrictLocked() && pkg == "com.android.settings") {
                if (isTryingToDisableFocusShield(root)) {
                    blockNow("Strict Mode ON hai! Abhi FocusShield band nahi kar sakte.", goHome = true)
                    return
                }
            }

            // 2. Block Instagram Reels
            if (prefs.blockReels && pkg == "com.instagram.android") {
                if (hasAnyViewId(root, instagramReelsIds) || isOnInstagramReelsTab(root)) {
                    blockNow("Instagram Reels blocked! Focus on your goals.", goHome = false)
                    return
                }
            }

            // 3. Block YouTube Shorts
            if (prefs.blockShorts && pkg == "com.google.android.youtube") {
                if (hasAnyViewId(root, youtubeShortsIds)) {
                    blockNow("YouTube Shorts blocked! Focus on your goals.", goHome = false)
                    return
                }
            }

            // 4. Block adult websites in browsers
            if (prefs.blockPorn && pkg in browserPackages) {
                val urlText = extractBrowserUrl(root)
                if (urlText != null && containsAdultKeyword(urlText)) {
                    blockNow("Adult site blocked! Stay strong.", goHome = true)
                    return
                }
            }
        } finally {
            root.recycle()
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    private fun blockNow(message: String, goHome: Boolean) {
        val now = System.currentTimeMillis()
        if (now - lastBlockTime < 800L) return
        lastBlockTime = now

        prefs.incrementBlockedCount()
        if (goHome) {
            performGlobalAction(GLOBAL_ACTION_HOME)
        } else {
            performGlobalAction(GLOBAL_ACTION_BACK)
        }

        mainHandler.post {
            Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun hasAnyViewId(root: AccessibilityNodeInfo, ids: List<String>): Boolean {
        for (id in ids) {
            val nodes = root.findAccessibilityNodeInfosByViewId(id)
            if (!nodes.isNullOrEmpty()) {
                return true
            }
        }
        return false
    }

    private fun isOnInstagramReelsTab(root: AccessibilityNodeInfo): Boolean {
        val selectedNodes = root.findAccessibilityNodeInfosByText("Reels")
        for (node in selectedNodes) {
            val desc = node.contentDescription?.toString()?.lowercase() ?: ""
            if (node.isSelected && (desc.contains("reel") || node.text?.toString()?.lowercase() == "reels")) {
                return true
            }
        }
        return false
    }

    private fun extractBrowserUrl(root: AccessibilityNodeInfo): String? {
        val commonUrlBarIds = listOf(
            "com.android.chrome:id/url_bar",
            "com.brave.browser:id/url_bar",
            "com.microsoft.emmx:id/url_bar",
            "org.mozilla.firefox:id/mozac_browser_toolbar_url_view",
            "com.sec.android.app.sbrowser:id/location_bar_edit_text",
            "com.duckduckgo.mobile.android:id/omnibarTextInput",
            "com.opera.browser:id/url_field"
        )
        for (id in commonUrlBarIds) {
            val nodes = root.findAccessibilityNodeInfosByViewId(id)
            if (!nodes.isNullOrEmpty()) {
                return nodes.first().text?.toString()?.lowercase()
            }
        }
        return null
    }

    private fun containsAdultKeyword(text: String): Boolean {
        val clean = text.lowercase()
        return adultKeywords.any { keyword -> clean.contains(keyword) }
    }

    private fun isTryingToDisableFocusShield(root: AccessibilityNodeInfo): Boolean {
        val appNodes = root.findAccessibilityNodeInfosByText("FocusShield")
        if (appNodes.isNullOrEmpty()) return false

        val dangerKeywords = listOf(
            "Uninstall", "Force stop", "Disable", "Clear storage",
            "Clear data", "Use FocusShield", "Deactivate"
        )
        return dangerKeywords.any { word ->
            !root.findAccessibilityNodeInfosByText(word).isNullOrEmpty()
        }
    }
}
