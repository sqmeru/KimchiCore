package dev.kimchi64.kimchiCore.command.impl.money

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.CommandPermission
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.domain.money.MoneyService
import dev.kimchi64.kimchiCore.domain.money.toDollarString
import dev.kimchi64.kimchiCore.permission.Permission
import org.bukkit.Bukkit

@PlayerOnlyCommand
@CommandPermission(Permission.Admin.MoneyAddCommand::class)
class KimchiMoneyAddCommand(
    private val moneyService: MoneyService,
) : KimchiCommand {
    override val name = "add"
    override val description = "指定したプレイヤーの所持金にお金を追加します"

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow
        val amount =
            context.arg(1, "500").toULongOrNull()
                ?: return CommandResult.Failure.InvalidArgument("セットするお金は数値で指定してください")

        if (amount !in 1uL..<1000000uL) {
            return CommandResult.Failure.InvalidArgument("一度にセットできるお金は1以上1000000未満です")
        }

        val target = context.arg(2, player.name)
        val targetPlayer =
            Bukkit.getServer().getPlayer(target)
                ?: return CommandResult.Failure.ExecutionFailed("指定したプレイヤーは存在しません")

        val newMoney =
            moneyService.addBalance(targetPlayer, amount)
                ?: return CommandResult.Failure.ExecutionFailed("お金の追加に失敗しました")

        return CommandResult.Success("$target の所持金に ${amount.toDollarString()} を追加しました (現在の所持金: ${newMoney.toDollarString()})")
    }
}
