package dev.kimchi64.kimchiCore.command.impl

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.component.message.systemMessage
import dev.kimchi64.kimchiCore.config.ConfigManager
import dev.kimchi64.kimchiCore.gui.result.ConfirmationResult
import dev.kimchi64.kimchiCore.gui.template.showConfirmation
import dev.kimchi64.kimchiCore.gui.toCommandResult
import org.bukkit.Material

@PlayerOnlyCommand
class KimchiLogoutCommand : KimchiCommand {
    private val config = ConfigManager.get()

    override val name = "logout"
    override val description = "サーバーからログアウトします"

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow

        if (player.isFlying) {
            return CommandResult.Failure.ExecutionFailed("飛行中はログアウトできません")
        }

        return player
            .showConfirmation {
                title = "ログアウト確認"
                message = "サーバーからログアウトします。よろしいですか？"
                confirmText = "ログアウトする"
                confirmMaterial = Material.DARK_OAK_DOOR
                denyText = "キャンセル"
                denyMaterial = Material.BARRIER

                onResult { result ->
                    when (result) {
                        ConfirmationResult.Confirmed -> player.kick("コマンドによりログアウトしました".systemMessage())
                        ConfirmationResult.Denied -> player.sendMessage("ログアウトをキャンセルしました".systemMessage())
                        else -> player.closeInventory()
                    }
                }
            }.toCommandResult()
    }
}
