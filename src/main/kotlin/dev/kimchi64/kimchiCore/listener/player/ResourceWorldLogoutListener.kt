package dev.kimchi64.kimchiCore.listener.player

import dev.kimchi64.kimchiCore.domain.world.ResourceWorldService
import org.bukkit.NamespacedKey
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin
import java.time.LocalDateTime

/**
 * 資源ワールドでログアウトしたプレイヤーを，リセット後の再参加時にスポーン地点へ戻す
 *
 * @property lastReset サーバーの起動時点で，最後に資源ワールドをリセットした日時
 */
class ResourceWorldLogoutListener(
    private val plugin: Plugin,
    private val resourceWorldService: ResourceWorldService,
    private val lastReset: LocalDateTime,
) : Listener {
    private val loggedOutInResourceWorld = NamespacedKey(plugin, "logged_out_in_resource_world")

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        val player = event.player
        if (player.world in resourceWorldService.loadedResourceWorlds()) {
            player.persistentDataContainer.set(loggedOutInResourceWorld, PersistentDataType.STRING, lastReset.toString())
        }
    }

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        val player = event.player
        val resetAtLogout = player.persistentDataContainer.get(loggedOutInResourceWorld, PersistentDataType.STRING) ?: return
        player.persistentDataContainer.remove(loggedOutInResourceWorld)

        // Their old coordinates may be inside the new terrain, or in the life world if the world itself was deleted.
        if (resetAtLogout != lastReset.toString() || player.world !in resourceWorldService.loadedResourceWorlds()) {
            // Not from the event itself: teleporting a player who is still being added crashes the region.
            player.scheduler.run(plugin, { resourceWorldService.teleportToSpawn(player) }, null)
        }
    }
}
