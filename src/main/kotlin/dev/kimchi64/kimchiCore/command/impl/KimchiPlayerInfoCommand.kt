package dev.kimchi64.kimchiCore.command.impl

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.domain.money.toDollarString
import dev.kimchi64.kimchiCore.domain.player.PlayerService
import dev.kimchi64.kimchiCore.gui.getCachedPlayerHead
import dev.kimchi64.kimchiCore.gui.openGui
import dev.kimchi64.kimchiCore.gui.result.GuiResult
import dev.kimchi64.kimchiCore.gui.toCommandResult
import dev.kimchi64.kimchiCore.utils.getFormattedPlayTime
import org.bukkit.Material

private data class InfoItemData(
    val displayName: String,
    val material: Material,
    val lore: List<String>,
    val command: String?,
)

@PlayerOnlyCommand
class KimchiPlayerInfoCommand(
    private val playerService: PlayerService,
) : KimchiCommand {
    override val name = "playerinfo"
    override val description = "プレイヤー情報を開きます"
    override val aliases = listOf("pinfo")

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow

        val playerData = playerService.getPlayerData(player.uniqueId)
        val playerStats = playerService.getStats(player.uniqueId)

        if (playerData == null || playerStats == null) {
            return CommandResult.Failure.ExecutionFailed("プレイヤーデータの取得に失敗しました")
        }

        // プレイヤーデータが存在しているので，明示的にnull許容を外す
        val kd = playerService.getKillDeathRatio(player.uniqueId)!!
        val playTime = player.getFormattedPlayTime()

        return player
            .openGui {
                title = "プレイヤー情報"
                rows = 3

                structure {
                    +"# # # # H # # # #"
                    +"# . M P B T . . #"
                    +"# # # # # # # # #"
                }

                decoration('#', Material.BLACK_STAINED_GLASS_PANE)
                decoration('.', Material.WHITE_STAINED_GLASS_PANE)

                val infoContents =
                    mapOf(
                        'M' to
                            InfoItemData(
                                displayName = "所持金",
                                material = Material.EMERALD,
                                lore =
                                    listOf(
                                        "",
                                        "§7現在の所持金: §6${playerData.balance.toDollarString()}",
                                    ),
                                command = null,
                            ),
                        'P' to
                            InfoItemData(
                                displayName = "PvPvE",
                                material = Material.DIAMOND_SWORD,
                                lore =
                                    listOf(
                                        "",
                                        "§7キル数: §6${playerStats.kills}",
                                        "§7デス数: §6${playerStats.deaths}",
                                        "   §7K/D: §6$kd",
                                        "§7モブキル数: §6${playerStats.mobKills}",
                                    ),
                                command = null,
                            ),
                        'B' to
                            InfoItemData(
                                displayName = "ブロック",
                                material = Material.OAK_WOOD,
                                lore =
                                    listOf(
                                        "",
                                        "§7ブロック破壊数: §6${playerStats.blocksDestroys}",
                                        "§7ブロック設置数: §6${playerStats.blocksPlaces}",
                                        "",
                                        "§7集計対象のブロックは建築ブロックのみで、",
                                        "§7花などの装飾ブロックは集計されません。",
                                    ),
                                command = null,
                            ),
                        'T' to
                            InfoItemData(
                                displayName = "セッション",
                                material = Material.CLOCK,
                                lore =
                                    listOf(
                                        "",
                                        "§7累計プレイ時間: §6$playTime",
                                        "§7累計ログイン日数: §6${playerStats.loginDays}",
                                        "",
                                    ),
                                command = "playtime",
                            ),
                    )

                infoContents.forEach { (char, data) ->
                    item(char) {
                        displayName = data.displayName
                        material = data.material
                        lore = data.lore
                        onClick { action ->
                            if (data.command == null) {
                                return@onClick GuiResult.Silent
                            }

                            if (!action.isLeftClick) {
                                return@onClick GuiResult.Silent
                            }

                            action.player.closeInventory()
                            player.performCommand(data.command)
                            return@onClick GuiResult.Success(Unit)
                        }
                    }
                }

                item('H') {
                    customItem =
                        player.getCachedPlayerHead {
                            displayName = player.name
                            lore {
                                +""
                                +"§7あなたです!"
                            }
                        }
                    onClick {
                        GuiResult.Silent
                    }
                }
            }.toCommandResult()
    }
}
