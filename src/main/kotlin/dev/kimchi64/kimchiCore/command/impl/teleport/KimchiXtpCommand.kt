package dev.kimchi64.kimchiCore.command.impl.teleport

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.command.register.SuggestionContext
import dev.kimchi64.kimchiCore.domain.teleport.TeleportService
import dev.kimchi64.kimchiCore.domain.teleport.toMessage
import org.bukkit.Location

private const val USAGE = "/xtp <x> <y> <z>"

@PlayerOnlyCommand
class KimchiXtpCommand(
    private val teleportService: TeleportService,
    private val cost: ULong,
) : KimchiCommand {
    override val name = "xtp"
    override val description = "今いるワールドの指定した座標へテレポートします"

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow
        if (context.args.size != 3) return CommandResult.Failure.InvalidArgument(USAGE)

        val (x, y, z) =
            context.args.map { arg ->
                arg.toDoubleOrNull()?.takeIf { it.isFinite() }
                    ?: return CommandResult.Failure.InvalidArgument("座標は数値で指定してください ($USAGE)")
            }

        val world = player.world
        if (y < world.minHeight || y >= world.maxHeight) {
            return CommandResult.Failure.InvalidArgument("y は ${world.minHeight} 以上 ${world.maxHeight} 未満で指定してください")
        }

        val rotation = player.location
        val destination = Location(world, x, y, z, rotation.yaw, rotation.pitch)
        if (!world.worldBorder.isInside(destination)) {
            return CommandResult.Failure.Custom("ワールドボーダーの外にはテレポートできません")
        }

        teleportService
            .executeTeleport(player, destination, cost)
            .thenAccept { player.sendMessage(it.toMessage(context.args.joinToString(", "), cost)) }
        return CommandResult.Silent
    }

    override fun suggest(context: SuggestionContext): List<String> {
        val location = context.player?.location ?: return emptyList()
        val coordinate =
            when (context.args.size) {
                1 -> location.blockX
                2 -> location.blockY
                3 -> location.blockZ
                else -> return emptyList()
            }
        return context.filterStartsWith(listOf(coordinate.toString()))
    }
}
