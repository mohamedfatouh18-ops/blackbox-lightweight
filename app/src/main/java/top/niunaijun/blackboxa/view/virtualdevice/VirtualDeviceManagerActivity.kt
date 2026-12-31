package top.niunaijun.blackboxa.view.virtualdevice

import android.app.AlertDialog
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackboxa.app.AppManager

/**
 * Manages BlackBox virtual users as isolated app/data profiles.
 * This is app-level virtualization, not a second Android OS or kernel.
 */
class VirtualDeviceManagerActivity : AppCompatActivity() {
    private lateinit var content: LinearLayout
    private val prefs by lazy {
        getSharedPreferences("VirtualDeviceProfiles", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Virtual phone profiles"

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 20, 24, 24)
        }
        val header = TextView(this).apply {
            text = "Virtual phone manager"
            textSize = 23f
        }
        root.addView(header)
        root.addView(TextView(this).apply {
            text = "Each profile has its own virtual app list and app data inside the BlackBox container. The Android kernel, hardware and host process are still shared; this is not a full second Android operating system."
            textSize = 14f
            setPadding(0, 12, 0, 16)
        })
        root.addView(Button(this).apply {
            text = "Create virtual phone"
            setOnClickListener { createProfile() }
        })
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(content)
        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
        renderProfiles()
    }

    private fun renderProfiles() {
        content.removeAllViews()
        val users = try { BlackBoxCore.get().users.sortedBy { it.id } } catch (t: Throwable) { emptyList() }
        users.forEach { user ->
            val isHostProfile = user.id == 0
            val label = prefs.getString("name_${user.id}", if (isHostProfile) "Default profile" else "Virtual phone ${user.id}")
                ?: "Virtual phone ${user.id}"
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(16, 14, 16, 14)
                val title = TextView(this@VirtualDeviceManagerActivity).apply {
                    text = "$label  (Profile ID: ${user.id})"
                    textSize = 18f
                }
                addView(title)
                addView(TextView(this@VirtualDeviceManagerActivity).apply {
                    val count = try { BlackBoxCore.get().getInstalledApplications(0, user.id).size } catch (_: Throwable) { 0 }
                    text = "Virtual apps: $count"
                    textSize = 14f
                    setPadding(0, 6, 0, 8)
                })
                if (!isHostProfile) {
                    addView(Button(this@VirtualDeviceManagerActivity).apply {
                        text = "Delete this virtual phone and its virtual app data"
                        setOnClickListener { confirmDelete(user.id, label) }
                    })
                } else {
                    addView(TextView(this@VirtualDeviceManagerActivity).apply {
                        text = "Protected default profile"
                        textSize = 13f
                    })
                }
            }
            content.addView(card)
            content.addView(TextView(this).apply { text = " " })
        }
    }

    private fun createProfile() {
        try {
            val core = BlackBoxCore.get()
            val nextId = (core.users.maxOfOrNull { it.id } ?: 0) + 1
            val created = core.createUser(nextId)
            if (created == null) {
                showMessage("The container did not create a profile.")
                return
            }
            val name = "Virtual phone $nextId"
            prefs.edit().putString("name_$nextId", name).apply()
            renderProfiles()
            showMessage("Created $name. Install APKs into this profile from the main app's add button; they will be registered under this virtual profile.")
        } catch (t: Throwable) {
            showMessage("Could not create virtual phone: ${t.message}")
        }
    }

    private fun confirmDelete(id: Int, name: String) {
        AlertDialog.Builder(this)
            .setTitle("Delete $name?")
            .setMessage("This permanently removes the profile's virtual installed-app records and virtual user data. It does not uninstall apps from the host phone.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                try {
                    BlackBoxCore.get().deleteUser(id)
                    prefs.edit().remove("name_$id").apply()
                    renderProfiles()
                    showMessage("Virtual profile deleted.")
                } catch (t: Throwable) {
                    showMessage("Delete failed: ${t.message}")
                }
            }.show()
    }

    private fun showMessage(message: String) {
        AlertDialog.Builder(this).setMessage(message).setPositiveButton("OK", null).show()
    }
}
