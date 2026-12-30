package dev.kimchi64.kimchiCore.command.impl

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.utils.getFormattedPlayTime

@PlayerOnlyCommand
class KimchiPlayTimeCommand : KimchiCommand {
    override val name = "playtime"
    override val description = "現在の累積プレイ時間を表示します"

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow
        val result = player.getFormattedPlayTime()

        return CommandResult.Success("現在の累積プレイ時間: $result")
    }
}
