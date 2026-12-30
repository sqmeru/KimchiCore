package dev.kimchi64.kimchiCore.command.annotation

import dev.kimchi64.kimchiCore.permission.Permission
import kotlin.reflect.KClass

/**
 * コマンド実行をパーミッションで制限する場合のアノテーション
 *
 * @property value 必要な Permission クラス
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class CommandPermission(
    val value: KClass<out Permission>,
)
