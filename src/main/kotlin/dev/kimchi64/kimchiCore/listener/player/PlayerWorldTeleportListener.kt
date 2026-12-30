package dev.kimchi64.kimchiCore.listener.player

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent
import dev.kimchi64.kimchiCore.config.ConfigManager
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.title.Title
import org.bukkit.NamespacedKey
import org.bukkit.World
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerQuitEvent
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class PlayerWorldTeleportListener : Listener {
    private val config = ConfigManager.get()

    // PlayerChangedWorldEvent is never fired on Folia, so the change is detected from entity adds instead.
    private val lastWorlds = ConcurrentHashMap<UUID, NamespacedKey>()

    @EventHandler
    fun onAddToWorld(event: EntityAddToWorldEvent) {
        val player = event.entity as? Player ?: return
        val previous = lastWorlds.put(player.uniqueId, event.world.key)
        if (previous == null || previous == event.world.key) return

        showWorldTitle(player, event.world)
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        lastWorlds.remove(event.player.uniqueId)
    }

    private fun showWorldTitle(
        player: Player,
        world: World,
    ) {
        val confinedWorld = config.world

        val titleItem: Triple<String, String, NamedTextColor> =
            when (world.name) {
                confinedWorld.life.name -> {
                    Triple("生活ワールド", "家を建てたり，町を作ったりできる生活型コンテンツ", NamedTextColor.AQUA)
                }

                else -> {
                    Triple("資源ワールド", "生活のために必要な資源を確保できる生活型コンテンツ", NamedTextColor.GREEN)
                }
            }

        player.showTitle(
            Title.title(
                Component.text(titleItem.first, titleItem.third),
                Component.text(titleItem.second),
            ),
        )
    }
}
