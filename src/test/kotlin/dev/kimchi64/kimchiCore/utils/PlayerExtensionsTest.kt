package dev.kimchi64.kimchiCore.utils

import io.mockk.every
import io.mockk.mockk
import org.bukkit.Statistic
import org.bukkit.entity.Player
import kotlin.test.Test
import kotlin.test.assertEquals

class PlayerExtensionsTest {
    @Test
    fun `the play time is the time spent on the server`() {
        val ticks = (26 * 3600 + 3 * 60 + 4) * 20
        val player = mockk<Player> { every { getStatistic(Statistic.PLAY_ONE_MINUTE) } returns ticks }

        assertEquals("26時間03分04秒", player.getFormattedPlayTime())
    }
}
