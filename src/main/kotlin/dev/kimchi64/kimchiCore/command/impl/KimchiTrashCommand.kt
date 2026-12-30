package dev.kimchi64.kimchiCore.command.impl

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor

const val TRASH_INV_NAME = "ゴミ箱 - 取り扱い注意"

@PlayerOnlyCommand
class KimchiTrashCommand : KimchiCommand {
    override val name = "trash"
    override val description = "ゴミ箱を開きます"
    override val aliases = listOf("gomi")

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow
        val trashInventory =
            player.server.createInventory(
                null,
                54,
                Component.text(TRASH_INV_NAME, NamedTextColor.RED),
            )
        player.openInventory(trashInventory)

        return CommandResult.Success("ゴミ箱を開きました．閉じると確認ダイアログが表示されます")
    }
}
