package dev.kimchi64.kimchiCore.command.impl.warp

import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.command.register.SuggestionContext
import dev.kimchi64.kimchiCore.component.message.errorMessage
import dev.kimchi64.kimchiCore.component.message.systemMessage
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
import org.bukkit.Material
import org.bukkit.entity.Player

@PlayerOnlyCommand
class KimchiWarpGoCommand(
    private val warpPointRepository: WarpPointRepository,
    private val teleportService: TeleportService,
    private val costCalculator: TeleportCostCalculator,
    private val moneyService: MoneyService,
) : KimchiCommand {
    override val name = "go"
    override val description = "ワープポイントへテレポートします"

    override fun execute(context: KimchiCommandContext): CommandResult {
        val player = context.playerOrThrow
        val warpName =
            context.args.getOrNull(1)
                ?: return CommandResult.Failure.InvalidArgument("/warp go <拠点名>")

        val warpPoint =
            when (val result = warpPointRepository.findByOwnerAndName(player.uniqueId, warpName)) {
                is RepositoryResult.Success -> result.data
                is RepositoryResult.NotFound -> {
                    return CommandResult.Failure.Custom("ワープポイント '$warpName' が見つかりません")
                }
                else -> return CommandResult.Failure.ExecutionFailed("ワープポイントの取得に失敗しました")
            }

        val location =
            warpPoint.toLocation(player.server)
                ?: return CommandResult.Failure.Custom("ワールド '${warpPoint.worldName}' が見つかりません")

        val cost = costCalculator.calculateCost(player.location, location)
        showWarpConfirmation(player, warpPoint, cost)

        return CommandResult.Silent
    }

    private fun showWarpConfirmation(
        player: Player,
        warpPoint: WarpPointData,
        cost: ULong,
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

                    val location = warpPoint.toLocation(action.player.server)
                    if (location == null) {
                        action.player.sendMessage("ワールド '${warpPoint.worldName}' が見つかりません".errorMessage())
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
                    Material.RED_WOOL.asGuiItem {
                        displayName = "§cキャンセル"
                    }
                onClick { action ->
                    action.player.closeInventory()
                    GuiResult.Silent
                }
            }
        }
    }

    override fun suggest(context: SuggestionContext): List<String> {
        val player = context.player ?: return emptyList()
        return when (context.args.size) {
            1 -> {
                when (val result = warpPointRepository.findAllByOwner(player.uniqueId)) {
                    is RepositoryResult.Success ->
                        result.data
                            .map { it.name }
                            .filter { it.lowercase().startsWith(context.currentArg.lowercase()) }
                    else -> emptyList()
                }
            }
            else -> emptyList()
        }
    }
}
