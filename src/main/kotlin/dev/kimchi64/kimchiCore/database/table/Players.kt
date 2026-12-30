package dev.kimchi64.kimchiCore.database.table

import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.javatime.datetime
import java.time.LocalDateTime

/**
 * プレイヤーデータの基本テーブル
 * 所持金と，主キーとなる UUID が格納される．
 */
object Players : Table("players") {
    val uuid = uuid("uuid")
    val balance = ulong("balance").default(0uL)
    val lastLoginAt = datetime("last_login_at").default(LocalDateTime.now())
    val createdAt = datetime("created_at").default(LocalDateTime.now())
    val updatedAt = datetime("updated_at").default(LocalDateTime.now())

    override val primaryKey = PrimaryKey(uuid)
}
