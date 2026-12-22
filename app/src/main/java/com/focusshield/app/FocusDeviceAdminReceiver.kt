package com.focusshield.app

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

class FocusDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        Toast.makeText(context, "Anti-Uninstall protection enabled", Toast.LENGTH_SHORT).show()
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        val prefs = PrefsManager(context)
        return if (prefs.isStrictLocked()) {
            "Strict Mode abhi LOCKED hai! Apne aap ko mat todo."
        } else {
            "Disable karne se FocusShield ko uninstall kiya ja sakega."
        }
    }
}
