package dev.kimchi64.kimchiCore.config.model

/**
 * 各ワールドの名前またはキー
 */
data class WorldConfig(
    val life: String = "world",
    val resource: String = "minecraft:shigen",
    val resourceNether: String = "minecraft:shigen_nether",
    val resourceEnd: String = "minecraft:shigen_end",
    val keepInventory: Boolean = true,
    val resourceBorderRadius: Int = 0,
    val resourcePvp: Boolean = false,
)

/**
 * 生活ワールドのスポーン地点
 */
data class SpawnConfig(
    val x: Double = -47.5,
    val y: Double = 65.0,
    val z: Double = 16.5,
)
