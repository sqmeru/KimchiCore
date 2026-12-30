package dev.kimchi64.kimchiCore.command.impl.teleport

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.command.register.SuggestionContext
import dev.kimchi64.kimchiCore.component.message.infoMessage
import dev.kimchi64.kimchiCore.component.message.systemMessage
import dev.kimchi64.kimchiCore.domain.money.MoneyService
import dev.kimchi64.kimchiCore.domain.money.toDollarString
import dev.kimchi64.kimchiCore.domain.teleport.TeleportCostCalculator
import dev.kimchi64.kimchiCore.domain.teleport.TeleportRequest
import dev.kimchi64.kimchiCore.domain.teleport.TeleportRequestManager
import org.bukkit.Bukkit

@PlayerOnlyCommand
class KimchiTppCommand(
    private val requestManager: TeleportRequestManager,
    private val costCalculator: TeleportCostCalculator,
    private val moneyService: MoneyService,
) : KimchiCommand {
    override val name = "tpp"
    override val description = "プレイヤーへのテレポートリクエストを送信します"

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow

        val targetName =
            context.args.getOrNull(0)
                ?: return CommandResult.Failure.InvalidArgument("/tpp <プレイヤー名>")

        val target =
            player.server.getPlayer(targetName)
                ?: return CommandResult.Failure.Custom("プレイヤー '$targetName' が見つかりません")

        if (target.uniqueId == player.uniqueId) {
            return CommandResult.Failure.Custom("自分自身にはテレポートリクエストを送れません")
        }

        val cost = costCalculator.calculateCost(player.location, target.location)
        val balance = moneyService.getBalance(player.uniqueId)
        if (balance < cost) {
            return CommandResult.Failure.Custom(
                "所持金が足りません (所持金: ${balance.toDollarString()} / 必要: ${cost.toDollarString()})",
            )
        }

        val request =
            TeleportRequest(
                requesterId = player.uniqueId,
                requesterName = player.name,
                targetId = target.uniqueId,
                requesterLocation = player.location,
                cost = cost,
            )

        requestManager.addRequest(request)

        target.sendMessage("${player.name} からテレポートリクエストが届きました (料金: ${cost.toDollarString()})".systemMessage())
        target.sendMessage("/tpa で承認、/tpc で却下できます".infoMessage())

        return CommandResult.Success("${target.name} にテレポートリクエストを送信しました (料金: ${cost.toDollarString()})")
    }

    override fun suggest(context: SuggestionContext): List<String> =
        when (context.args.size) {
            1 ->
                Bukkit
                    .getOnlinePlayers()
                    .filter { it.uniqueId != context.player?.uniqueId }
                    .map { it.name }
                    .filter { it.lowercase().startsWith(context.currentArg.lowercase()) }
            else -> emptyList()
        }
}
