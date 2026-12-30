package dev.kimchi64.kimchiCore.command.impl.warp

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.impl.warp.admin.KimchiWarpAddCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.command.register.SuggestionContext
import dev.kimchi64.kimchiCore.config.model.TeleportConfig
import dev.kimchi64.kimchiCore.database.repository.WarpPointRepository
import dev.kimchi64.kimchiCore.domain.money.MoneyService
import dev.kimchi64.kimchiCore.domain.teleport.TeleportCostCalculator
import dev.kimchi64.kimchiCore.domain.teleport.TeleportService

@PlayerOnlyCommand
class KimchiWarpCommand(
    warpPointRepository: WarpPointRepository,
    teleportService: TeleportService,
    costCalculator: TeleportCostCalculator,
    moneyService: MoneyService,
    config: TeleportConfig,
) : KimchiCommand {
    override val name = "warp"
    override val description = "ワープポイントを管理します"

    override val subcommands: List<KimchiCommand> =
        listOf(
            KimchiWarpCreateCommand(warpPointRepository, config),
            KimchiWarpGoCommand(warpPointRepository, teleportService, costCalculator, moneyService),
            KimchiWarpDeleteCommand(warpPointRepository),
            KimchiWarpListCommand(warpPointRepository, teleportService, costCalculator, moneyService, config),
            KimchiWarpAddCommand(warpPointRepository),
        )

    override fun execute(context: KimchiCommandContext): CommandResult =
        CommandResult.Failure.InvalidArgument("/warp <create|go|delete|list|add>")

    override fun suggest(context: SuggestionContext): List<String> =
        context.filterStartsWith(listOf("create", "go", "delete", "list", "add"))
}
