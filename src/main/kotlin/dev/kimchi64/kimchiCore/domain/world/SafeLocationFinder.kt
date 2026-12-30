package dev.kimchi64.kimchiCore.domain.world

import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.World
import org.bukkit.block.Block
import kotlin.math.abs

private const val PLATFORM_RADIUS = 1
private const val HEADROOM = 3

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

private fun platformCenter(preferred: Location): Location =
    if (preferred.world.hasCeiling()) {
        preferred
    } else {
        // Above the sea; the preferred height may be in a cave below it.
        preferred.clone().apply { y = world.getHighestBlockYAt(preferred) + 1.0 }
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

private fun Block.isSafeToStandIn(): Boolean {
    val ground = getRelative(0, -1, 0)
    return isClear() &&
        getRelative(0, 1, 0).isClear() &&
        ground.isSolid &&
        ground.type != Material.MAGMA_BLOCK &&
        ground.type != Material.CACTUS
}

private fun Block.isClear(): Boolean = isPassable && !isLiquid && type != Material.FIRE && type != Material.SOUL_FIRE
