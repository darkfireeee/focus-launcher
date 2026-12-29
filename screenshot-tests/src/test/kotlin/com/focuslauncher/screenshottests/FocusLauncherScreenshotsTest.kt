package com.focuslauncher.screenshottests

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.focuslauncher.core.data.db.entity.NoteEntity
import com.focuslauncher.core.data.db.entity.ProofArtifactEntity
import com.focuslauncher.core.data.db.entity.TimeBlockEntity
import com.focuslauncher.core.domain.model.AiAnalysisResult
import com.focuslauncher.core.domain.model.AiAnalysisType
import com.focuslauncher.core.domain.model.AiBackendMode
import com.focuslauncher.core.domain.model.AiProviderConfig
import com.focuslauncher.core.domain.model.AppCategory
import com.focuslauncher.core.domain.model.AppVisibility
import com.focuslauncher.core.domain.model.FocusPriority
import com.focuslauncher.core.domain.model.LauncherAppItem
import com.focuslauncher.core.domain.model.NowNextSchedule
import com.focuslauncher.core.domain.model.UiPresetId
import com.focuslauncher.core.domain.model.VerificationVerdict
import com.focuslauncher.core.uiengine.theme.FocusLauncherTheme
import com.focuslauncher.feature.agenda.AgendaContent
import com.focuslauncher.feature.agenda.AgendaUiState
import com.focuslauncher.feature.aiinsights.AiInsightsContent
import com.focuslauncher.feature.aiinsights.AiInsightsUiState
import com.focuslauncher.feature.home.HomeContent
import com.focuslauncher.feature.home.HomeUiState
import com.focuslauncher.feature.onboarding.AppSelectionContent
import com.focuslauncher.feature.onboarding.AppSelectionFilter
import com.focuslauncher.feature.onboarding.AppSelectionUiState
import com.focuslauncher.feature.proofsnotes.ProofsNotesContent
import com.focuslauncher.feature.proofsnotes.ProofsNotesUiState
import com.focuslauncher.system.alarm.HardAlarmContent
import org.junit.Rule
import org.junit.Test

/**
 * Renders real Pixel 6 Jetpack Compose screenshots via Android LayoutLib (Paparazzi).
 */
class FocusLauncherScreenshotsTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6,
        theme = "android:Theme.Material.NoActionBar"
    )

    private val samplePinnedApps = listOf(
        LauncherAppItem("com.google.android.dialer", 0, "Téléphone", AppCategory.COMMUNICATION, AppVisibility.PINNED_HOME, isEssential = true, pinnedOrder = 0),
        LauncherAppItem("md.obsidian", 0, "Obsidian", AppCategory.WORK, AppVisibility.PINNED_HOME, pinnedOrder = 1),
        LauncherAppItem("com.ichi2.anki", 0, "AnkiDroid", AppCategory.LEARNING, AppVisibility.PINNED_HOME, pinnedOrder = 2),
        LauncherAppItem("com.github.android", 0, "GitHub", AppCategory.WORK, AppVisibility.PINNED_HOME, pinnedOrder = 3),
        LauncherAppItem("com.termux", 0, "Termux", AppCategory.WORK, AppVisibility.PINNED_HOME, pinnedOrder = 4),
        LauncherAppItem("com.whatsapp", 0, "Messages", AppCategory.COMMUNICATION, AppVisibility.PINNED_HOME, pinnedOrder = 5),
        LauncherAppItem("com.android.camera", 0, "Caméra", AppCategory.UTILITY, AppVisibility.PINNED_HOME, isEssential = true, pinnedOrder = 6),
        LauncherAppItem("com.protonmail.android", 0, "Mail", AppCategory.COMMUNICATION, AppVisibility.PINNED_HOME, pinnedOrder = 7)
    )

    private val sampleAllApps = samplePinnedApps + listOf(
        LauncherAppItem("com.instagram.android", 0, "Instagram", AppCategory.SOCIAL_DISTRACTION, AppVisibility.HIDDEN_FROM_LAUNCHER, isDistraction = true),
        LauncherAppItem("com.zhiliaoapp.musically", 0, "TikTok", AppCategory.SOCIAL_DISTRACTION, AppVisibility.HIDDEN_FROM_LAUNCHER, isDistraction = true),
        LauncherAppItem("com.google.android.youtube", 0, "YouTube", AppCategory.MEDIA, AppVisibility.HIDDEN_FROM_LAUNCHER, isDistraction = true),
        LauncherAppItem("com.reddit.frontpage", 0, "Reddit", AppCategory.SOCIAL_DISTRACTION, AppVisibility.HIDDEN_FROM_LAUNCHER, isDistraction = true),
        LauncherAppItem("com.android.settings", 0, "Paramètres", AppCategory.UTILITY, AppVisibility.VISIBLE_DRAWER, isEssential = true)
    )

    private val sampleSchedule = NowNextSchedule(
        currentBlockTitle = "Deep Work : Architecture Kotlin & VPN",
        currentGoalTitle = "Livrer Focus Launcher v1",
        currentEndTimeLabel = "11:30",
        nextBlockTitle = "Revue Preuves & Bilan IA",
        nextStartTimeLabel = "14:00",
        activeFocusPriority = FocusPriority.P4_FREE_TIME
    )

    @Test
    fun shot01_onboarding_app_selection() {
        val state = AppSelectionUiState(
            isLoading = false,
            filter = AppSelectionFilter.ALL,
            allApps = sampleAllApps,
            filteredApps = sampleAllApps,
            pinnedCount = 8,
            visibleDrawerCount = 1,
            hiddenCount = 4
        )
        paparazzi.snapshot("01_onboarding_selection_apps") {
            FocusLauncherTheme(presetId = UiPresetId.PIXEL_M3E, darkTheme = true) {
                AppSelectionContent(state = state, isInitialOnboarding = true)
            }
        }
    }

    @Test
    fun shot02_home_pixel_m3e() {
        val state = HomeUiState(
            activePreset = UiPresetId.PIXEL_M3E,
            activePriority = FocusPriority.P4_FREE_TIME,
            pinnedApps = samplePinnedApps,
            visibleDrawerApps = samplePinnedApps,
            hiddenAppsCount = 4,
            nowNext = sampleSchedule
        )
        paparazzi.snapshot("02_home_pixel_m3e") {
            FocusLauncherTheme(presetId = UiPresetId.PIXEL_M3E, darkTheme = true) {
                HomeContent(state = state, clockLabel = "09:42", dateLabel = "mardi 29 décembre")
            }
        }
    }

    @Test
    fun shot03_home_paper_eink() {
        val state = HomeUiState(
            activePreset = UiPresetId.PAPER_EINK,
            activePriority = FocusPriority.P1_DEEP_FOCUS,
            pinnedApps = samplePinnedApps.take(5),
            visibleDrawerApps = samplePinnedApps,
            hiddenAppsCount = 4,
            nowNext = sampleSchedule.copy(activeFocusPriority = FocusPriority.P1_DEEP_FOCUS)
        )
        paparazzi.snapshot("03_home_paper_eink") {
            FocusLauncherTheme(presetId = UiPresetId.PAPER_EINK, darkTheme = false) {
                HomeContent(state = state, clockLabel = "09:42", dateLabel = "mardi 29 décembre")
            }
        }
    }

    @Test
    fun shot04_home_focus_niagara() {
        val state = HomeUiState(
            activePreset = UiPresetId.FOCUS_NIAGARA,
            activePriority = FocusPriority.P2_LIGHT_WORK,
            pinnedApps = samplePinnedApps.take(6),
            visibleDrawerApps = samplePinnedApps,
            hiddenAppsCount = 4,
            nowNext = sampleSchedule
        )
        paparazzi.snapshot("04_home_focus_niagara") {
            FocusLauncherTheme(presetId = UiPresetId.FOCUS_NIAGARA, darkTheme = true) {
                HomeContent(state = state, clockLabel = "09:42", dateLabel = "mardi 29 décembre")
            }
        }
    }

    @Test
    fun shot05_home_smart_launcher_6_pro() {
        val state = HomeUiState(
            activePreset = UiPresetId.SMART_LAUNCHER_6_PRO,
            activePriority = FocusPriority.P4_FREE_TIME,
            pinnedApps = samplePinnedApps,
            visibleDrawerApps = samplePinnedApps,
            hiddenAppsCount = 4,
            nowNext = sampleSchedule
        )
        paparazzi.snapshot("05_home_smart_launcher_6_pro") {
            FocusLauncherTheme(presetId = UiPresetId.SMART_LAUNCHER_6_PRO, darkTheme = true) {
                HomeContent(state = state, clockLabel = "09:42", dateLabel = "mardi 29 décembre")
            }
        }
    }

    @Test
    fun shot06_agenda_and_alarms() {
        val now = 1_767_000_000_000L
        val state = AgendaUiState(
            selectedDateIso = "2026-12-29",
            todayBlocks = listOf(
                TimeBlockEntity("b1", "t1", "g1", "Deep Work : Moteur VPN & Bloqueur", now, now + 5400_000L, "FLOATING_LOCAL", "Africa/Abidjan", "2026-12-29", 9 * 60, 90, isAnchorTask = true, status = "COMPLETED"),
                TimeBlockEntity("b2", "t2", "g1", "Révision Algorithmes & Fiches Anki", now + 7200_000L, now + 10800_000L, "FLOATING_LOCAL", "Africa/Abidjan", "2026-12-29", 11 * 60, 60, isAnchorTask = true, status = "SCHEDULED"),
                TimeBlockEntity("b3", "t3", "g1", "Clôture Soir, Preuves & Bilan IA", now + 21600_000L, now + 23400_000L, "FIXED_INSTANT", "Africa/Abidjan", "2026-12-29", 18 * 60, 30, isAnchorTask = false, status = "SCHEDULED")
            ),
            totalPlannedDeepWorkMinutes = 180,
            statusBanner = "Vraie alarme armée pour 11:00 (USAGE_ALARM + FullScreenIntent)."
        )
        paparazzi.snapshot("06_agenda_alarmes") {
            FocusLauncherTheme(presetId = UiPresetId.PIXEL_M3E, darkTheme = true) {
                AgendaContent(state = state)
            }
        }
    }

    @Test
    fun shot07_hard_alarm_fullscreen() {
        paparazzi.snapshot("07_vraie_alarme_plein_ecran") {
            FocusLauncherTheme(presetId = UiPresetId.PAPER_EINK, darkTheme = true) {
                HardAlarmContent(
                    title = "Révision Algorithmes & Anki",
                    goalTitle = "Réussir les examens du semestre",
                    snoozesRemaining = 2
                )
            }
        }
    }

    @Test
    fun shot08_proofs_vault() {
        val now = 1_767_000_000_000L
        val state = ProofsNotesUiState(
            proofs = listOf(
                ProofArtifactEntity(
                    id = "p1", goalId = "g1", taskId = "t1", level = "L2_PHOTO_OR_SCREENSHOT",
                    mediaRelativePath = "proof_vault/proof_1767000.jpg",
                    redactedOcrText = "45 cartes Anki révisées — 96% réussite",
                    notePayload = "Photo live cahier d'exercices + 45 cartes Anki validées",
                    contentSha256 = "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08",
                    prevChainHash = "GENESIS_FOCUS_LAUNCHER_V1",
                    chainHash = "4e6cdc2495a0192071976b66748c70c6c0f82f7b676a1970a067d1af8394eb5d",
                    corroborationScore = 92, capturedAtMs = now
                ),
                ProofArtifactEntity(
                    id = "p2", goalId = "g1", taskId = "t2", level = "L1_NOTE_CHECKLIST",
                    notePayload = "Bilan Deep Work : 13 modules compilés et 17 tests verts",
                    contentSha256 = "5310e95495847a844ac2f8a1a685a9943af9319592c40a905f2f4c24234c9b80",
                    prevChainHash = "4e6cdc2495a0192071976b66748c70c6c0f82f7b676a1970a067d1af8394eb5d",
                    chainHash = "afbf88b37315e573600d089f848dfe49e8fda4c33d0af87c9e4268ff7f525267",
                    corroborationScore = 84, capturedAtMs = now + 60_000L
                )
            ),
            notes = listOf(
                NoteEntity("n1", "Bilan Deep Work", "Chaîne cryptographique vérifiée + export Obsidian prêt.", true, null, now, now)
            ),
            statusMessage = "Chaîne de preuves INTÈGRE (2 preuves vérifiées ECDSA AndroidKeyStore)."
        )
        paparazzi.snapshot("08_preuves_et_bloc_notes") {
            FocusLauncherTheme(presetId = UiPresetId.PIXEL_M3E, darkTheme = true) {
                ProofsNotesContent(state = state, initialTab = 0)
            }
        }
    }

    @Test
    fun shot09_ai_insights_and_verification() {
        val state = AiInsightsUiState(
            config = AiProviderConfig(
                mode = AiBackendMode.BYOK_GEMINI,
                modelName = "gemini-2.5-flash",
                redactSensitiveData = true,
                includeProofOcrText = true,
                includeNotesSummary = true,
                consentGranted = true
            ),
            hasStoredApiKey = true,
            statusMessage = "Analyse de l'avancement terminée (Gemini gemini-2.5-flash).",
            reports = listOf(
                AiAnalysisResult(
                    id = "r1",
                    createdAtEpochMs = 1_767_000_000_000L,
                    analysisType = AiAnalysisType.PROGRESS_REVIEW,
                    providerLabel = "Gemini (gemini-2.5-flash)",
                    verdict = VerificationVerdict.VERIFIED,
                    confidenceScore = 91,
                    summary = "Excellente progression cette semaine : 86 % des créneaux Deep Work respectés et 4 apps de distraction masquées hors de vue.",
                    strengths = listOf("Régularité matinale 09h–11h (+28 % vs semaine passée)", "Preuves L1/L2 vérifiées sans rupture de chaîne"),
                    risks = listOf("Pics d'ouverture détectés entre 21h et 22h"),
                    nextActions = listOf("Activer automatiquement Paper E-Ink dès 21h00", "Conserver 2 Tâches Ancres maximum demain"),
                    sanitizedPayloadPreview = "{\"focusScorePercent\":86}"
                )
            )
        )
        paparazzi.snapshot("09_api_ia_et_verification") {
            FocusLauncherTheme(presetId = UiPresetId.PIXEL_M3E, darkTheme = true) {
                AiInsightsContent(state = state)
            }
        }
    }
}
