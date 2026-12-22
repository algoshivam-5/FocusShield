package com.focusshield.app

import android.app.admin.DevicePolicyManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.switchmaterial.SwitchMaterial
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: PrefsManager
    private lateinit var dpm: DevicePolicyManager
    private lateinit var adminComponent: ComponentName

    private lateinit var tvAccessibilityStatus: TextView
    private lateinit var tvAdminStatus: TextView
    private lateinit var tvLockStatus: TextView
    private lateinit var tvBlockedCount: TextView

    private lateinit var switchPorn: SwitchMaterial
    private lateinit var switchReels: SwitchMaterial
    private lateinit var switchShorts: SwitchMaterial
    private lateinit var switchAntiBypass: SwitchMaterial

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = PrefsManager(this)
        dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        adminComponent = ComponentName(this, FocusDeviceAdminReceiver::class.java)

        tvAccessibilityStatus = findViewById(R.id.tvAccessibilityStatus)
        tvAdminStatus = findViewById(R.id.tvAdminStatus)
        tvLockStatus = findViewById(R.id.tvLockStatus)
        tvBlockedCount = findViewById(R.id.tvBlockedCount)

        switchPorn = findViewById(R.id.switchPorn)
        switchReels = findViewById(R.id.switchReels)
        switchShorts = findViewById(R.id.switchShorts)
        switchAntiBypass = findViewById(R.id.switchAntiBypass)

        findViewById<Button>(R.id.btnEnableAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<Button>(R.id.btnEnableAdmin).setOnClickListener {
            if (!dpm.isAdminActive(adminComponent)) {
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                    putExtra(
                        DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        "Isse Strict Mode me app ko uninstall hone se roka ja sakta hai."
                    )
                }
                startActivity(intent)
            } else {
                Toast.makeText(this, "Anti-Uninstall pehle se ON hai", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.btnCopyDns).setOnClickListener {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Private DNS", "family.cloudflare-dns.com"))
            Toast.makeText(this, "Copied: family.cloudflare-dns.com", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnOpenNetworkSettings).setOnClickListener {
            startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
        }

        findViewById<Button>(R.id.btnLock24h).setOnClickListener {
            lockStrictMode(24L * 60 * 60 * 1000, "24 ghante")
        }

        findViewById<Button>(R.id.btnLock7d).setOnClickListener {
            lockStrictMode(7L * 24 * 60 * 60 * 1000, "7 din")
        }

        findViewById<Button>(R.id.btnLock30d).setOnClickListener {
            lockStrictMode(30L * 24 * 60 * 60 * 1000, "30 din")
        }

        setupSwitchListeners()
    }

    override fun onResume() {
        super.onResume()
        refreshUI()
    }

    private fun setupSwitchListeners() {
        switchPorn.setOnCheckedChangeListener { _, isChecked ->
            if (!prefs.isStrictLocked()) prefs.blockPorn = isChecked else refreshUI()
        }
        switchReels.setOnCheckedChangeListener { _, isChecked ->
            if (!prefs.isStrictLocked()) prefs.blockReels = isChecked else refreshUI()
        }
        switchShorts.setOnCheckedChangeListener { _, isChecked ->
            if (!prefs.isStrictLocked()) prefs.blockShorts = isChecked else refreshUI()
        }
        switchAntiBypass.setOnCheckedChangeListener { _, isChecked ->
            if (!prefs.isStrictLocked()) prefs.antiBypass = isChecked else refreshUI()
        }
    }

    private fun lockStrictMode(durationMs: Long, label: String) {
        if (!isAccessibilityServiceEnabled()) {
            Toast.makeText(this, "Pehle Accessibility Service ON karo!", Toast.LENGTH_LONG).show()
            return
        }
        prefs.blockPorn = true
        prefs.blockReels = true
        prefs.blockShorts = true
        prefs.antiBypass = true
        prefs.lockForMillis(durationMs)
        Toast.makeText(this, "Strict Mode $label ke liye LOCK ho gaya!", Toast.LENGTH_LONG).show()
        refreshUI()
    }

    private fun refreshUI() {
        val accessibilityOn = isAccessibilityServiceEnabled()
        val adminOn = dpm.isAdminActive(adminComponent)
        val locked = prefs.isStrictLocked()

        tvAccessibilityStatus.text = if (accessibilityOn) "Status: ON" else "Status: OFF"
        tvAdminStatus.text = if (adminOn) "Anti-Uninstall: ON" else "Anti-Uninstall: OFF"
        tvBlockedCount.text = "Total Blocked Attempts: ${prefs.blockedCount}"

        if (locked) {
            val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            tvLockStatus.text = "LOCKED until ${fmt.format(Date(prefs.strictLockUntil))}"
        } else {
            tvLockStatus.text = "Unlocked (Select duration below to lock)"
        }

        switchPorn.isChecked = prefs.blockPorn
        switchReels.isChecked = prefs.blockReels
        switchShorts.isChecked = prefs.blockShorts
        switchAntiBypass.isChecked = prefs.antiBypass

        val editable = !locked
        switchPorn.isEnabled = editable
        switchReels.isEnabled = editable
        switchShorts.isEnabled = editable
        switchAntiBypass.isEnabled = editable
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val expected = "${packageName}/${BlockerAccessibilityService::class.java.canonicalName}"
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expected, ignoreCase = true)) {
                return true
            }
        }
        return false
    }
}
