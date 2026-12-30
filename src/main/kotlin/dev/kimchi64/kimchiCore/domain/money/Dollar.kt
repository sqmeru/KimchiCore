package dev.kimchi64.kimchiCore.domain.money

import java.text.NumberFormat
import java.util.Locale

/**
 * 金額を `$1,000` 形式の表示用文字列に変換する
 */
fun ULong.toDollarString(): String = "$" + NumberFormat.getNumberInstance(Locale.US).format(toString().toBigInteger())
