package dev.kimchi64.kimchiCore.domain.world

import dev.kimchi64.kimchiCore.config.model.ResetConfig
import dev.kimchi64.kimchiCore.config.model.RestartConfig
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters

/**
 * サーバーを停止する予定
 *
 * @property at 予定日時
 * @property withReset 資源ワールドのリセットを伴うか
 */
data class PlannedStop(
    val at: LocalDateTime,
    val withReset: Boolean,
)

/**
 * 毎日の再起動と週次リセットの予定を計算するクラス
 */
class RestartSchedule(
    private val restart: RestartConfig,
    private val reset: ResetConfig,
) {
    /**
     * 次にサーバーを止める予定を取得する
     *
     * 毎日の再起動が有効な場合，リセットは期限後の最初の再起動に合わせて行う．
     *
     * @param now 現在日時
     * @param lastReset 最後にリセットした日時
     * @return 予定．再起動もリセットも無効な場合は null
     */
    fun next(
        now: LocalDateTime,
        lastReset: LocalDateTime,
    ): PlannedStop? {
        if (restart.enabled) {
            val at = nextRestart(now)
            return PlannedStop(at, isResetDue(at, lastReset))
        }

        return if (reset.enabled) PlannedStop(nextReset(now), withReset = true) else null
    }

    private fun isResetDue(
        at: LocalDateTime,
        lastReset: LocalDateTime,
    ): Boolean = reset.enabled && lastReset.isBefore(latestReset(at))

    private fun nextRestart(now: LocalDateTime): LocalDateTime {
        val today = now.toLocalDate().atTime(restart.time)
        return if (today.isAfter(now)) today else today.plusDays(1)
    }

    private fun latestReset(at: LocalDateTime): LocalDateTime {
        val candidate = at.toLocalDate().with(TemporalAdjusters.previousOrSame(reset.day)).atTime(reset.time)
        return if (candidate.isAfter(at)) candidate.minusWeeks(1) else candidate
    }

    private fun nextReset(now: LocalDateTime): LocalDateTime = latestReset(now).plusWeeks(1)
}
