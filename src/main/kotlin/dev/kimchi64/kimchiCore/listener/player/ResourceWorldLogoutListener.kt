package dev.kimchi64.kimchiCore.listener.player

import dev.kimchi64.kimchiCore.domain.world.ResourceWorldService
import org.bukkit.NamespacedKey
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin

/**
 * 資源ワールドでログアウトしたプレイヤーを，リセット後の再参加時にスポーン地点へ戻す
 */
class ResourceWorldLogoutListener(
    private val plugin: Plugin,
    private val resourceWorldService: ResourceWorldService,
) : Listener {
    private val loggedOutInResourceWorld = NamespacedKey(plugin, "logged_out_in_resource_world")

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        val player = event.player
        if (player.world in resourceWorldService.loadedResourceWorlds()) {
            player.persistentDataContainer.set(loggedOutInResourceWorld, PersistentDataType.BOOLEAN, true)
        }
    }

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        val player = event.player
        if (!player.persistentDataContainer.has(loggedOutInResourceWorld)) return
        player.persistentDataContainer.remove(loggedOutInResourceWorld)

        // The server puts players of a deleted world into the life world at their old coordinates.
        if (player.world !in resourceWorldService.loadedResourceWorlds()) {
            // Not from the event itself: teleporting a player who is still being added crashes the region.
            player.scheduler.run(plugin, { resourceWorldService.teleportToSpawn(player) }, null)
        }
    }
}
