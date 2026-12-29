package com.focuslauncher.app.recovery

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Zero-dependency Emergency Recovery Activity isolated in android:process=":recovery"
 * with directBootAware="true". Never touches Room, SQLCipher, Hilt, or Compose.
 */
class EmergencyRecoveryActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val reason = intent?.getStringExtra(EXTRA_REASON) ?: "Boucle de crash détectée"

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (24 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }

        val title = TextView(this).apply {
            text = "Focus Launcher — Mode Secours (:recovery)"
            textSize = 20f
        }
        val desc = TextView(this).apply {
            text = "\nUne erreur répétée ($reason) a déclenché le mode secours afin d'empêcher tout blocage de votre téléphone.\n"
        }
        val openHomeSettingsBtn = Button(this).apply {
            text = "Choisir un autre lanceur système"
            setOnClickListener {
                runCatching {
                    startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                }
            }
        }
        val openDeviceSettingsBtn = Button(this).apply {
            text = "Ouvrir les Paramètres Android"
            setOnClickListener {
                runCatching {
                    startActivity(Intent(Settings.ACTION_SETTINGS))
                }
            }
        }

        root.addView(title)
        root.addView(desc)
        root.addView(openHomeSettingsBtn)
        root.addView(openDeviceSettingsBtn)
        setContentView(root)
    }

    companion object {
        const val EXTRA_REASON = "extra_recovery_reason"
    }
}
