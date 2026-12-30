package dev.kimchi64.kimchiCore.permission

import org.bukkit.entity.Player

/**
 * プレイヤーの権限を定義するシールドクラス．
 * これらは node という Paper (Spigot/Bukkit) で扱われる文字列の権限ノードを各種持つ．
 */
sealed class Permission(
    val node: String,
) {
    sealed class Role(
        node: String,
    ) : Permission(node) {
        object Player : Role("kimchicore.role.player")

        object Admin : Role("kimchicore.role.admin")
    }

    sealed class Basic(
        node: String,
    ) : Permission(node)

    sealed class Admin(
        node: String,
    ) : Permission(node) {
        object MoneyCommand : Admin("kimchicore.player.admin.command.money")

        object MoneySetCommand : Admin("kimchicore.player.admin.command.money.set")

        object MoneyAddCommand : Admin("kimchicore.player.admin.command.money.add")

        object MoneyReduceCommand : Admin("kimchicore.player.admin.command.money.reduce")

        object WarpAddPoint : Admin("kimchicore.player.admin.command.warp.addpoint")
    }

    fun has(player: Player): Boolean = player.hasPermission(node)
}
