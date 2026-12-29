package com.focuslauncher.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusModelsTest {

    @Test
    fun appIdentityDistinguishesWorkAndPersonalProfiles() {
        val personal = AppIdentity("com.whatsapp", 0L)
        val work = AppIdentity("com.whatsapp", 10L)
        assertEquals("com.whatsapp#0", personal.compositeKey)
        assertEquals("com.whatsapp#10", work.compositeKey)
    }

    @Test
    fun aiProviderConfigRequiresExplicitConsentAndRequiredFields() {
        assertFalse(AiProviderConfig(mode = AiBackendMode.BYOK_GEMINI, modelName = "gemini-2.5-flash", consentGranted = false).isReady)
        assertTrue(AiProviderConfig(mode = AiBackendMode.BYOK_GEMINI, modelName = "gemini-2.5-flash", consentGranted = true).isReady)
        assertFalse(AiProviderConfig(mode = AiBackendMode.COMPANION_VERIFICATION_APP, companionPackageName = "", consentGranted = true).isReady)
        assertTrue(AiProviderConfig(mode = AiBackendMode.COMPANION_VERIFICATION_APP, companionPackageName = "com.focus.verifier", consentGranted = true).isReady)
        assertFalse(AiProviderConfig(mode = AiBackendMode.DISABLED, consentGranted = true).isReady)
    }

    @Test
    fun hardAlarmFsmHasExactlyTenStates() {
        assertEquals(10, HardAlarmState.entries.size)
    }
}
