package dev.kimchi64.kimchiCore.command.impl.warp

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.command.register.SuggestionContext
import dev.kimchi64.kimchiCore.database.repository.RepositoryResult
import dev.kimchi64.kimchiCore.database.repository.WarpPointRepository

@PlayerOnlyCommand
class KimchiWarpDeleteCommand(
    private val warpPointRepository: WarpPointRepository,
) : KimchiCommand {
    override val name = "delete"
    override val description = "ワープポイントを削除します"

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow
        val warpName =
            context.args.getOrNull(1)
                ?: return CommandResult.Failure.InvalidArgument("/warp delete <拠点名>")

        return when (val result = warpPointRepository.deleteByOwnerAndName(player.uniqueId, warpName)) {
            is RepositoryResult.Success -> {
                CommandResult.Success("ワープポイント '$warpName' を削除しました")
            }
            is RepositoryResult.NotFound -> {
                CommandResult.Failure.Custom("ワープポイント '$warpName' が見つかりません")
            }
            is RepositoryResult.Error -> {
                CommandResult.Failure.ExecutionFailed("ワープポイントの削除に失敗しました: ${result.exception.message}")
            }
            else -> CommandResult.Failure.ExecutionFailed("予期しないエラーが発生しました")
        }
    }

    override fun suggest(context: SuggestionContext): List<String> {
        val player = context.player ?: return emptyList()
        return when (context.args.size) {
            1 -> {
                when (val result = warpPointRepository.findAllByOwner(player.uniqueId)) {
                    is RepositoryResult.Success ->
                        result.data
                            .map { it.name }
                            .filter { it.lowercase().startsWith(context.currentArg.lowercase()) }
                    else -> emptyList()
                }
            }
            else -> emptyList()
        }
    }
}
