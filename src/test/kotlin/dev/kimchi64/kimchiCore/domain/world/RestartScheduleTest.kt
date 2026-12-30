package dev.kimchi64.kimchiCore.domain.world

import dev.kimchi64.kimchiCore.config.model.ResetConfig
import dev.kimchi64.kimchiCore.config.model.RestartConfig
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 2027-01-04 is a Monday. */
class RestartScheduleTest {
    private val monday4am = LocalDateTime.of(2027, 1, 4, 4, 0)
    private val lastWeek = monday4am.minusWeeks(1)

    private fun schedule(
        restart: RestartConfig = RestartConfig(),
        reset: ResetConfig = ResetConfig(),
    ) = RestartSchedule(restart, reset)

    @Test
    fun `before the restart time the next restart is today`() {
        val now = LocalDateTime.of(2027, 1, 6, 3, 59)
        assertEquals(PlannedStop(now.withHour(4).withMinute(0), false), schedule().next(now, monday4am))
    }

    @Test
    fun `at the restart time the next restart is tomorrow`() {
        assertEquals(PlannedStop(monday4am.plusDays(1), false), schedule().next(monday4am, monday4am))
    }

    @Test
    fun `the monday restart resets the resource world`() {
        assertEquals(PlannedStop(monday4am, true), schedule().next(monday4am.minusHours(1), lastWeek))
    }

    @Test
    fun `the sunday restart does not reset the resource world`() {
        val saturday = monday4am.minusDays(2)
        assertEquals(PlannedStop(monday4am.minusDays(1), false), schedule().next(saturday, lastWeek))
    }

    @Test
    fun `a reset missed while the server was down happens at the next restart`() {
        val tuesdayNoon = monday4am.plusDays(1).withHour(12)
        assertEquals(PlannedStop(monday4am.plusDays(2), true), schedule().next(tuesdayNoon, lastWeek))
    }

    @Test
    fun `a reset later than the restart time waits for the following restart`() {
        val reset = ResetConfig(time = LocalTime.of(5, 0))
        assertEquals(false, schedule(reset = reset).next(monday4am.minusHours(1), lastWeek.withHour(5))?.withReset)
        assertEquals(true, schedule(reset = reset).next(monday4am, lastWeek.withHour(5))?.withReset)
    }

    @Test
    fun `without daily restarts the server stops only for the weekly reset`() {
        val schedule = schedule(restart = RestartConfig(enabled = false))
        assertEquals(PlannedStop(monday4am, true), schedule.next(monday4am.minusDays(3), lastWeek))
        assertEquals(PlannedStop(monday4am.plusWeeks(1), true), schedule.next(monday4am, monday4am))
    }

    @Test
    fun `a disabled reset never happens`() {
        val schedule = schedule(reset = ResetConfig(enabled = false))
        assertEquals(PlannedStop(monday4am, false), schedule.next(monday4am.minusHours(1), lastWeek))
    }

    @Test
    fun `nothing is planned when both are disabled`() {
        val schedule = schedule(RestartConfig(enabled = false), ResetConfig(enabled = false))
        assertNull(schedule.next(monday4am, lastWeek))
    }
}
