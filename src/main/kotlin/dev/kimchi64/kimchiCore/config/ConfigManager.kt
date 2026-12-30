package dev.kimchi64.kimchiCore.config

import dev.kimchi64.kimchiCore.config.model.Config
import dev.kimchi64.kimchiCore.config.model.DatabaseConfig
import dev.kimchi64.kimchiCore.config.model.DistanceTier
import dev.kimchi64.kimchiCore.config.model.PluginConfig
import dev.kimchi64.kimchiCore.config.model.PoolConfig
import dev.kimchi64.kimchiCore.config.model.ResetAction
import dev.kimchi64.kimchiCore.config.model.ResetConfig
import dev.kimchi64.kimchiCore.config.model.RestartConfig
import dev.kimchi64.kimchiCore.config.model.SpawnConfig
import dev.kimchi64.kimchiCore.config.model.TeleportConfig
import dev.kimchi64.kimchiCore.config.model.TeleportCostConfig
import dev.kimchi64.kimchiCore.config.model.WorldConfig
import org.bukkit.configuration.file.FileConfiguration
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZoneId

object ConfigManager {
    private var pluginConfig: Config? = null

    /**
     * コンフィグを読み込みます．
     *
     * @param config Spigot/Paper API の Config [FileConfiguration]
     * @return [Config] KimchiCore の内部で使用するコンフィグのモデル
     */
    fun load(config: FileConfiguration): Config {
        val loaded =
            Config(
                plugin =
                    PluginConfig(
                        motd = config.getStringList("plugin.motd"),
                        firstMotd = config.getStringList("plugin.noKnownPlayers.firstMotd"),
                        tutorialDollar = config.getLong("plugin.noKnownPlayers.tutorialDollar"),
                    ),
                database =
                    DatabaseConfig(
                        host = config.getString("database.host")!!,
                        port = config.getInt("database.port"),
                        name = config.getString("database.name")!!,
                        username = config.getString("database.username")!!,
                        password = config.getString("database.password")!!,
                        pool =
                            PoolConfig(
                                maximumSize = config.getInt("database.pool.maximumSize", 10),
                                minimumIdle = config.getInt("database.pool.minimumIdle", 2),
                                idleTimeout = config.getLong("database.pool.idleTimeout", 60000),
                                connectionTimeout = config.getLong("database.pool.connectionTimeout", 30000),
                            ),
                    ),
                teleport = loadTeleportConfig(config),
                world = loadWorldConfig(config),
                spawn = loadSpawnConfig(config),
                restart = loadRestartConfig(config),
                reset = loadResetConfig(config),
            )

        pluginConfig = loaded
        return loaded
    }

    /**
     * コンフィグを取得します．このメソッドを呼び出すには [dev.kimchi64.kimchiCore.KimchiCore] で初期化処理を済ましておく必要があります．
     *
     *
     *
     * ```
     * private val config = ConfigManager.get()
     * ```
     *
     *
     * @return [Config] KimchiCore の内部で使用するコンフィグデータ
     * @throws [IllegalStateException] コンフィグの初期化処理がされておらず，コンフィグファイルが読み込まれていない場合にスローされます．先に [load] を実行する必要があります．
     */
    fun get(): Config = pluginConfig ?: throw IllegalStateException("Config not loaded yet")

    private fun loadTeleportConfig(config: FileConfiguration): TeleportConfig {
        val requestTimeoutSeconds = config.getLong("teleport.requestTimeoutSeconds", 60)
        val defaultWarpSlots = config.getInt("teleport.defaultWarpSlots", 3)

        val maxCost = config.getLong("teleport.costs.maxCost", 1000).toULong()
        val crossWorldBaseCost = config.getLong("teleport.costs.crossWorldBaseCost", 500).toULong()

        val xtpCost = config.getLong("teleport.costs.xtp", 500).coerceAtLeast(0).toULong()

        val distanceTiers =
            loadDistanceTiers(config, "teleport.costs.distanceTiers")
                ?: TeleportCostConfig.defaultDistanceTiers()
        val crossWorldDistanceTiers =
            loadDistanceTiers(config, "teleport.costs.crossWorldDistanceTiers")
                ?: TeleportCostConfig.defaultCrossWorldDistanceTiers()

        return TeleportConfig(
            requestTimeoutSeconds = requestTimeoutSeconds,
            defaultWarpSlots = defaultWarpSlots,
            costs =
                TeleportCostConfig(
                    maxCost = maxCost,
                    crossWorldBaseCost = crossWorldBaseCost,
                    xtpCost = xtpCost,
                    distanceTiers = distanceTiers,
                    crossWorldDistanceTiers = crossWorldDistanceTiers,
                ),
        )
    }

    private fun loadDistanceTiers(
        config: FileConfiguration,
        path: String,
    ): List<DistanceTier>? {
        val section = config.getConfigurationSection(path) ?: return null
        return section
            .getKeys(false)
            .mapNotNull { key ->
                val tierSection = section.getConfigurationSection(key) ?: return@mapNotNull null
                DistanceTier(
                    minDistance = tierSection.getDouble("min", 0.0),
                    maxDistance = tierSection.getDouble("max", Double.MAX_VALUE),
                    cost = tierSection.getLong("cost", 0).toULong(),
                )
            }.sortedBy { it.minDistance }
    }

    private fun loadWorldConfig(config: FileConfiguration): WorldConfig {
        val defaults = WorldConfig()
        return WorldConfig(
            life = config.getString("world.life") ?: defaults.life,
            resource = config.getString("world.resource") ?: defaults.resource,
            resourceNether = config.getString("world.resourceNether") ?: defaults.resourceNether,
            resourceEnd = config.getString("world.resourceEnd") ?: defaults.resourceEnd,
            keepInventory = config.getBoolean("world.keepInventory", defaults.keepInventory),
            resourceBorderRadius = config.getInt("world.resourceBorderRadius", defaults.resourceBorderRadius),
            resourcePvp = config.getBoolean("world.resourcePvp", defaults.resourcePvp),
        )
    }

    private fun loadSpawnConfig(config: FileConfiguration): SpawnConfig {
        val defaults = SpawnConfig()
        return SpawnConfig(
            x = config.getDouble("spawn.x", defaults.x),
            y = config.getDouble("spawn.y", defaults.y),
            z = config.getDouble("spawn.z", defaults.z),
        )
    }

    private fun loadRestartConfig(config: FileConfiguration): RestartConfig {
        val defaults = RestartConfig()
        return RestartConfig(
            enabled = config.getBoolean("restart.enabled", defaults.enabled),
            time = config.getString("restart.time")?.let(LocalTime::parse) ?: defaults.time,
            timezone = config.getString("restart.timezone")?.let(ZoneId::of) ?: defaults.timezone,
            warnMinutes = config.getIntegerList("restart.warnMinutes"),
            warnSeconds = config.getIntegerList("restart.warnSeconds"),
            countdownSeconds = config.getInt("restart.countdownSeconds", defaults.countdownSeconds),
        )
    }

    private fun loadResetConfig(config: FileConfiguration): ResetConfig {
        val defaults = ResetConfig()
        return ResetConfig(
            enabled = config.getBoolean("resourceReset.enabled", defaults.enabled),
            day = config.getString("resourceReset.day")?.let { DayOfWeek.valueOf(it.uppercase()) } ?: defaults.day,
            time = config.getString("resourceReset.time")?.let(LocalTime::parse) ?: defaults.time,
            action = config.getString("resourceReset.action")?.let { ResetAction.valueOf(it.uppercase()) } ?: defaults.action,
        )
    }
}
