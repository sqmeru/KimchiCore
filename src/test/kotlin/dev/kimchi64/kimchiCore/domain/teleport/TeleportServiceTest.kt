package dev.kimchi64.kimchiCore.domain.teleport

import dev.kimchi64.kimchiCore.domain.money.MoneyService
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import org.bukkit.Location
import org.bukkit.entity.Entity
import org.bukkit.entity.Player
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.logging.Logger
import kotlin.test.Test
import kotlin.test.assertEquals

class TeleportServiceTest {
    private val moneyService = mockk<MoneyService>()
    private val destination = mockk<Location>()
    private val player =
        mockk<Player> {
            every { uniqueId } returns UUID.randomUUID()
            every { name } returns "tester"
            every { server.isOwnedByCurrentRegion(any<Entity>()) } returns true
            every { fallDistance = any() } just runs
        }
    private val service = TeleportService(moneyService, Logger.getAnonymousLogger().apply { useParentHandlers = false })

    @Test
    fun `a successful paid teleport charges once and is not refunded`() {
        every { moneyService.getBalance(any()) } returnsMany listOf(1000uL, 500uL)
        every { moneyService.subtractBalance(player, 500uL) } returns 500uL
        every { player.teleportAsync(destination) } returns CompletableFuture.completedFuture(true)

        assertEquals(TeleportResult.Success(500uL), service.executeTeleport(player, destination, 500uL).join())
        verify(exactly = 0) { moneyService.addBalance(any(), any()) }
    }

    @Test
    fun `a rejected teleport is refunded`() {
        every { moneyService.getBalance(any()) } returns 1000uL
        every { moneyService.subtractBalance(player, 500uL) } returns 500uL
        every { moneyService.addBalance(player, 500uL) } returns 1000uL
        every { player.teleportAsync(destination) } returns CompletableFuture.completedFuture(false)

        assertEquals(TeleportResult.TeleportFailed, service.executeTeleport(player, destination, 500uL).join())
        verify(exactly = 1) { moneyService.addBalance(player, 500uL) }
    }

    @Test
    fun `a teleport that throws is refunded`() {
        every { moneyService.getBalance(any()) } returns 1000uL
        every { moneyService.subtractBalance(player, 500uL) } returns 500uL
        every { moneyService.addBalance(player, 500uL) } returns 1000uL
        every { player.teleportAsync(destination) } returns CompletableFuture.failedFuture(IllegalStateException("boom"))

        assertEquals(TeleportResult.TeleportFailed, service.executeTeleport(player, destination, 500uL).join())
        verify(exactly = 1) { moneyService.addBalance(player, 500uL) }
    }

    @Test
    fun `an unaffordable teleport neither charges nor moves the player`() {
        every { moneyService.getBalance(any()) } returns 499uL

        assertEquals(
            TeleportResult.InsufficientBalance(499uL, 500uL),
            service.executeTeleport(player, destination, 500uL).join(),
        )
        verify(exactly = 0) { player.teleportAsync(any<Location>()) }
    }

    @Test
    fun `a free teleport never touches the balance`() {
        every { moneyService.getBalance(any()) } returns 0uL
        every { player.teleportAsync(destination) } returns CompletableFuture.completedFuture(true)

        assertEquals(TeleportResult.Success(0uL), service.executeTeleport(player, destination).join())
        verify(exactly = 0) { moneyService.subtractBalance(any(), any()) }
    }

    @Test
    fun `a teleported player does not take damage for the fall before the teleport`() {
        every { moneyService.getBalance(any()) } returns 0uL
        every { player.teleportAsync(destination) } returns CompletableFuture.completedFuture(true)

        service.executeTeleport(player, destination).join()

        verify(exactly = 1) { player.fallDistance = 0f }
    }
}
