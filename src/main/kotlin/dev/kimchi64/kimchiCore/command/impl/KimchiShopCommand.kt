package dev.kimchi64.kimchiCore.command.impl

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.gui.impl.shop.ShopMainGui
import dev.kimchi64.kimchiCore.gui.toCommandResult

@PlayerOnlyCommand
class KimchiShopCommand(
    private val shopMainGui: ShopMainGui,
) : KimchiCommand {
    override val name = "shop"
    override val description = "ショップを開きます"
    override val aliases = listOf("store", "market")

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow
        return shopMainGui.open(player).toCommandResult()
    }
}
