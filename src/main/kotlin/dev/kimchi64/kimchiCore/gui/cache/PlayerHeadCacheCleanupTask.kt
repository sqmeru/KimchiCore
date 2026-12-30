package dev.kimchi64.kimchiCore.gui.cache

import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import org.bukkit.plugin.Plugin
import java.util.concurrent.TimeUnit
import java.util.logging.Logger

class PlayerHeadCacheCleanupTask(
    private val plugin: Plugin,
    private val logger: Logger,
) {
    private var task: ScheduledTask? = null

    companion object {
        private const val CLEANUP_INTERVAL_MINUTES = 5L
        private const val INITIAL_DELAY_MINUTES = 1L
    }

    /**
     * クリーンアップタスクを開始
     */
    fun start() {
        if (task != null) {
            logger.warning("PlayerHeadCacheCleanupTask is already running")
            return
        }

        task =
            plugin.server.asyncScheduler.runAtFixedRate(
                plugin,
                {
                    val removedCount = PlayerHeadCacheManager.cleanupExpiredCache()
                    if (removedCount > 0) {
                        logger.info("Cleaned up $removedCount expired player head cache entries")
                    }
                },
                INITIAL_DELAY_MINUTES,
                CLEANUP_INTERVAL_MINUTES,
                TimeUnit.MINUTES,
            )

        logger.info("PlayerHeadCacheCleanupTask started (interval: 5 minutes)")
    }

    /**
     * クリーンアップタスクを停止
     */
    fun stop() {
        task?.cancel()
        task = null
        logger.info("PlayerHeadCacheCleanupTask stopped")
    }

    /**
     * タスクが実行中かどうか
     */
    fun isRunning(): Boolean = task != null
}
