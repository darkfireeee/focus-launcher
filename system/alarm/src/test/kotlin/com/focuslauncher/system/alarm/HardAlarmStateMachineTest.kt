package com.focuslauncher.system.alarm

import com.focuslauncher.core.domain.model.HardAlarmState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.ArrayDeque

class HardAlarmStateMachineTest {

    @Test
    fun bfsVerificationConfirmsAll10StatesReachableAndZeroDeadlocks() {
        val t0 = 1_700_000_000_000L
        val end = t0 + 45 * 60_000L
        val nextStart = end + 15 * 60_000L

        val initial = HardAlarmFsmContext(state = HardAlarmState.SCHEDULED)
        val visited = HashSet<HardAlarmFsmContext>()
        val queue = ArrayDeque<HardAlarmFsmContext>()
        visited.add(initial)
        queue.add(initial)

        val events = listOf(
            HardAlarmEvent.PreWarningReached,
            HardAlarmEvent.StartEarlyFromPreWarning,
            HardAlarmEvent.TriggerAtT0(t0, end),
            HardAlarmEvent.SnoozeExpired(t0 + 6 * 60_000L, end),
            HardAlarmEvent.RingTimeout3Min,
            HardAlarmEvent.IncomingCallPreempted(t0 + 30_000L, end),
            HardAlarmEvent.RequestSnooze(t0 + 10_000L, 5, end, nextStart),
            HardAlarmEvent.SnoozePenaltyCompleted,
            HardAlarmEvent.StartTaskClicked(hasMission = true),
            HardAlarmEvent.StartTaskClicked(hasMission = false),
            HardAlarmEvent.MissionPassed,
            HardAlarmEvent.AbandonOrDeferFromMission,
            HardAlarmEvent.RescheduleFromDeferred,
            HardAlarmEvent.T5SilentCheckFailed(t0 + 5 * 60_000L, end, true, true, false),
            HardAlarmEvent.TaskEndReached,
            HardAlarmEvent.PowerOffDetectedPastEnd
        )

        val terminalStates = setOf(HardAlarmState.PROOF_PENDING, HardAlarmState.MISSED)

        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            var outgoingNonSelf = 0
            for (ev in events) {
                val next = HardAlarmStateMachine.reduce(cur, ev)
                if (next != cur) {
                    outgoingNonSelf++
                    if (visited.add(next)) queue.add(next)
                }
            }
            if (cur.state !in terminalStates) {
                assertTrue("Deadlock found at $cur", outgoingNonSelf > 0)
            }
        }

        val reachedStates = visited.map { it.state }.toSet()
        assertEquals(HardAlarmState.entries.toSet(), reachedStates)
    }

    @Test
    fun earlyStartCancelsT0DoubleFireAndBoundsT5ReRingToOnce() {
        val t0 = 1_700_000_000_000L
        val end = t0 + 45 * 60_000L

        var ctx = HardAlarmFsmContext()
        ctx = HardAlarmStateMachine.reduce(ctx, HardAlarmEvent.PreWarningReached)
        ctx = HardAlarmStateMachine.reduce(ctx, HardAlarmEvent.StartEarlyFromPreWarning)
        assertEquals(HardAlarmState.TASK_ACTIVE_LOCKED, ctx.state)
        assertTrue(ctx.t0CancelledByEarlyStart)

        // T=0 must NOT re-ring when already started early
        ctx = HardAlarmStateMachine.reduce(ctx, HardAlarmEvent.TriggerAtT0(t0, end))
        assertEquals(HardAlarmState.TASK_ACTIVE_LOCKED, ctx.state)

        // First T+5 check triggers max 1 re-ring
        ctx = HardAlarmStateMachine.reduce(
            ctx,
            HardAlarmEvent.T5SilentCheckFailed(t0 + 5 * 60_000L, end, true, true, false)
        )
        assertEquals(HardAlarmState.RINGING_FULLSCREEN, ctx.state)
        assertEquals(1, ctx.t5ReRingCount)

        // Resume task, second T+5 check must NOT re-ring again
        ctx = HardAlarmStateMachine.reduce(ctx, HardAlarmEvent.StartTaskClicked(hasMission = false))
        ctx = HardAlarmStateMachine.reduce(
            ctx,
            HardAlarmEvent.T5SilentCheckFailed(t0 + 10 * 60_000L, end, true, true, false)
        )
        assertEquals(HardAlarmState.TASK_ACTIVE_LOCKED, ctx.state)
        assertEquals(1, ctx.t5ReRingCount)
    }
}
