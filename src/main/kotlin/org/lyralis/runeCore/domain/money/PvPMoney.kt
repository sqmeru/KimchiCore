package org.lyralis.runeCore.domain.money

/**
 * プレイヤー殺害（PvP）時の所持金定義
 */
object PvPMoney : MoneySource {
    override val money: ULong = 100uL
    override val category: MoneyCategory = MoneyCategory.PVP
}
