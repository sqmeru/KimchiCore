package dev.kimchi64.kimchiCore.domain.teleport

import dev.kimchi64.kimchiCore.component.message.errorMessage
import dev.kimchi64.kimchiCore.component.message.systemMessage
import dev.kimchi64.kimchiCore.domain.money.MoneyService
import dev.kimchi64.kimchiCore.domain.money.toDollarString
import net.kyori.adventure.text.Component
import org.bukkit.Location
import org.bukkit.entity.Player
import java.util.concurrent.CompletableFuture
import java.util.logging.Logger

/**
 * テレポート実行結果を表すsealed class。
 */
sealed class TeleportResult {
    /**
     * テレポート成功。
     *
     * @param newBalance テレポート後の残高
     */
    data class Success(
        val newBalance: ULong,
    ) : TeleportResult()

    /**
     * 残高不足でテレポート失敗。
     *
     * @param current 現在の残高
     * @param required 必要な金額
     */
    data class InsufficientBalance(
        val current: ULong,
        val required: ULong,
    ) : TeleportResult()

    /**
     * トランザクション処理失敗。
     */
    data object TransactionFailed : TeleportResult()

    /**
     * テレポートが完了しなかった。支払い済みの料金は返金されます。
     */
    data object TeleportFailed : TeleportResult()
}

/**
 * テレポート処理を実行するサービスクラス。
 * 所持金の差し引きとテレポート実行を統合的に管理します。
 */
class TeleportService(
    private val moneyService: MoneyService,
    private val logger: Logger,
) {
    /**
     * プレイヤーをテレポートさせます。
     * 料金が0の場合は無料でテレポートします。
     * テレポートに失敗した場合、支払った料金は返金されます。
     *
     * @param player テレポートするプレイヤー
     * @param destination テレポート先
     * @param cost テレポート料金
     * @return テレポート完了後に結果が入る [CompletableFuture]
     */
    fun executeTeleport(
        player: Player,
        destination: Location,
        cost: ULong = 0uL,
    ): CompletableFuture<TeleportResult> {
        if (cost > 0uL) {
            val balance = moneyService.getBalance(player.uniqueId)
            if (balance < cost) {
                return CompletableFuture.completedFuture(TeleportResult.InsufficientBalance(balance, cost))
            }

            moneyService.subtractBalance(player, cost)
                ?: return CompletableFuture.completedFuture(TeleportResult.TransactionFailed)
        }

        return player.teleportAsync(destination).handle { success, error ->
            if (success == true) {
                // Unlike portals, teleportAsync keeps the fall distance, which kills a falling player on arrival.
                if (player.server.isOwnedByCurrentRegion(player)) player.fallDistance = 0f
                TeleportResult.Success(moneyService.getBalance(player.uniqueId))
            } else {
                error?.let { logger.warning("Failed to teleport ${player.name}: ${it.message}") }
                refund(player, cost)
                TeleportResult.TeleportFailed
            }
        }
    }

    private fun refund(
        player: Player,
        cost: ULong,
    ) {
        if (cost > 0uL && moneyService.addBalance(player, cost) == null) {
            logger.severe("Failed to refund ${cost.toDollarString()} to ${player.name} (${player.uniqueId})")
        }
    }
}

/**
 * テレポート結果をプレイヤー向けのメッセージに変換します。
 *
 * @param destinationName テレポート先の表示名
 * @param cost テレポート料金
 */
fun TeleportResult.toMessage(
    destinationName: String,
    cost: ULong = 0uL,
): Component =
    when (this) {
        is TeleportResult.Success -> {
            val charge = if (cost > 0uL) " (料金: ${cost.toDollarString()})" else ""
            "$destinationName へテレポートしました$charge".systemMessage()
        }
        is TeleportResult.InsufficientBalance ->
            "所持金が不足しています (必要: ${required.toDollarString()}, 所持: ${current.toDollarString()})".errorMessage()
        TeleportResult.TransactionFailed -> "料金の支払いに失敗しました".errorMessage()
        TeleportResult.TeleportFailed -> "テレポートに失敗しました".errorMessage()
    }
