package dev.kimchi64.kimchiCore.gui.impl.shop

import dev.kimchi64.kimchiCore.component.message.errorMessage
import dev.kimchi64.kimchiCore.component.message.infoMessage
import dev.kimchi64.kimchiCore.domain.money.MoneyService
import dev.kimchi64.kimchiCore.domain.money.toDollarString
import dev.kimchi64.kimchiCore.domain.shop.ShopItem
import dev.kimchi64.kimchiCore.gui.result.GuiResult
import dev.kimchi64.kimchiCore.gui.template.showPaginatedGui
import net.kyori.adventure.text.Component
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

/**
 * 検索結果表示GUI
 */
class ShopSearchGui(
    private val moneyService: MoneyService,
    private val query: String,
    private val results: List<ShopItem>,
    private val parentGui: ShopMainGui,
) {
    /**
     * 検索結果一覧を開く
     *
     * @param player 対象のプレイヤー
     * @return GuiResult
     */
    fun open(player: Player): GuiResult<Unit> =
        player.showPaginatedGui {
            title = "検索結果: '$query' (${results.size}件)"

            items(results)

            render { shopItem ->
                createShopItemStack(shopItem, player)
            }

            onItemClick { shopItem, action ->
                when {
                    action.isLeftClick -> processPurchase(action.player, shopItem, 1)
                    action.isRightClick && shopItem.bulkPurchaseEnabled ->
                        processPurchase(action.player, shopItem, 64)
                }
                open(action.player)
                GuiResult.Silent
            }

            onBack { p ->
                parentGui.open(p)
            }
        }

    private fun createShopItemStack(
        shopItem: ShopItem,
        player: Player,
    ): ItemStack {
        val balance = moneyService.getBalance(player.uniqueId)
        val canAfford = balance >= shopItem.price
        val canAfford64 = balance >= shopItem.price * 64uL

        return ItemStack(shopItem.material).apply {
            editMeta { meta ->
                meta.displayName(
                    Component.text(shopItem.displayName).color(shopItem.rarity.color),
                )

                val loreList = mutableListOf<Component>()

                if (shopItem.description.isNotEmpty()) {
                    shopItem.description.forEach { line ->
                        loreList.add(Component.text("§7$line"))
                    }
                    loreList.add(Component.empty())
                }

                loreList.add(
                    Component.text("§7カテゴリー: §f${shopItem.category.displayName}"),
                )
                loreList.add(
                    Component
                        .text("§7レア度: ")
                        .append(Component.text(shopItem.rarity.displayName).color(shopItem.rarity.color)),
                )
                loreList.add(Component.text("§7価格: §e${shopItem.price.toDollarString()}"))
                loreList.add(Component.empty())

                if (canAfford) {
                    loreList.add(Component.text("§a左クリック: 1個購入"))
                    if (shopItem.bulkPurchaseEnabled) {
                        if (canAfford64) {
                            loreList.add(Component.text("§a右クリック: 64個購入"))
                        } else {
                            loreList.add(Component.text("§c右クリック: 残高不足 (64個)"))
                        }
                    }
                } else {
                    loreList.add(Component.text("§c残高不足"))
                }

                meta.lore(loreList)
            }
        }
    }

    private fun processPurchase(
        player: Player,
        shopItem: ShopItem,
        amount: Int,
    ) {
        val totalPrice = shopItem.price * amount.toULong()

        val result = moneyService.subtractBalance(player, totalPrice)
        if (result != null) {
            val itemStack = shopItem.createPurchaseItemStack(amount)
            val leftover = player.inventory.addItem(itemStack)

            leftover.values.forEach { excess ->
                player.world.dropItemNaturally(player.location, excess)
            }

            player.sendMessage("${shopItem.displayName} x$amount を購入しました (${totalPrice.toDollarString()})".infoMessage())
        } else {
            player.sendMessage("残高が不足しています".errorMessage())
        }
    }
}
