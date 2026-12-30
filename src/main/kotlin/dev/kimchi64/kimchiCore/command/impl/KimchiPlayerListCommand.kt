package dev.kimchi64.kimchiCore.command.impl

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.gui.getCachedPlayerHead
import dev.kimchi64.kimchiCore.gui.template.showPaginatedGui
import dev.kimchi64.kimchiCore.gui.toCommandResult

@PlayerOnlyCommand
class KimchiPlayerListCommand : KimchiCommand {
    override val name = "playerlist"
    override val description = "サーバーに接続しているプレイヤーの一覧を表示します"
    override val aliases = listOf("list", "plist", "players")

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow
        // TODO: Should OP players be excluded from the list?

        val onlinePlayers =
            player.server.onlinePlayers.toList()
        val maxPlayers = player.server.maxPlayers

        return player
            .showPaginatedGui {
                title = "プレイヤー一覧 - ${onlinePlayers.size}/${maxPlayers}人"
                itemsPerPage = 10

                items(onlinePlayers)

                render { player ->
                    player.getCachedPlayerHead {
                        displayName = player.name
                        lore {
                            +""
                            +"§8UUID: §7${player.uniqueId}"
                            +"§8Ping値: §7${player.ping}ms"
                            +"§8現在地: §7${player.world.name}"
                        }
                    }
                }
            }.toCommandResult("現在 ${onlinePlayers.size} 人がオンラインです (最大 $maxPlayers 人)")
    }
}
