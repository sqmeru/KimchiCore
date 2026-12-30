package dev.kimchi64.kimchiCore.command.impl

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.component.message.systemMessage
import dev.kimchi64.kimchiCore.domain.money.MoneyService
import dev.kimchi64.kimchiCore.domain.money.toDollarString

@PlayerOnlyCommand
class KimchiPayCommand(
    private val moneyService: MoneyService,
) : KimchiCommand {
    override val name = "pay"
    override val description = "指定したプレイヤーにお金を支払います。"

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow
        val target =
            context.args.getOrNull(0)
                ?: return CommandResult.Failure.InvalidArgument("送金するプレイヤーを指定してください")

        if (player.name == target) {
            return CommandResult.Failure.InvalidArgument("自分自身には送金できません")
        }

        val targetPlayer =
            player.server.getPlayer(target)
                ?: return CommandResult.Failure.InvalidArgument("指定したプレイヤーは存在しません")

        val amountArgs =
            context.args.getOrNull(1)
                ?: return CommandResult.Failure.InvalidArgument("送金額を指定してください")

        val amount =
            amountArgs.toULongOrNull()
                ?: return CommandResult.Failure.InvalidArgument("送金額は数値で指定してください")

        if (amount <= 0u) {
            return CommandResult.Failure.InvalidArgument("送金額は0以上で指定してください")
        }

        val result =
            moneyService.transferBalance(player, targetPlayer, amount)
                ?: return CommandResult.Failure.ExecutionFailed("送金処理に失敗しました。送金する金額が手元にあるか確認してください")

        targetPlayer.sendMessage(
            "${player.name} から ${amount.toDollarString()} が送金されました (現在の所持金: ${result.second.toDollarString()})".systemMessage(),
        )
        return CommandResult.Success("${targetPlayer.name} に ${amount.toDollarString()} を送金しました (現在の所持金: ${result.first.toDollarString()})")
    }
}
