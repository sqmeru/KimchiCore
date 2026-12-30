package dev.kimchi64.kimchiCore.config.model

import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZoneId

/**
 * 毎日の再起動の設定
 */
data class RestartConfig(
    val enabled: Boolean = true,
    val time: LocalTime = LocalTime.of(4, 0),
    val timezone: ZoneId = ZoneId.of("Asia/Tokyo"),
    val warnMinutes: List<Int> = emptyList(),
    val warnSeconds: List<Int> = emptyList(),
    val countdownSeconds: Int = 10,
)

/**
 * 資源ワールドの週次リセットの設定
 */
data class ResetConfig(
    val enabled: Boolean = true,
    val day: DayOfWeek = DayOfWeek.MONDAY,
    val time: LocalTime = LocalTime.of(4, 0),
    val action: ResetAction = ResetAction.SHUTDOWN,
)

enum class ResetAction {
    /** サーバーを再起動し，起動前スクリプトにワールドを削除させる */
    SHUTDOWN,

    /** 入場だけを止め，ワールドの削除は手動で行う */
    CLOSE,
}
