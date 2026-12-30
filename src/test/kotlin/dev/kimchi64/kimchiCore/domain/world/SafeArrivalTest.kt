package dev.kimchi64.kimchiCore.domain.world

import io.mockk.every
import io.mockk.mockk
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.World
import org.bukkit.block.Block
import org.bukkit.util.BoundingBox
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SafeArrivalTest {
    @Test
    fun `a spot on solid ground with headroom is safe`() {
        assertTrue(arrival(64.0, 63 to stone()).isSafeArrival())
    }

    @Test
    fun `a spot on a slab is safe`() {
        assertTrue(arrival(64.5, 64 to solid(Material.STONE_SLAB, top = 0.5)).isSafeArrival())
    }

    @Test
    fun `a slab needs headroom for the raised player`() {
        assertFalse(arrival(64.5, 64 to solid(Material.STONE_SLAB, top = 0.5), 66 to stone()).isSafeArrival())
    }

    @Test
    fun `a spot inside the new terrain is not safe`() {
        assertFalse(arrival(64.0, 63 to stone(), 64 to stone(), 65 to stone()).isSafeArrival())
    }

    @Test
    fun `a spot where only the head is buried is not safe`() {
        assertFalse(arrival(64.0, 63 to stone(), 65 to stone()).isSafeArrival())
    }

    @Test
    fun `a spot in midair is not safe`() {
        assertFalse(arrival(64.0).isSafeArrival())
    }

    @Test
    fun `a spot in a liquid or on magma is not safe`() {
        assertFalse(arrival(64.0, 63 to stone(), 64 to liquid()).isSafeArrival())
        assertFalse(arrival(64.0, 63 to solid(Material.MAGMA_BLOCK)).isSafeArrival())
    }

    private data class Kind(
        val material: Material,
        val top: Double,
        val liquid: Boolean = false,
    )

    private fun stone() = solid(Material.STONE)

    private fun solid(
        material: Material,
        top: Double = 1.0,
    ) = Kind(material, top)

    private fun liquid() = Kind(Material.WATER, 0.0, liquid = true)

    private fun arrival(
        y: Double,
        vararg blocks: Pair<Int, Kind>,
    ): Location {
        val kinds = blocks.toMap()
        val world = mockk<World>()
        every { world.getBlockAt(any<Int>(), any<Int>(), any<Int>()) } answers { block(kinds, secondArg()) }
        return Location(world, 0.5, y, 0.5)
    }

    private fun block(
        kinds: Map<Int, Kind>,
        y: Int,
    ): Block {
        val kind = kinds[y] ?: Kind(Material.AIR, 0.0)
        return mockk {
            every { type } returns kind.material
            every { isSolid } returns (kind.top > 0)
            every { isPassable } returns (kind.top == 0.0)
            every { isLiquid } returns kind.liquid
            every { collisionShape.boundingBoxes } returns
                if (kind.top > 0) listOf(BoundingBox(0.0, 0.0, 0.0, 1.0, kind.top, 1.0)) else emptyList()
            every { getRelative(0, any(), 0) } answers { block(kinds, y + secondArg<Int>()) }
        }
    }
}
