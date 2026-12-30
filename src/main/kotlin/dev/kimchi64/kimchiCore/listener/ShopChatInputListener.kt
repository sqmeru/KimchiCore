package dev.kimchi64.kimchiCore.listener

import dev.kimchi64.kimchiCore.component.message.errorMessage
import dev.kimchi64.kimchiCore.component.message.infoMessage
import dev.kimchi64.kimchiCore.domain.money.MoneyService
import dev.kimchi64.kimchiCore.domain.shop.ShopItemRegistry
import dev.kimchi64.kimchiCore.gui.impl.shop.ShopMainGui
import dev.kimchi64.kimchiCore.gui.impl.shop.ShopSearchGui
import dev.kimchi64.kimchiCore.gui.impl.shop.ShopSearchManager
import io.papermc.paper.event.player.AsyncChatEvent
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.plugin.Plugin

/**
 * ショップ検索のチャット入力を受け取るリスナー
 */
class ShopChatInputListener(
    private val plugin: Plugin,
    private val moneyService: MoneyService,
    private val shopMainGui: ShopMainGui,
) : Listener {
    @EventHandler(priority = EventPriority.LOW)
    fun onChat(event: AsyncChatEvent) {
        val player = event.player

        if (!ShopSearchManager.isAwaiting(player)) return

        event.isCancelled = true
        ShopSearchManager.stopAwaiting(player)

        val message = PlainTextComponentSerializer.plainText().serialize(event.message())

        if (message.equals("cancel", ignoreCase = true)) {
            player.sendMessage("検索をキャンセルしました".infoMessage())
            player.scheduler.run(
                plugin,
                {
                    shopMainGui.open(player)
                },
                null,
            )
            return
        }

        val results = ShopItemRegistry.search(message)

        player.scheduler.run(
            plugin,
            {
                if (results.isEmpty()) {
                    player.sendMessage("'$message' に一致するアイテムが見つかりませんでした".errorMessage())
                    shopMainGui.open(player)
                } else {
                    ShopSearchGui(moneyService, message, results, shopMainGui).open(player)
                }
            },
            null,
        )
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        ShopSearchManager.cleanup(event.player.uniqueId)
    }
}
