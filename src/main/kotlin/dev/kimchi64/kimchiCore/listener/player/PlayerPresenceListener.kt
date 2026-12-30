package dev.kimchi64.kimchiCore.listener.player

import dev.kimchi64.kimchiCore.component.actionbar.ActionBarManager
import dev.kimchi64.kimchiCore.component.actionbar.StatusActionBarProvider
import dev.kimchi64.kimchiCore.component.message.errorMessage
import dev.kimchi64.kimchiCore.component.message.infoMessage
import dev.kimchi64.kimchiCore.component.message.systemMessage
import dev.kimchi64.kimchiCore.config.ConfigManager
import dev.kimchi64.kimchiCore.domain.money.MoneyService
import dev.kimchi64.kimchiCore.gui.cache.PlayerHeadCacheManager
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.title.Title
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent

class PlayerPresenceListener(
    private val moneyService: MoneyService,
) : Listener {
    private val config = ConfigManager.get()

    private val statusActionBarProvider =
        StatusActionBarProvider { uuid ->
            moneyService.getBalance(uuid)
        }

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        val player = event.player

        moneyService.loadBalance(player.uniqueId)
        ActionBarManager.registerPersistentProvider(player, statusActionBarProvider)
        player.sendMessage("プレイヤーデータの読み込みが完了しました".infoMessage())

        if (!player.hasPlayedBefore()) {
            // TODO: チュートリアルの処理を入れる?
            event.joinMessage(Component.text("初参加の ${player.name} がログインしました! ようこそ!").color(NamedTextColor.LIGHT_PURPLE))
            player.sendMessage(Component.text(config.plugin.firstMotd.joinToString("\n"), NamedTextColor.LIGHT_PURPLE))
            moneyService.addBalance(player, config.plugin.tutorialDollar.toULong())
                ?: player.sendMessage("チュートリアルの際に付与される所持金が正しく入手できませんでした。運営に連絡してください".errorMessage())
            return
        }

        player.showTitle(
            Title.title(
                Component.text("Welcome to KimchiProjects!", NamedTextColor.LIGHT_PURPLE),
                Component.empty(),
            ),
        )

        player.sendMessage(Component.text(config.plugin.motd.joinToString("\n"), NamedTextColor.LIGHT_PURPLE))
        event.joinMessage("[Join] ${player.name} がログインしました".systemMessage())
    }

    @EventHandler
    fun onLeave(event: PlayerQuitEvent) {
        val player = event.player

        ActionBarManager.unregisterPersistentProvider(player)
        moneyService.clearCache(player.uniqueId)

        PlayerHeadCacheManager.invalidateCache(player.uniqueId)

        event.quitMessage("[Quit] ${player.name} がログアウトしました".systemMessage())
    }
}
