package dev.kimchi64.kimchiCore.gui.item

import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import xyz.xenondevs.invui.item.Item

/**
 * クリック不可の装飾アイテム
 *
 * @param material アイテムのマテリアル
 * @param displayName 表示名 (null の場合は空白)
 */
class DecorationItem(
    private val material: Material,
    private val displayName: String? = null,
) : GuiItem {
    override fun toInvUiItem(): Item =
        Item.simple(
            ItemStack(material).apply {
                editMeta { meta ->
                    meta.displayName(
                        displayName?.let { Component.text(it) } ?: Component.empty(),
                    )
                }
            },
        )
}
