package dev.kimchi64.kimchiCore.command.impl

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.command.register.SuggestionContext
import dev.kimchi64.kimchiCore.domain.world.ResourceWorldService
import dev.kimchi64.kimchiCore.domain.world.WorldDestination
import dev.kimchi64.kimchiCore.domain.world.toMessage

@PlayerOnlyCommand
class KimchiShigenCommand(
    private val resourceWorldService: ResourceWorldService,
) : KimchiCommand {
    override val name = "shigen"
    override val description = "資源ワールドへ移動します"

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow
        val destination =
            when (context.args.getOrNull(0)?.lowercase()) {
                null -> WorldDestination.RESOURCE
                "nether" -> WorldDestination.RESOURCE_NETHER
                "end" -> WorldDestination.RESOURCE_END
                else -> return CommandResult.Failure.InvalidArgument("/shigen [nether|end]")
            }

        resourceWorldService.travel(player, destination).thenAccept { player.sendMessage(it.toMessage(destination)) }
        return CommandResult.Silent
    }

    override fun suggest(context: SuggestionContext): List<String> =
        if (context.args.size == 1) context.filterStartsWith(listOf("nether", "end")) else emptyList()
}
