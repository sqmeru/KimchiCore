package dev.kimchi64.kimchiCore.listener.player

import dev.kimchi64.kimchiCore.component.actionbar.ActionBarManager
import dev.kimchi64.kimchiCore.component.message.infoMessage
import dev.kimchi64.kimchiCore.component.message.systemMessage
import dev.kimchi64.kimchiCore.domain.money.MobMoney
import dev.kimchi64.kimchiCore.domain.money.MoneyService
import dev.kimchi64.kimchiCore.domain.money.OreMoney
import dev.kimchi64.kimchiCore.domain.money.PvPMoney
import dev.kimchi64.kimchiCore.domain.player.PlayerService
import dev.kimchi64.kimchiCore.utils.ExcludedBlockMaterials
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Bukkit
import org.bukkit.enchantments.Enchantment
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.entity.EntityDeathEvent
import org.bukkit.event.entity.PlayerDeathEvent

/**
 * プレイヤーの各行動に対して処理を行うリスナー
 */
class PlayerRewardListener(
    private val playerService: PlayerService,
    private val moneyService: MoneyService,
) : Listener {
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onMobKill(event: EntityDeathEvent) {
        val killer = event.entity.killer ?: return
        val victim = event.entity

        if (victim is Player) {
            moneyService.addBalance(killer, PvPMoney.money)

            killer.sendMessage("${victim.name} を倒しました".infoMessage())
            victim.sendMessage("${killer.name} に倒されました".infoMessage())
            playerService.incrementKills(killer.uniqueId)
            Bukkit.getServer().sendMessage(
                "[PvP] ${killer.name} >>> ${victim.name}".systemMessage(),
            )
            return
        }

        val moneyAmount = MobMoney.getMoney(victim.type)
        if (moneyAmount == 0uL) return
        moneyService.addBalance(killer, moneyAmount)
        playerService.incrementMobKills(killer.uniqueId)
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onDeath(event: PlayerDeathEvent) {
        val player = event.player

        playerService.incrementDeaths(player.uniqueId)
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onBreakOre(event: BlockBreakEvent) {
        val player = event.player
        val block = event.block

        if (!OreMoney.isOre(block.type)) return

        val tool = player.inventory.itemInMainHand
        if (tool.containsEnchantment(Enchantment.SILK_TOUCH)) {
            ActionBarManager.showTemporaryNotification(
                player,
                Component.text("+$0 (シルクタッチでの破壊)").color(NamedTextColor.WHITE),
            )
            return
        }

        val moneyAmount = OreMoney.getMoney(block.type)
        if (moneyAmount == 0uL) return

        moneyService.addBalance(player, moneyAmount)
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onBreakBlock(event: BlockBreakEvent) {
        val player = event.player
        val block = event.block

        if (ExcludedBlockMaterials.isExcluded(block.type)) return

        playerService.incrementBlocksDestroyed(player.uniqueId)
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onPlaceBlock(event: BlockPlaceEvent) {
        val player = event.player
        val block = event.block

        if (ExcludedBlockMaterials.isExcluded(block.type)) return

        playerService.incrementBlocksPlaced(player.uniqueId)
    }
}
