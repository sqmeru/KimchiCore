package dev.kimchi64.kimchiCore.command.impl.money

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.CommandPermission
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.command.register.SuggestionContext
import dev.kimchi64.kimchiCore.domain.money.MoneyService
import dev.kimchi64.kimchiCore.permission.Permission
import org.bukkit.Bukkit

@PlayerOnlyCommand
@CommandPermission(Permission.Admin.MoneyCommand::class)
class KimchiMoneyCommand(
    moneyService: MoneyService,
) : KimchiCommand {
    override val name = "money"
    override val description = "所持金を管理します"
    override val aliases = listOf("dollar")

    override val subcommands: List<KimchiCommand> =
        listOf(
            KimchiMoneyAddCommand(moneyService),
            KimchiMoneyReduceCommand(moneyService),
            KimchiMoneySetCommand(moneyService),
        )

    override fun execute(context: KimchiCommandContext): CommandResult =
        CommandResult.Failure.InvalidArgument("/money <set/add/reduce> <金額> [プレイヤー]")

    override fun suggest(context: SuggestionContext): List<String> =
        when (context.args.size) {
            1 -> context.filterStartsWith(listOf("set", "add", "reduce"))
            2 -> {
                return listOf("100", "200", "300", "400", "500")
            }
            3 -> {
                return Bukkit.getOnlinePlayers().map { it.name }
            }
            else -> emptyList()
        }
}
