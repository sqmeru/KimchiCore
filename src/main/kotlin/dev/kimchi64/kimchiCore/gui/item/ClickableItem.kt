package dev.kimchi64.kimchiCore.gui.item

import dev.kimchi64.kimchiCore.gui.handler.ClickAction
import dev.kimchi64.kimchiCore.gui.result.GuiResult
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.bukkit.inventory.ItemStack
import xyz.xenondevs.invui.Click
import xyz.xenondevs.invui.item.AbstractItem
import xyz.xenondevs.invui.item.Item
import xyz.xenondevs.invui.item.ItemProvider
import xyz.xenondevs.invui.item.ItemWrapper

/**
 * クリック可能なアイテム
 *
 * @param material アイテムのマテリアル
 * @param displayName 表示名
 * @param loreLines 説明文
 * @param amount アイテム数
 * @param customItem カスタムアイテム（設定時は material/displayName/lore より優先）
 * @param clickHandler クリック時のハンドラー
 */
class ClickableItem(
    private val material: Material,
    private val displayName: String,
    private val loreLines: List<String> = emptyList(),
    private val amount: Int = 1,
    private val customItem: ItemStack? = null,
    private val clickHandler: ((ClickAction) -> GuiResult<Unit>)? = null,
) : GuiItem {
    override fun toInvUiItem(): Item = ClickableInvUiItem()

    private inner class ClickableInvUiItem : AbstractItem() {
        override fun getItemProvider(viewer: Player): ItemProvider =
            ItemWrapper(
                customItem?.clone() ?: ItemStack(material, amount).apply {
                    editMeta { meta ->
                        meta.displayName(Component.text(displayName))
                        if (loreLines.isNotEmpty()) {
                            meta.lore(loreLines.map { Component.text(it) })
                        }
                    }
                },
            )

        override fun handleClick(
            clickType: ClickType,
            player: Player,
            click: Click,
        ) {
            val handler = clickHandler ?: return

            val action =
                ClickAction(
                    player = player,
                    clickType = clickType,
                )

            handler(action)
        }
    }
}
