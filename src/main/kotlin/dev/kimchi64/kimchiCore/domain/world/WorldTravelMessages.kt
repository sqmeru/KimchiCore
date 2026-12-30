package dev.kimchi64.kimchiCore.domain.world

import dev.kimchi64.kimchiCore.component.message.errorMessage
import dev.kimchi64.kimchiCore.domain.teleport.toMessage
import net.kyori.adventure.text.Component

/**
 * 移動結果をプレイヤー向けのメッセージに変換する
 */
fun WorldTravelResult.toMessage(destination: WorldDestination): Component =
    when (this) {
        is WorldTravelResult.Teleported -> result.toMessage(destination.displayName)
        WorldTravelResult.WorldNotLoaded -> "${destination.displayName}が読み込まれていません．運営に連絡してください".errorMessage()
        WorldTravelResult.AlreadyThere -> "既に${destination.displayName}にいます".errorMessage()
        WorldTravelResult.Closed -> "資源ワールドはリセット待ちのため入場できません".errorMessage()
    }
