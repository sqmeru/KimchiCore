package dev.kimchi64.kimchiCore.domain.world

import org.bukkit.NamespacedKey
import org.bukkit.Server
import org.bukkit.World

/**
 * ワールド名（`world`）またはキー（`minecraft:shigen`）からワールドを取得する
 *
 * データパックで追加したディメンションはキーで指定する．
 */
fun Server.findWorld(nameOrKey: String): World? = getWorld(nameOrKey) ?: NamespacedKey.fromString(nameOrKey)?.let { getWorld(it) }
