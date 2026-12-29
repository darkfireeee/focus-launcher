package com.focuslauncher.core.uiengine.pack

import com.focuslauncher.core.domain.model.FocusPriority
import com.focuslauncher.core.domain.model.UiPresetId
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class SurfaceStyle {
    MATERIAL_YOU_TONAL,
    PAPER_BONE,
    PAPER_DARK_INK,
    FROSTED_GLASS,
    OPAQUE_GLASS
}

@Serializable
enum class MotionProfile {
    EXPRESSIVE_SPRING,
    SUBTLE,
    ZERO_ANIMATION
}

@Serializable
data class LayoutSnapshot(
    val presetId: UiPresetId,
    val columns: Int = 4,
    val showAppIcons: Boolean = true,
    val showClockPoster: Boolean = false,
    val showSearchPill: Boolean = true,
    val showNowNextBanner: Boolean = true
)

@Serializable
data class FocusBindingsConfig(
    val autoSwitchEnabled: Boolean = true,
    val p0GraceMinutes: Int = 20,
    val p1DeepFocusPreset: UiPresetId = UiPresetId.PAPER_EINK,
    val p2LightWorkPreset: UiPresetId = UiPresetId.PIXEL_M3E,
    val p3EveningPreset: UiPresetId = UiPresetId.PAPER_EINK,
    val p4FreeTimePreset: UiPresetId = UiPresetId.PIXEL_M3E
)

/**
 * Lossless .focuspack.json v1 configuration separating freeLayout and focusLayout.
 */
@Serializable
data class FocusPackV1(
    val schemaVersion: Int = 1,
    val packName: String = "Focus Launcher Default",
    val freeLayout: LayoutSnapshot = LayoutSnapshot(
        presetId = UiPresetId.PIXEL_M3E,
        columns = 4,
        showAppIcons = true,
        showClockPoster = false,
        showSearchPill = true,
        showNowNextBanner = true
    ),
    val focusLayout: LayoutSnapshot = LayoutSnapshot(
        presetId = UiPresetId.PAPER_EINK,
        columns = 1,
        showAppIcons = false,
        showClockPoster = true,
        showSearchPill = false,
        showNowNextBanner = true
    ),
    val surfaceStyle: SurfaceStyle = SurfaceStyle.MATERIAL_YOU_TONAL,
    val motionProfile: MotionProfile = MotionProfile.EXPRESSIVE_SPRING,
    val focusBindings: FocusBindingsConfig = FocusBindingsConfig()
)

object FocusPackCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(pack: FocusPackV1): String = json.encodeToString(pack)

    fun decode(rawJson: String): Result<FocusPackV1> = runCatching {
        val parsed = json.decodeFromString<FocusPackV1>(rawJson)
        require(parsed.schemaVersion >= 1) { "Unsupported schemaVersion: ${parsed.schemaVersion}" }
        parsed
    }

    fun resolveActivePreset(
        priority: FocusPriority,
        bindings: FocusBindingsConfig,
        lowBatterySafeMode: Boolean = false
    ): UiPresetId {
        if (lowBatterySafeMode) return UiPresetId.PAPER_EINK
        if (!bindings.autoSwitchEnabled) return bindings.p4FreeTimePreset
        return when (priority) {
            FocusPriority.P0_ALARM_PROOF -> UiPresetId.PAPER_EINK
            FocusPriority.P1_DEEP_FOCUS -> bindings.p1DeepFocusPreset
            FocusPriority.P2_LIGHT_WORK -> bindings.p2LightWorkPreset
            FocusPriority.P3_EVENING_SLEEP -> bindings.p3EveningPreset
            FocusPriority.P4_FREE_TIME -> bindings.p4FreeTimePreset
        }
    }
}
