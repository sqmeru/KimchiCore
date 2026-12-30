package dev.kimchi64.kimchiCore.command.impl.warp

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.config.model.TeleportConfig
import dev.kimchi64.kimchiCore.database.repository.WarpPointRepository
import dev.kimchi64.kimchiCore.domain.money.MoneyService
import dev.kimchi64.kimchiCore.domain.teleport.TeleportCostCalculator
import dev.kimchi64.kimchiCore.domain.teleport.TeleportService
import dev.kimchi64.kimchiCore.gui.impl.teleport.WarpPointListGui

@PlayerOnlyCommand
class KimchiWarpListCommand(
    private val warpPointRepository: WarpPointRepository,
    private val teleportService: TeleportService,
    private val costCalculator: TeleportCostCalculator,
    private val moneyService: MoneyService,
    private val config: TeleportConfig,
) : KimchiCommand {
    override val name = "list"
    override val description = "ワープポイント一覧を表示します"

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow

        WarpPointListGui(
            warpPointRepository,
            teleportService,
            costCalculator,
            moneyService,
            config,
        ).open(player)

        return CommandResult.Silent
    }
}
