package com.focuslauncher.core.control

import com.focuslauncher.core.domain.model.FocusPriority
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ControlPlaneContractTest {

    @Test
    fun emergencySafeAccessRestoresFreeTimePriority() = runTest {
        val plane = InProcessFocusControlPlane()
        plane.setFocusPriority(FocusPriority.P1_DEEP_FOCUS)
        assertEquals(FocusPriority.P1_DEEP_FOCUS, plane.activePriority.value)

        plane.triggerEmergencySafeAccess("low_battery_lt_10")
        assertEquals(FocusPriority.P4_FREE_TIME, plane.activePriority.value)
    }
}
