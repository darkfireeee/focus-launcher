package com.focuslauncher.core.uiengine.pack

import com.focuslauncher.core.domain.model.FocusPriority
import com.focuslauncher.core.domain.model.UiPresetId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusPackCodecTest {

    @Test
    fun roundTripSerializationPreservesFreeAndFocusLayouts() {
        val original = FocusPackV1(
            packName = "Calm Student",
            freeLayout = LayoutSnapshot(presetId = UiPresetId.PIXEL_M3E, columns = 5, showAppIcons = true),
            focusLayout = LayoutSnapshot(presetId = UiPresetId.PAPER_EINK, columns = 1, showAppIcons = false, showClockPoster = true)
        )

        val encoded = FocusPackCodec.encode(original)
        val decoded = FocusPackCodec.decode(encoded).getOrThrow()

        assertEquals(original, decoded)
        assertTrue(encoded.contains("\"freeLayout\""))
        assertTrue(encoded.contains("\"focusLayout\""))
    }

    @Test
    fun contextualPresetResolverSwitchesP1ToPaperAndP4ToPixel() {
        val bindings = FocusBindingsConfig(
            autoSwitchEnabled = true,
            p1DeepFocusPreset = UiPresetId.PAPER_EINK,
            p4FreeTimePreset = UiPresetId.PIXEL_M3E
        )

        assertEquals(UiPresetId.PAPER_EINK, FocusPackCodec.resolveActivePreset(FocusPriority.P1_DEEP_FOCUS, bindings))
        assertEquals(UiPresetId.PIXEL_M3E, FocusPackCodec.resolveActivePreset(FocusPriority.P4_FREE_TIME, bindings))
        assertEquals(
            UiPresetId.PAPER_EINK,
            FocusPackCodec.resolveActivePreset(FocusPriority.P4_FREE_TIME, bindings, lowBatterySafeMode = true)
        )
    }
}
