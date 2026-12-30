package dev.kimchi64.kimchiCore.command.impl.teleport

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.domain.money.MoneyService
import dev.kimchi64.kimchiCore.domain.teleport.TeleportRequestManager
import dev.kimchi64.kimchiCore.domain.teleport.TeleportService
import dev.kimchi64.kimchiCore.gui.impl.teleport.TeleportConfirmGui
import dev.kimchi64.kimchiCore.gui.impl.teleport.TeleportRequestSelectGui

@PlayerOnlyCommand
class KimchiTpaCommand(
    private val requestManager: TeleportRequestManager,
    private val teleportService: TeleportService,
    private val moneyService: MoneyService,
) : KimchiCommand {
    override val name = "tpa"
    override val description = "テレポートリクエストを承認します"

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow
        val requests = requestManager.getRequestsFor(player.uniqueId)

        if (requests.isEmpty()) {
            return CommandResult.Failure.Custom("承認待ちのテレポートリクエストがありません")
        }

        if (requests.size == 1) {
            val request = requests.first()
            TeleportConfirmGui(requestManager, teleportService, moneyService, request).open(player)
        } else {
            TeleportRequestSelectGui(requestManager, teleportService, moneyService, requests).open(player)
        }

        return CommandResult.Silent
    }
}
