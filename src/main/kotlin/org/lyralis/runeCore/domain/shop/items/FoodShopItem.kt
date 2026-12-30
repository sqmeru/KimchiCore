package org.lyralis.runeCore.domain.shop.items

import org.bukkit.Material
import org.lyralis.runeCore.domain.shop.ShopCategory
import org.lyralis.runeCore.domain.shop.ShopItem
import org.lyralis.runeCore.domain.shop.ShopItemRarity

/**
 * 食べ物カテゴリーのアイテム定義
 */
enum class FoodShopItem(
    override val material: Material,
    override val displayName: String,
    override val price: ULong,
    override val rarity: ShopItemRarity,
    override val description: List<String> = emptyList(),
    override val bulkPurchaseEnabled: Boolean = true,
) : ShopItem {
    APPLE(Material.APPLE, "リンゴ", 10uL, ShopItemRarity.COMMON),
    CARROT(Material.CARROT, "ニンジン", 8uL, ShopItemRarity.COMMON),
    POTATO(Material.POTATO, "ジャガイモ", 8uL, ShopItemRarity.COMMON),
    BREAD(Material.BREAD, "パン", 12uL, ShopItemRarity.COMMON),
    ;

    override val category: ShopCategory = ShopCategory.FOOD

    companion object {
        fun all(): List<ShopItem> = entries.toList()
    }
}
