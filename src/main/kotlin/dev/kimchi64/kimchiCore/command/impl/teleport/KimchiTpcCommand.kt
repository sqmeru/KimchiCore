package dev.kimchi64.kimchiCore.command.impl.teleport

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.component.message.errorMessage
import dev.kimchi64.kimchiCore.domain.teleport.TeleportRequestManager

@PlayerOnlyCommand
class KimchiTpcCommand(
    private val requestManager: TeleportRequestManager,
) : KimchiCommand {
    override val name = "tpc"
    override val description = "テレポートリクエストを却下します"

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow
        val requests = requestManager.getRequestsFor(player.uniqueId)

        if (requests.isEmpty()) {
            return CommandResult.Failure.Custom("却下できるテレポートリクエストがありません")
        }

        requests.forEach { request ->
            val requester = player.server.getPlayer(request.requesterId)
            requester?.sendMessage("${player.name} がテレポートリクエストを却下しました".errorMessage())
        }

        requestManager.clearRequestsFor(player.uniqueId)

        return CommandResult.Success("${requests.size}件のテレポートリクエストを却下しました")
    }
}
