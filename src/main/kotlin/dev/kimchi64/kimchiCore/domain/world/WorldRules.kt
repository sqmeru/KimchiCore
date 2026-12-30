package dev.kimchi64.kimchiCore.domain.world

import dev.kimchi64.kimchiCore.config.model.WorldConfig
import org.bukkit.GameRules
import org.bukkit.plugin.Plugin

/**
 * 設定ファイルのワールドルールを適用する
 */
fun applyWorldRules(
    plugin: Plugin,
    config: WorldConfig,
    resourceWorldService: ResourceWorldService,
) {
    // Deferred to the first tick: the plugin loads at STARTUP, before any world exists.
    plugin.server.globalRegionScheduler.execute(plugin) {
        plugin.server.worlds.forEach { it.setGameRule(GameRules.KEEP_INVENTORY, config.keepInventory) }

        resourceWorldService.worldOf(WorldDestination.RESOURCE)?.let { world ->
            world.setGameRule(GameRules.PVP, config.resourcePvp)
            if (config.resourceBorderRadius > 0) {
                world.worldBorder.center = world.spawnLocation
                world.worldBorder.size = config.resourceBorderRadius * 2.0
            }
        }

        WorldDestination.entries
            .filter { resourceWorldService.worldOf(it) == null }
            .forEach { plugin.logger.warning("World for '${it.id}' is not loaded. Check the world settings and the shigen datapack.") }
    }
}
