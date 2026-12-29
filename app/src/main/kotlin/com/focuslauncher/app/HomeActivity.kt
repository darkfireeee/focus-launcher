package com.focuslauncher.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.focuslauncher.core.data.store.LauncherPreferences
import com.focuslauncher.core.uiengine.pack.FocusBindingsConfig
import com.focuslauncher.core.uiengine.pack.FocusPackCodec
import com.focuslauncher.core.uiengine.theme.FocusLauncherTheme
import com.focuslauncher.feature.agenda.AgendaScreen
import com.focuslauncher.feature.agenda.AgendaViewModel
import com.focuslauncher.feature.aiinsights.AiInsightsScreen
import com.focuslauncher.feature.aiinsights.AiInsightsViewModel
import com.focuslauncher.feature.home.HomeNavCallbacks
import com.focuslauncher.feature.home.HomeScreen
import com.focuslauncher.feature.home.HomeViewModel
import com.focuslauncher.feature.onboarding.AppSelectionScreen
import com.focuslauncher.feature.onboarding.AppSelectionViewModel
import com.focuslauncher.feature.proofsnotes.ProofsNotesScreen
import com.focuslauncher.feature.proofsnotes.ProofsNotesViewModel

private object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val AGENDA = "agenda"
    const val PROOFS_NOTES = "proofs_notes"
    const val MANAGE_APPS = "manage_apps"
    const val AI_INSIGHTS = "ai_insights"
    const val SYSTEM_STUDIO = "system_studio"
}

class HomeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as FocusApplication).container

        setContent {
            val prefs by container.preferencesStore.preferences.collectAsStateWithLifecycle(
                initialValue = LauncherPreferences()
            )
            val activePreset = FocusPackCodec.resolveActivePreset(
                priority = prefs.activePriority,
                bindings = FocusBindingsConfig(
                    autoSwitchEnabled = prefs.autoContextSwitchEnabled,
                    p1DeepFocusPreset = prefs.deepFocusPreset,
                    p4FreeTimePreset = prefs.freeTimePreset
                )
            )

            FocusLauncherTheme(presetId = activePreset) {
                val navController = rememberNavController()
                val startDestination = if (prefs.onboardingCompleted) Routes.HOME else Routes.ONBOARDING

                NavHost(
                    navController = navController,
                    startDestination = startDestination
                ) {
                    composable(Routes.ONBOARDING) {
                        val vm: AppSelectionViewModel = viewModel(
                            factory = AppSelectionViewModel.Factory(
                                appsRepository = container.launcherAppsRepository,
                                preferencesStore = container.preferencesStore
                            )
                        )
                        AppSelectionScreen(
                            viewModel = vm,
                            isInitialOnboarding = true,
                            onCompleted = {
                                navController.navigate(Routes.HOME) {
                                    popUpTo(Routes.ONBOARDING) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(Routes.HOME) {
                        val vm: HomeViewModel = viewModel(
                            factory = HomeViewModel.Factory(
                                appsRepository = container.launcherAppsRepository,
                                dashboardRepository = container.dashboardRepository,
                                preferencesStore = container.preferencesStore,
                                controlPlane = container.controlPlane
                            )
                        )
                        HomeScreen(
                            viewModel = vm,
                            nav = HomeNavCallbacks(
                                onOpenAgenda = { navController.navigate(Routes.AGENDA) },
                                onOpenProofsNotes = { navController.navigate(Routes.PROOFS_NOTES) },
                                onOpenAppVisibilityManager = { navController.navigate(Routes.MANAGE_APPS) },
                                onOpenAiInsights = { navController.navigate(Routes.AI_INSIGHTS) },
                                onOpenSystemStudio = { navController.navigate(Routes.SYSTEM_STUDIO) }
                            )
                        )
                    }

                    composable(Routes.AGENDA) {
                        val vm: AgendaViewModel = viewModel(
                            factory = AgendaViewModel.Factory(
                                context = container.appContext,
                                goalTaskDao = container.database.goalTaskDao(),
                                blockerControlDao = container.database.blockerControlDao(),
                                alarmScheduler = container.alarmScheduler
                            )
                        )
                        AgendaScreen(
                            viewModel = vm,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.PROOFS_NOTES) {
                        val vm: ProofsNotesViewModel = viewModel(
                            factory = ProofsNotesViewModel.Factory(
                                context = container.appContext,
                                proofNoteDao = container.database.proofNoteDao(),
                                goalTaskDao = container.database.goalTaskDao(),
                                dashboardRepository = container.dashboardRepository,
                                preferencesStore = container.preferencesStore,
                                aiEngine = container.aiVerificationEngine
                            )
                        )
                        ProofsNotesScreen(
                            viewModel = vm,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.MANAGE_APPS) {
                        val vm: AppSelectionViewModel = viewModel(
                            factory = AppSelectionViewModel.Factory(
                                appsRepository = container.launcherAppsRepository,
                                preferencesStore = container.preferencesStore
                            )
                        )
                        AppSelectionScreen(
                            viewModel = vm,
                            isInitialOnboarding = false,
                            onCompleted = { navController.popBackStack() },
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.AI_INSIGHTS) {
                        val vm: AiInsightsViewModel = viewModel(
                            factory = AiInsightsViewModel.Factory(
                                preferencesStore = container.preferencesStore,
                                dashboardRepository = container.dashboardRepository,
                                aiEngine = container.aiVerificationEngine,
                                secretStore = container.aiSecretStore
                            )
                        )
                        AiInsightsScreen(
                            viewModel = vm,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.SYSTEM_STUDIO) {
                        SystemControlStudioScreen(
                            container = container,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
