package dev.kimchi64.kimchiCore.command.impl.teleport

import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.domain.teleport.TeleportResult
import dev.kimchi64.kimchiCore.domain.teleport.TeleportService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.entity.Player
import java.util.concurrent.CompletableFuture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class KimchiXtpCommandTest {
    private val world =
        mockk<World> {
            every { minHeight } returns -64
            every { maxHeight } returns 320
            every { worldBorder.isInside(any()) } answers { firstArg<Location>().x < 1000 }
        }
    private val player =
        mockk<Player>(relaxed = true) {
            every { world } returns this@KimchiXtpCommandTest.world
            every { location } returns Location(this@KimchiXtpCommandTest.world, 0.0, 64.0, 0.0, 90f, 10f)
        }
    private val teleportService =
        mockk<TeleportService> {
            every { executeTeleport(any(), any(), any()) } returns CompletableFuture.completedFuture(TeleportResult.Success(0uL))
        }
    private val command = KimchiXtpCommand(teleportService, 500uL)

    private fun run(vararg args: String): CommandResult =
        command.execute(KimchiCommandContext(mockk { every { sender } returns player }, arrayOf(*args)))

    @Test
    fun `teleports within the current world for the configured price`() {
        assertEquals(CommandResult.Silent, run("100", "-20.5", "-300"))
        verify { teleportService.executeTeleport(player, Location(world, 100.0, -20.5, -300.0, 90f, 10f), 500uL) }
    }

    @Test
    fun `rejects input that is not three finite numbers`() {
        listOf(
            arrayOf("1", "2"),
            arrayOf("1", "2", "3", "4"),
            arrayOf("a", "64", "0"),
            arrayOf("NaN", "64", "0"),
            arrayOf("Infinity", "64", "0"),
        ).forEach { assertIs<CommandResult.Failure.InvalidArgument>(run(*it)) }
        verify(exactly = 0) { teleportService.executeTeleport(any(), any(), any()) }
    }

    @Test
    fun `rejects heights outside the world`() {
        assertIs<CommandResult.Failure>(run("0", "-65", "0"))
        assertIs<CommandResult.Failure>(run("0", "320", "0"))
        verify(exactly = 0) { teleportService.executeTeleport(any(), any(), any()) }
    }

    @Test
    fun `rejects destinations beyond the world border`() {
        assertIs<CommandResult.Failure.Custom>(run("1000", "64", "0"))
        verify(exactly = 0) { teleportService.executeTeleport(any(), any(), any()) }
    }
}
