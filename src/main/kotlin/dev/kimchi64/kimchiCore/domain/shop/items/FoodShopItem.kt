package dev.kimchi64.kimchiCore.domain.shop.items

import dev.kimchi64.kimchiCore.domain.shop.ShopCategory
import dev.kimchi64.kimchiCore.domain.shop.ShopItem
import dev.kimchi64.kimchiCore.domain.shop.ShopItemRarity
import org.bukkit.Material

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
