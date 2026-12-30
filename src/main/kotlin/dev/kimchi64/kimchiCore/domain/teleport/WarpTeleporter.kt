package dev.kimchi64.kimchiCore.domain.teleport

import dev.kimchi64.kimchiCore.component.message.infoMessage
import dev.kimchi64.kimchiCore.domain.world.ResourceWorldService
import org.bukkit.Location
import org.bukkit.entity.Player

/**
 * ワープポイントへの移動を扱うクラス
 */
class WarpTeleporter(
    private val resourceWorldService: ResourceWorldService,
    private val teleportService: TeleportService,
) {
    /**
     * ワープポイントへ移動させ，結果をプレイヤーに伝える
     *
     * 資源ワールドはリセットで地形が変わるため，登録した場所が安全でなければ近くの安全な場所へ移動させる．
     */
    fun teleport(
        player: Player,
        warpName: String,
        registered: Location,
        cost: ULong,
    ) {
        resourceWorldService
            .safeArrival(registered)
            .thenCompose { arrival ->
                teleportService.executeTeleport(player, arrival, cost).thenAccept { result ->
                    player.sendMessage(result.toMessage(warpName, cost))
                    if (result is TeleportResult.Success && arrival != registered) {
                        player.sendMessage("登録した場所が安全ではないため，近くの安全な場所に移動しました".infoMessage())
                    }
                }
            }.exceptionally {
                player.sendMessage(TeleportResult.TeleportFailed.toMessage(warpName, cost))
                null
            }
    }
}
