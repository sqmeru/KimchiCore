package dev.kimchi64.kimchiCore.gui.handler

import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType

/**
 * クリックアクションのコンテキスト情報
 *
 * @param player クリックしたプレイヤー
 * @param clickType クリックの種類
 */
data class ClickAction(
    val player: Player,
    val clickType: ClickType,
) {
    val isLeftClick: Boolean get() = clickType.isLeftClick

    val isRightClick: Boolean get() = clickType.isRightClick

    val isShiftClick: Boolean get() = clickType.isShiftClick

    val isMiddleClick: Boolean get() = clickType == ClickType.MIDDLE

    val isDoubleClick: Boolean get() = clickType == ClickType.DOUBLE_CLICK

    val isKeyboardClick: Boolean get() = clickType.isKeyboardClick
}
