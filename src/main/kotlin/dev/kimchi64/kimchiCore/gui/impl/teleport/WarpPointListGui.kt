package dev.kimchi64.kimchiCore.gui.impl.teleport

import dev.kimchi64.kimchiCore.component.message.errorMessage
import dev.kimchi64.kimchiCore.component.message.systemMessage
import dev.kimchi64.kimchiCore.config.model.TeleportConfig
import dev.kimchi64.kimchiCore.database.repository.RepositoryResult
import dev.kimchi64.kimchiCore.database.repository.WarpPointRepository
import dev.kimchi64.kimchiCore.domain.money.MoneyService
import dev.kimchi64.kimchiCore.domain.money.toDollarString
import dev.kimchi64.kimchiCore.domain.teleport.TeleportCostCalculator
import dev.kimchi64.kimchiCore.domain.teleport.TeleportResult
import dev.kimchi64.kimchiCore.domain.teleport.TeleportService
import dev.kimchi64.kimchiCore.domain.teleport.WarpPointData
import dev.kimchi64.kimchiCore.gui.asGuiItem
import dev.kimchi64.kimchiCore.gui.openGui
import dev.kimchi64.kimchiCore.gui.result.GuiResult
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.entity.Player

/**
 * ワープポイント一覧GUI。
 * 登録済みのワープポイントを表示し、テレポートできるようにします。
 */
class WarpPointListGui(
    private val warpPointRepository: WarpPointRepository,
    private val teleportService: TeleportService,
    private val costCalculator: TeleportCostCalculator,
    private val moneyService: MoneyService,
    private val config: TeleportConfig,
) {
    /**
     * GUIを開きます。
     *
     * @param player GUIを表示するプレイヤー
     * @return GUI表示結果
     */
    fun open(player: Player): GuiResult<Unit> {
        val warpPoints =
            when (val result = warpPointRepository.findAllByOwner(player.uniqueId)) {
                is RepositoryResult.Success -> result.data
                else -> emptyList()
            }

        val totalSlots =
            when (val result = warpPointRepository.getTotalSlots(player.uniqueId, config.defaultWarpSlots)) {
                is RepositoryResult.Success -> result.data
                else -> config.defaultWarpSlots
            }

        val balance = moneyService.getBalance(player.uniqueId)

        return player.openGui {
            title = "§eワープポイント一覧"
            rows = 4

            structure {
                +"# # # # I # # # #"
                +"# A B C D E F G #"
                +"# H J . . . . . #"
                +"# # # # # # # # #"
            }

            decoration('#', Material.BLACK_STAINED_GLASS_PANE)
            decoration('.', Material.GRAY_STAINED_GLASS_PANE)

            item('I') {
                customItem =
                    Material.BOOK.asGuiItem {
                        displayName = "§eワープポイント情報"
                        lore(
                            "",
                            "§7登録数: §f${warpPoints.size}/$totalSlots",
                            "§7所持金: §6${balance.toDollarString()}",
                            "",
                            "§7ワープポイントをクリックして",
                            "§7テレポートできます",
                        )
                    }
            }

            val slots = listOf('A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'J')

            warpPoints.forEachIndexed { index, warpPoint ->
                if (index < slots.size) {
                    val location = warpPoint.toLocation(player.server)
                    val cost =
                        if (location != null) {
                            costCalculator.calculateCost(player.location, location)
                        } else {
                            0uL
                        }
                    val canAfford = balance >= cost

                    item(slots[index]) {
                        customItem =
                            Material.ENDER_PEARL.asGuiItem {
                                displayName = "§e${warpPoint.name}"
                                lore(
                                    "",
                                    "§7ワールド: §f${warpPoint.worldName}",
                                    "§7座標: §f${warpPoint.x.toInt()}, ${warpPoint.y.toInt()}, ${warpPoint.z.toInt()}",
                                    "§7料金: §6${cost.toDollarString()}",
                                    "",
                                    if (canAfford) "§a左クリックでテレポート" else "§c残高が不足しています",
                                )
                            }
                        onClick { action ->
                            val loc = warpPoint.toLocation(action.player.server)
                            if (loc == null) {
                                action.player.sendMessage("ワールド '${warpPoint.worldName}' が見つかりません".errorMessage())
                                return@onClick GuiResult.Silent
                            }

                            showWarpConfirmation(action.player, warpPoint, cost, loc)
                            GuiResult.Silent
                        }
                    }
                }
            }

            for (i in warpPoints.size until totalSlots.coerceAtMost(slots.size)) {
                item(slots[i]) {
                    customItem =
                        Material.LIGHT_GRAY_STAINED_GLASS_PANE.asGuiItem {
                            displayName = "§7空きスロット"
                            lore(
                                "",
                                "§7/warp create <名前>",
                                "§7で登録できます",
                            )
                        }
                }
            }
        }
    }

    private fun showWarpConfirmation(
        player: Player,
        warpPoint: WarpPointData,
        cost: ULong,
        location: Location,
    ) {
        val balance = moneyService.getBalance(player.uniqueId)
        val canAfford = balance >= cost

        player.openGui {
            title = "ワープ確認"
            rows = 3

            structure {
                +"# # # # # # # # #"
                +"# # C # I # D # #"
                +"# # # # # # # # #"
            }

            decoration('#', Material.BLACK_STAINED_GLASS_PANE)

            item('I') {
                customItem =
                    Material.ENDER_PEARL.asGuiItem {
                        displayName = "§e${warpPoint.name}"
                        lore(
                            "",
                            "§7ワールド: §f${warpPoint.worldName}",
                            "§7座標: §f${warpPoint.x.toInt()}, ${warpPoint.y.toInt()}, ${warpPoint.z.toInt()}",
                            "",
                            "§7料金: §6${cost.toDollarString()}",
                            "§7所持金: §6${balance.toDollarString()}",
                            "",
                            if (canAfford) "§a料金を支払えます" else "§c料金が不足しています",
                        )
                    }
            }

            item('C') {
                customItem =
                    Material.LIME_WOOL.asGuiItem {
                        displayName = if (canAfford) "§aテレポート" else "§cテレポート (残高不足)"
                        if (!canAfford) {
                            lore("", "§c所持金が不足しています")
                        }
                    }
                onClick { action ->
                    if (!canAfford) {
                        action.player.sendMessage("所持金が不足しています".errorMessage())
                        action.player.closeInventory()
                        return@onClick GuiResult.Silent
                    }

                    when (val result = teleportService.executeTeleport(action.player, location, cost)) {
                        is TeleportResult.Success -> {
                            action.player.sendMessage(
                                "${warpPoint.name} へテレポートしました (料金: ${cost.toDollarString()})".systemMessage(),
                            )
                        }
                        is TeleportResult.InsufficientBalance -> {
                            action.player.sendMessage(
                                "所持金が不足しています (必要: ${cost.toDollarString()}, 所持: ${result.current.toDollarString()})".errorMessage(),
                            )
                        }
                        else -> {
                            action.player.sendMessage("テレポートに失敗しました".errorMessage())
                        }
                    }

                    action.player.closeInventory()
                    GuiResult.Silent
                }
            }

            item('D') {
                customItem =
                    Material.ARROW.asGuiItem {
                        displayName = "§7戻る"
                    }
                onClick { action ->
                    open(action.player)
                    GuiResult.Silent
                }
            }
        }
    }
}
