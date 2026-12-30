package dev.kimchi64.kimchiCore.command.impl

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.command.register.SuggestionContext
import dev.kimchi64.kimchiCore.domain.world.ResourceWorldService
import dev.kimchi64.kimchiCore.domain.world.WorldDestination
import dev.kimchi64.kimchiCore.domain.world.toMessage
import dev.kimchi64.kimchiCore.gui.asGuiItem
import dev.kimchi64.kimchiCore.gui.openGui
import dev.kimchi64.kimchiCore.gui.result.GuiResult
import dev.kimchi64.kimchiCore.gui.toCommandResult
import org.bukkit.Material
import org.bukkit.entity.Player

@PlayerOnlyCommand
class KimchiWorldCommand(
    private val resourceWorldService: ResourceWorldService,
) : KimchiCommand {
    override val name = "world"
    override val description = "ワールド間テレポートを行います"
    override val aliases = listOf("w")

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow
        val id = context.args.getOrNull(0) ?: return openWorldSelectionGui(player)

        val destination =
            WorldDestination.entries.find { it.id == id.lowercase() }
                ?: return CommandResult.Failure.Custom("ワールド '$id' は存在しません")

        travel(player, destination)
        return CommandResult.Silent
    }

    private fun openWorldSelectionGui(player: Player): CommandResult =
        player
            .openGui {
                title = "§eワールド選択"
                rows = 3

                structure {
                    +"# # # # # # # # #"
                    +"# # A B # C D # #"
                    +"# # # # # # # # #"
                }

                decoration('#', Material.BLACK_STAINED_GLASS_PANE)

                WorldDestination.entries.zip(listOf('A', 'B', 'C', 'D')).forEach { (destination, slot) ->
                    val isCurrentWorld = resourceWorldService.worldOf(destination) == player.world
                    item(slot) {
                        customItem =
                            destination.icon.asGuiItem {
                                displayName = "§e${destination.displayName}"
                                lore(
                                    "",
                                    destination.summary,
                                    "",
                                    if (isCurrentWorld) "§7現在このワールドにいます" else "§aクリックでテレポート",
                                )
                            }
                        onClick { action ->
                            action.player.closeInventory()
                            travel(action.player, destination)
                            GuiResult.Silent
                        }
                    }
                }
            }.toCommandResult()

    private fun travel(
        player: Player,
        destination: WorldDestination,
    ) {
        resourceWorldService.travel(player, destination).thenAccept { player.sendMessage(it.toMessage(destination)) }
    }

    override fun suggest(context: SuggestionContext): List<String> =
        if (context.args.size == 1) context.filterStartsWith(WorldDestination.entries.map { it.id }) else emptyList()

    private val WorldDestination.icon: Material
        get() =
            when (this) {
                WorldDestination.LIFE -> Material.GRASS_BLOCK
                WorldDestination.RESOURCE -> Material.DIAMOND_PICKAXE
                WorldDestination.RESOURCE_NETHER -> Material.NETHERRACK
                WorldDestination.RESOURCE_END -> Material.END_STONE
            }

    private val WorldDestination.summary: String
        get() =
            if (isResource) {
                "§a資源を入手できるワールドです。一定期間でリセットされます。"
            } else {
                "§b家を建てたり，町を作ったりできる生活型コンテンツです。"
            }
}
