package dev.kimchi64.kimchiCore.domain.world

import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.World
import org.bukkit.block.Block
import kotlin.math.abs
import kotlin.math.floor

private const val PLATFORM_RADIUS = 1
private const val HEADROOM = 3
private const val PLAYER_HEIGHT = 1.8
private const val FLOOR_TOLERANCE = 0.01

/** Nether bedrock roof; standing on top of it must not count as safe. */
private const val NETHER_CEILING = 120

/**
 * 希望位置の周辺から安全に立てる場所を探す
 *
 * 見つからない場合は希望位置に足場を作る．[preferred] のリージョンのスレッドから呼び出す必要がある．
 *
 * @param preferred 希望するテレポート先
 * @return 安全なテレポート先
 */
fun findSafeLocation(preferred: Location): Location {
    val world = preferred.world
    val chunkX = preferred.blockX shr 4
    val chunkZ = preferred.blockZ shr 4

    // The search stays inside one chunk because neighbours may be unloaded or owned by another region.
    val columns =
        (0..<16)
            .flatMap { dx -> (0..<16).map { dz -> (chunkX shl 4) + dx to (chunkZ shl 4) + dz } }
            .sortedBy { (x, z) -> abs(x - preferred.blockX) + abs(z - preferred.blockZ) }

    val feet =
        columns.firstNotNullOfOrNull { (x, z) ->
            candidateHeights(world, x, z, preferred.blockY)
                .map { world.getBlockAt(x, it, z) }
                .firstOrNull { it.isSafeToStandIn() }
        } ?: buildPlatform(world, platformCenter(preferred))

    return Location(world, feet.x + 0.5, feet.y.toDouble(), feet.z + 0.5, preferred.yaw, preferred.pitch)
}

/**
 * 足場を作り，その上を空ける
 *
 * @return 足場の上に立つプレイヤーの足元のブロック
 */
fun buildPlatform(
    world: World,
    center: Location,
    radius: Int = PLATFORM_RADIUS,
): Block {
    val y = center.blockY.coerceIn(world.minHeight + 1, world.minHeight + world.logicalHeight - HEADROOM - 1)
    for (x in center.blockX - radius..center.blockX + radius) {
        for (z in center.blockZ - radius..center.blockZ + radius) {
            world.getBlockAt(x, y - 1, z).setType(Material.OBSIDIAN, false)
            for (dy in 0..<HEADROOM) world.getBlockAt(x, y + dy, z).setType(Material.AIR, false)
        }
    }
    return world.getBlockAt(center.blockX, y, center.blockZ)
}

/**
 * この位置に立っても，埋まる・落ちる・ダメージを受けることがないか
 *
 * 位置のリージョンのスレッドから呼び出す必要がある．
 */
fun Location.isSafeArrival(): Boolean {
    val feet = world.getBlockAt(blockX, blockY, blockZ)
    val height = y - blockY
    // Slabs, carpets and the like share the block with the player's feet, so isPassable alone would reject them.
    val floorTop = feet.collisionShape.boundingBoxes.maxOfOrNull { it.maxY } ?: 0.0
    val headBlocks = floor(height + PLAYER_HEIGHT).toInt()

    return !feet.isHarmful() &&
        floorTop <= height + FLOOR_TOLERANCE &&
        (floorTop > 0.0 || feet.getRelative(0, -1, 0).isGround()) &&
        (1..headBlocks).all { feet.getRelative(0, it, 0).isClear() }
}

private fun platformCenter(preferred: Location): Location {
    val world = preferred.world
    val surface = world.getHighestBlockYAt(preferred)
    // The end has columns without any block, where the surface would be the bottom of the world.
    if (world.hasCeiling() || surface < world.minHeight) return preferred
    // Above the sea; the preferred height may be in a cave below it.
    return preferred.clone().apply { y = surface + 1.0 }
}

private fun candidateHeights(
    world: World,
    x: Int,
    z: Int,
    preferredY: Int,
): List<Int> =
    // Not World#getEnvironment: it is CUSTOM for every datapack dimension.
    if (world.hasCeiling()) {
        (world.minHeight + 1..<NETHER_CEILING).sortedBy { abs(it - preferredY) }
    } else {
        listOf(world.getHighestBlockYAt(x, z) + 1)
    }

private fun Block.isSafeToStandIn(): Boolean = isClear() && getRelative(0, 1, 0).isClear() && getRelative(0, -1, 0).isGround()

private fun Block.isGround(): Boolean = isSolid && type != Material.MAGMA_BLOCK && type != Material.CACTUS

private fun Block.isClear(): Boolean = isPassable && !isHarmful()

private fun Block.isHarmful(): Boolean = isLiquid || type == Material.FIRE || type == Material.SOUL_FIRE
