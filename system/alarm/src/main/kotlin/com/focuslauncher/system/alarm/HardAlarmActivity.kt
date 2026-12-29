package com.focuslauncher.system.alarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.focuslauncher.core.domain.model.UiPresetId
import com.focuslauncher.core.uiengine.theme.FocusLauncherTheme

/**
 * Full-screen Hard-Alarm Activity (:alarm, directBootAware="true"):
 * Shows over lock screen and guides the user directly into starting their planned task.
 */
class HardAlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val blockId = intent?.getStringExtra(AlarmScheduler.EXTRA_BLOCK_ID) ?: "manual"
        val title = intent?.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Session Deep Focus"
        val goalTitle = intent?.getStringExtra(AlarmScheduler.EXTRA_GOAL_TITLE) ?: "Objectif prioritaire"
        val endEpochMs = intent?.getLongExtra(AlarmScheduler.EXTRA_END_EPOCH_MS, System.currentTimeMillis() + 45 * 60_000L)
            ?: (System.currentTimeMillis() + 45 * 60_000L)
        val launchPkg = intent?.getStringExtra(AlarmScheduler.EXTRA_LAUNCH_PKG)

        setContent {
            FocusLauncherTheme(presetId = UiPresetId.PAPER_EINK, darkTheme = true) {
                var snoozesUsed by remember { mutableIntStateOf(0) }
                val maxSnoozes = 2

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Spacer(Modifier.height(24.dp))
                            Text(
                                text = "ALARME D'OBJECTIF · FOCUS LAUNCHER",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.height(20.dp))
                            Text(
                                text = title,
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Objectif lié : $goalTitle",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                textAlign = TextAlign.Center
                            )
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = {
                                    stopRingingService()
                                    dismissKeyguardAndLaunch(launchPkg)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                            ) {
                                Text(
                                    text = "Démarrer la tâche maintenant",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (snoozesUsed < maxSnoozes) {
                                OutlinedButton(
                                    onClick = {
                                        snoozesUsed++
                                        stopRingingService()
                                        AlarmScheduler(this@HardAlarmActivity).scheduleTaskAlarm(
                                            blockId = "$blockId-snooze-$snoozesUsed",
                                            title = "$title (Rappel $snoozesUsed/$maxSnoozes)",
                                            goalTitle = goalTitle,
                                            triggerAtEpochMs = System.currentTimeMillis() + 5 * 60_000L,
                                            blockEndEpochMs = endEpochMs,
                                            launchPkgName = launchPkg
                                        )
                                        finish()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Répéter dans 5 min (${maxSnoozes - snoozesUsed} restants)")
                                }
                            }

                            TextButton(
                                onClick = {
                                    stopRingingService()
                                    finish()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Reporter et journaliser (sans blocage)")
                            }
                        }
                    }
                }
            }
        }
    }

    private fun stopRingingService() {
        val stop = Intent(this, HardAlarmRingingService::class.java).apply {
            action = AlarmScheduler.ACTION_STOP_HARD_ALARM
        }
        startService(stop)
    }

    private fun dismissKeyguardAndLaunch(launchPkg: String?) {
        val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val launchAction = {
            if (!launchPkg.isNullOrBlank()) {
                val target = packageManager.getLaunchIntentForPackage(launchPkg)
                if (target != null) {
                    target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { startActivity(target) }
                }
            } else {
                val home = packageManager.getLaunchIntentForPackage(packageName)
                home?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (home != null) runCatching { startActivity(home) }
            }
            finish()
        }

        if (km.isKeyguardLocked) {
            km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    launchAction()
                }

                override fun onDismissCancelled() {
                    finish()
                }
            })
        } else {
            launchAction()
        }
    }
}
