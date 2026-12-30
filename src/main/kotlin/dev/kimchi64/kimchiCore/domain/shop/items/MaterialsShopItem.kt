package dev.kimchi64.kimchiCore.domain.shop.items

import dev.kimchi64.kimchiCore.domain.shop.ShopCategory
import dev.kimchi64.kimchiCore.domain.shop.ShopItem
import dev.kimchi64.kimchiCore.domain.shop.ShopItemRarity
import org.bukkit.Material

/**
 * 素材カテゴリーのアイテム定義
 */
enum class MaterialsShopItem(
    override val material: Material,
    override val displayName: String,
    override val price: ULong,
    override val rarity: ShopItemRarity,
    override val description: List<String> = emptyList(),
    override val bulkPurchaseEnabled: Boolean = true,
) : ShopItem {
    CHARCOAL(Material.CHARCOAL, "木炭", 25uL, ShopItemRarity.UNCOMMON),
    SUGAR(Material.SUGAR, "砂糖", 8uL, ShopItemRarity.COMMON),
    SNOWBALL(Material.SNOWBALL, "雪玉", 5uL, ShopItemRarity.COMMON),
    BONE(Material.BONE, "骨", 12uL, ShopItemRarity.COMMON),
    ;

    override val category: ShopCategory = ShopCategory.MATERIALS

    companion object {
        fun all(): List<ShopItem> = entries.toList()
    }
}
