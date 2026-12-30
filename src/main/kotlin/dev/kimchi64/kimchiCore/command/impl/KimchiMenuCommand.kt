package dev.kimchi64.kimchiCore.command.impl

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.domain.money.MoneyService
import dev.kimchi64.kimchiCore.domain.money.toDollarString
import dev.kimchi64.kimchiCore.gui.getCachedPlayerHead
import dev.kimchi64.kimchiCore.gui.openGui
import dev.kimchi64.kimchiCore.gui.result.GuiResult
import dev.kimchi64.kimchiCore.gui.toCommandResult
import net.kyori.adventure.sound.Sound
import org.bukkit.Material

private data class MenuItemData(
    val displayName: String,
    val material: Material,
    val lore: List<String>,
    val command: String,
)

@PlayerOnlyCommand
class KimchiMenuCommand(
    private val moneyService: MoneyService,
) : KimchiCommand {
    override val name = "menu"
    override val description = "メニューを開きます"
    override val aliases = listOf("m", "me", "meru")

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow

        val onlinePlayers =
            player.server.onlinePlayers.size
        val maxPlayers = player.server.maxPlayers
        val money = moneyService.getBalance(player.uniqueId)

        player.playSound(
            Sound.sound(
                org.bukkit.Sound.BLOCK_ENCHANTMENT_TABLE_USE,
                Sound.Source.PLAYER,
                1.0f,
                1.0f,
            ),
        )
        return player
            .openGui {
                title = "メニュー"
                rows = 3

                structure {
                    +"T # # # H # # # P"
                    +"# # O # # # W # #"
                    +"# # # # Q # # # G"
                }

                decoration('#', Material.WHITE_STAINED_GLASS_PANE)

                val menuContents =
                    mapOf(
                        'P' to
                            MenuItemData(
                                displayName = "プレイヤー一覧",
                                material = Material.PLAYER_HEAD,
                                lore =
                                    listOf(
                                        "",
                                        "§7プレイヤー一覧を開きます",
                                        "§7現在 §e$onlinePlayers§7/§e$maxPlayers §7人がプレイ中です",
                                        "",
                                        "§aクリックで開く",
                                    ),
                                command = "playerlist",
                            ),
                        'O' to
                            MenuItemData(
                                displayName = "ショップ",
                                material = Material.EMERALD_BLOCK,
                                lore =
                                    listOf(
                                        "",
                                        "§7様々なアイテムを購入できます",
                                        "§7お金を使って便利なアイテムを手に入れましょう",
                                        "",
                                        "§aクリックで開く",
                                    ),
                                command = "shop",
                            ),
                        'G' to
                            MenuItemData(
                                displayName = "ゴミ箱",
                                material = Material.POISONOUS_POTATO,
                                lore =
                                    listOf(
                                        "",
                                        "§7ゴミ箱を開きます",
                                        "§7不要なアイテムを売却・処分することができます",
                                        "",
                                        "§cアイテムはお金と交換されます",
                                        "§c一度捨てたアイテムは帰ってきません",
                                        "",
                                        "§aクリックで開く",
                                    ),
                                command = "trash",
                            ),
                        'Q' to
                            MenuItemData(
                                displayName = "ログアウト",
                                material = Material.DARK_OAK_DOOR,
                                lore =
                                    listOf(
                                        "",
                                        "§7サーバーからログアウトします",
                                        "",
                                        "§c飛行中や一部コンテンツをプレイしている間は",
                                        "§cログアウトできません",
                                        "",
                                        "§aクリックでログアウト",
                                    ),
                                command = "logout",
                            ),
                        'T' to
                            MenuItemData(
                                displayName = "累計プレイ時間",
                                material = Material.CLOCK,
                                lore =
                                    listOf(
                                        "",
                                        "§7現在の累計プレイ時間を表示します",
                                        "",
                                        "§aクリックで確認",
                                    ),
                                command = "playtime",
                            ),
                        'W' to
                            MenuItemData(
                                displayName = "ワールド移動",
                                material = Material.GRASS_BLOCK,
                                lore =
                                    listOf(
                                        "",
                                        "§7ワールド間テレポートを行います",
                                        "§7生活ワールド、資源ワールドなどに移動できます",
                                        "",
                                        "§aクリックで開く",
                                    ),
                                command = "world",
                            ),
                    )

                menuContents.forEach { (char, data) ->
                    item(char) {
                        displayName = data.displayName
                        material = data.material
                        lore = data.lore
                        onClick { action ->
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
                                +"§7所持金: §6${money.toDollarString()}"
                                +""
                                +"§8UUID: §7${player.uniqueId}"
                                +"§8Ping値: §7${player.ping}ms"
                                +"§8現在地: §7${player.world.name}"
                                +""
                                +"§aクリックでプレイヤー情報を開く"
                            }
                        }
                    onClick { action ->
                        if (!action.isLeftClick) {
                            return@onClick GuiResult.Silent
                        }
                        action.player.closeInventory()
                        player.performCommand("playerinfo")
                        return@onClick GuiResult.Success(Unit)
                    }
                }
            }.toCommandResult()
    }
}
