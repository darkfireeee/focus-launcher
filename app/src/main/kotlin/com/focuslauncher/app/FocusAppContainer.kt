package com.focuslauncher.app

import android.content.Context
import com.focuslauncher.core.ai.AiSecretStore
import com.focuslauncher.core.ai.AiVerificationEngine
import com.focuslauncher.core.ai.AndroidKeystoreAiSecretStore
import com.focuslauncher.core.control.FocusControlPlane
import com.focuslauncher.core.data.db.FocusDatabase
import com.focuslauncher.core.data.repository.FocusDashboardRepository
import com.focuslauncher.core.data.repository.LauncherAppsRepository
import com.focuslauncher.core.data.store.AlarmScheduleShadowStore
import com.focuslauncher.core.data.store.LauncherPreferencesStore
import com.focuslauncher.system.alarm.AlarmScheduler
import com.focuslauncher.system.blocker.BlockerRuntimeBridge
import com.focuslauncher.system.blocker.DeviceOwnerPolicyController
import com.focuslauncher.system.blocker.SystemFocusControlPlane

/**
 * Main-process application container wiring Room/SQLCipher, AlarmScheduler,
 * SystemFocusControlPlane (Accessibility/VPN/DeviceOwner), and F17 AI Engine.
 */
class FocusAppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val database: FocusDatabase by lazy {
        FocusDatabase.createEncrypted(appContext)
    }

    val preferencesStore: LauncherPreferencesStore by lazy {
        LauncherPreferencesStore(appContext)
    }

    val alarmScheduleShadowStore: AlarmScheduleShadowStore by lazy {
        AlarmScheduleShadowStore(appContext)
    }

    val alarmScheduler: AlarmScheduler by lazy {
        AlarmScheduler(appContext, alarmScheduleShadowStore)
    }

    val blockerRuntimeBridge: BlockerRuntimeBridge by lazy {
        BlockerRuntimeBridge(appContext)
    }

    val deviceOwnerController: DeviceOwnerPolicyController by lazy {
        DeviceOwnerPolicyController(appContext)
    }

    val controlPlane: FocusControlPlane by lazy {
        SystemFocusControlPlane(
            context = appContext,
            appTagMappingDao = database.appTagMappingDao(),
            bridge = blockerRuntimeBridge,
            deviceOwnerController = deviceOwnerController
        )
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
