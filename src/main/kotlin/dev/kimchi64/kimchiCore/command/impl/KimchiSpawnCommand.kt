package dev.kimchi64.kimchiCore.command.impl

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.domain.world.ResourceWorldService
import dev.kimchi64.kimchiCore.domain.world.WorldDestination
import dev.kimchi64.kimchiCore.domain.world.toMessage

@PlayerOnlyCommand
class KimchiSpawnCommand(
    private val resourceWorldService: ResourceWorldService,
) : KimchiCommand {
    override val name = "spawn"
    override val description = "生活ワールドのスポーン地点へ移動します"

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow
        resourceWorldService.teleportToSpawn(player).thenAccept { player.sendMessage(it.toMessage(WorldDestination.LIFE)) }
        return CommandResult.Silent
    }
}
