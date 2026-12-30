package dev.kimchi64.kimchiCore.domain.teleport

import dev.kimchi64.kimchiCore.domain.teleport.TeleportRequest
import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import org.bukkit.plugin.java.JavaPlugin
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * プレイヤー間テレポートリクエストを管理するクラス。
 * リクエストはメモリ内で管理され、タイムアウト後は自動的に削除されます。
 */
class TeleportRequestManager(
    private val plugin: JavaPlugin,
    private val timeoutSeconds: Long = 60,
) {
    // Values are immutable lists swapped inside compute(): players in different regions touch them in parallel.
    private val pendingRequests = ConcurrentHashMap<UUID, List<TeleportRequest>>()
    private var cleanupTask: ScheduledTask? = null

    /**
     * リクエスト管理を開始します。
     * 定期的に期限切れリクエストをクリーンアップするタスクを起動します。
     */
    fun start() {
        // 5秒（100tick）ごとに期限切れリクエストをクリーンアップ
        cleanupTask =
            plugin.server.globalRegionScheduler.runAtFixedRate(
                plugin,
                {
                    cleanupExpiredRequests()
                },
                100L,
                100L,
            )
    }

    /**
     * リクエスト管理を停止します。
     */
    fun stop() {
        cleanupTask?.cancel()
        pendingRequests.clear()
    }

    /**
     * テレポートリクエストを追加します。
     * 同一送信者からの既存リクエストは上書きされます。
     *
     * @param request 追加するリクエスト
     * @return 追加に成功した場合はtrue
     */
    fun addRequest(request: TeleportRequest): Boolean {
        pendingRequests.compute(request.targetId) { _, requests ->
            requests.orEmpty().filter { it.requesterId != request.requesterId } + request
        }
        return true
    }

    /**
     * 指定したプレイヤーへの有効なリクエストリストを取得します。
     *
     * @param targetId 受信者のUUID
     * @return 有効なリクエストのリスト
     */
    fun getRequestsFor(targetId: UUID): List<TeleportRequest> =
        pendingRequests[targetId]
            ?.filter { !it.isExpired(timeoutSeconds) }
            ?: emptyList()

    /**
     * 特定のリクエストを削除して取得します。
     *
     * @param targetId 受信者のUUID
     * @param requesterId 送信者のUUID
     * @return 削除されたリクエスト、存在しない場合はnull
     */
    fun removeRequest(
        targetId: UUID,
        requesterId: UUID,
    ): TeleportRequest? {
        var removed: TeleportRequest? = null
        pendingRequests.computeIfPresent(targetId) { _, requests ->
            removed = requests.find { it.requesterId == requesterId }
            requests.filter { it.requesterId != requesterId }.ifEmpty { null }
        }
        return removed
    }

    /**
     * 指定したプレイヤーへの全リクエストを削除します。
     *
     * @param targetId 受信者のUUID
     */
    fun clearRequestsFor(targetId: UUID) {
        pendingRequests.remove(targetId)
    }

    /**
     * 指定したプレイヤーに保留中のリクエストがあるかどうかを確認します。
     *
     * @param targetId 受信者のUUID
     * @return リクエストがある場合はtrue
     */
    fun hasRequestsFor(targetId: UUID): Boolean = getRequestsFor(targetId).isNotEmpty()

    /**
     * 期限切れリクエストをクリーンアップします。
     */
    private fun cleanupExpiredRequests() {
        pendingRequests.keys.forEach { targetId ->
            pendingRequests.computeIfPresent(targetId) { _, requests ->
                requests.filter { !it.isExpired(timeoutSeconds) }.ifEmpty { null }
            }
        }
    }
}
