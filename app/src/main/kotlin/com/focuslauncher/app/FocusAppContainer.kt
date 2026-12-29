package com.focuslauncher.app

import android.content.Context
import com.focuslauncher.core.ai.AiSecretStore
import com.focuslauncher.core.ai.AiVerificationEngine
import com.focuslauncher.core.ai.AndroidKeystoreAiSecretStore
import com.focuslauncher.core.control.FocusControlPlane
import com.focuslauncher.core.control.InProcessFocusControlPlane
import com.focuslauncher.core.data.db.FocusDatabase
import com.focuslauncher.core.data.repository.FocusDashboardRepository
import com.focuslauncher.core.data.repository.LauncherAppsRepository
import com.focuslauncher.core.data.store.AlarmScheduleShadowStore
import com.focuslauncher.core.data.store.LauncherPreferencesStore

/**
 * Main-process application container (never instantiated inside :recovery or :alarm Direct Boot processes).
 */
class FocusAppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: FocusDatabase by lazy {
        FocusDatabase.createEncrypted(appContext)
    }

    val preferencesStore: LauncherPreferencesStore by lazy {
        LauncherPreferencesStore(appContext)
    }

    val alarmScheduleShadowStore: AlarmScheduleShadowStore by lazy {
        AlarmScheduleShadowStore(appContext)
    }

    val controlPlane: FocusControlPlane by lazy {
        InProcessFocusControlPlane()
    }

    val launcherAppsRepository: LauncherAppsRepository by lazy {
        LauncherAppsRepository(appContext, database.appTagMappingDao())
    }

    val dashboardRepository: FocusDashboardRepository by lazy {
        FocusDashboardRepository(
            goalTaskDao = database.goalTaskDao(),
            proofNoteDao = database.proofNoteDao(),
            appTagMappingDao = database.appTagMappingDao(),
            aiReportDao = database.aiAnalysisReportDao()
        )
    }

    val aiSecretStore: AiSecretStore by lazy {
        AndroidKeystoreAiSecretStore(appContext)
    }

    val aiVerificationEngine: AiVerificationEngine by lazy {
        AiVerificationEngine(appContext, aiSecretStore)
    }
}
