package dev.kimchi64.kimchiCore.domain.world

import dev.kimchi64.kimchiCore.component.message.systemMessage
import dev.kimchi64.kimchiCore.config.model.ResetAction
import dev.kimchi64.kimchiCore.config.model.ResetConfig
import dev.kimchi64.kimchiCore.config.model.RestartConfig
import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import org.bukkit.plugin.Plugin
import java.time.Clock
import java.time.Duration
import java.time.LocalDateTime
import java.util.logging.Logger
import kotlin.random.Random

private const val TICKS_PER_SECOND = 20L
private const val EVACUATION_TICKS = 10 * TICKS_PER_SECOND

/**
 * 毎日の再起動と資源ワールドの週次リセットを行うタスク
 *
 * Folia は稼働中にワールドを破棄できないため，サーバーを停止し，再起動時の起動前スクリプトにワールドの削除を任せる．
 */
class ServerRestartTask(
    private val plugin: Plugin,
    private val restart: RestartConfig,
    private val reset: ResetConfig,
    private val resourceWorldService: ResourceWorldService,
    private val stateStore: ResetStateStore,
    private val seedStore: ResourceSeedStore,
    private val clock: Clock,
    private val logger: Logger,
) {
    private val schedule = RestartSchedule(restart, reset)
    private val announced = mutableSetOf<Long>()
    private var task: ScheduledTask? = null
    private var plan: PlannedStop? = null

    fun start() {
        if (stateStore.isResetPending()) {
            logger.warning(
                "A requested resource world reset was not performed. Is server-setup/shigen-reset.sh set as the pre-start script?",
            )
        }

        val now = LocalDateTime.now(clock)
        plan = schedule.next(now, stateStore.loadLastReset(now))
        logPlan()
        if (plan == null) return

        task =
            plugin.server.globalRegionScheduler.runAtFixedRate(
                plugin,
                { tick() },
                TICKS_PER_SECOND,
                TICKS_PER_SECOND,
            )
    }

    fun stop() {
        task?.cancel()
        task = null
    }

    private fun tick() {
        val current = plan ?: return
        val millisLeft = Duration.between(LocalDateTime.now(clock), current.at).toMillis()
        val secondsLeft = Math.ceilDiv(millisLeft, 1000L)

        if (secondsLeft > 0) {
            announce(secondsLeft, current.withReset)
        } else {
            execute(current)
        }
    }

    private fun announce(
        secondsLeft: Long,
        withReset: Boolean,
    ) {
        val closesOnly = withReset && reset.action == ResetAction.CLOSE
        val event =
            when {
                closesOnly -> "資源ワールドへの入場を停止します"
                withReset -> "サーバーを再起動します（資源ワールドのリセットも行います）"
                else -> "サーバーを再起動します"
            }
        val message =
            when {
                secondsLeft % 60 == 0L && (secondsLeft / 60).toInt() in restart.warnMinutes -> "あと ${secondsLeft / 60} 分で$event"
                secondsLeft.toInt() in restart.warnSeconds -> "あと $secondsLeft 秒で$event"
                secondsLeft <= restart.countdownSeconds -> if (closesOnly) "入場停止まであと $secondsLeft 秒" else "再起動まであと $secondsLeft 秒"
                else -> return
            }
        if (announced.add(secondsLeft)) broadcast(message)
    }

    private fun execute(current: PlannedStop) {
        val now = LocalDateTime.now(clock)
        announced.clear()

        if (!current.withReset) {
            stop()
            broadcast("サーバーを再起動します")
            plugin.server.shutdown()
            return
        }

        resourceWorldService.closeAndEvacuate()

        if (reset.action == ResetAction.CLOSE) {
            stateStore.recordReset(now)
            broadcast("資源ワールドはリセット待ちのため，入場を停止しました")
            plan = schedule.next(now, now)
            logPlan()
            return
        }

        stop()
        seedStore.prepare(resourceWorldService.loadedResourceWorlds().associate { it.key.value() to it.worldPath }, Random.nextLong())
        if (stateStore.requestReset(now)) {
            broadcast("資源ワールドをリセットするため，まもなくサーバーを再起動します")
        } else {
            broadcast("まもなくサーバーを再起動します")
        }
        plugin.server.globalRegionScheduler.runDelayed(plugin, { plugin.server.shutdown() }, EVACUATION_TICKS)
    }

    private fun broadcast(message: String) = plugin.server.sendMessage(message.systemMessage())

    private fun logPlan() {
        val next = plan
        logger.info(
            if (next == null) {
                "Scheduled restarts are disabled."
            } else {
                "Next restart: ${next.at} (${clock.zone}), resource world reset: ${next.withReset}"
            },
        )
    }
}
