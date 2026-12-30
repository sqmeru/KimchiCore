package dev.kimchi64.kimchiCore.command.impl.warp.admin

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.CommandPermission
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.command.register.SuggestionContext
import dev.kimchi64.kimchiCore.database.repository.WarpPointRepository
import dev.kimchi64.kimchiCore.permission.Permission

@CommandPermission(Permission.Admin.WarpAddPoint::class)
class KimchiWarpAddCommand(
    warpPointRepository: WarpPointRepository,
) : KimchiCommand {
    override val name = "add"
    override val description = "管理者用のワープポイント関連コマンド"

    override val subcommands: List<KimchiCommand> =
        listOf(
            KimchiWarpAddPointSubCommand(warpPointRepository),
        )

    override fun execute(context: KimchiCommandContext): CommandResult =
        CommandResult.Failure.InvalidArgument("/warp add point <プレイヤー> <数値>")

    override fun suggest(context: SuggestionContext): List<String> = context.filterStartsWith(listOf("point"))
}
