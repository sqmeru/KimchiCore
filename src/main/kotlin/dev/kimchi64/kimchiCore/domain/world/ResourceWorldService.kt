package dev.kimchi64.kimchiCore.domain.world

import dev.kimchi64.kimchiCore.config.model.SpawnConfig
import dev.kimchi64.kimchiCore.config.model.WorldConfig
import dev.kimchi64.kimchiCore.domain.teleport.TeleportResult
import dev.kimchi64.kimchiCore.domain.teleport.TeleportService
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import java.util.concurrent.CompletableFuture
import java.util.logging.Logger

private const val NETHER_SCALE = 8
private const val END_PLATFORM_RADIUS = 2

/**
 * 移動できるワールドの種類
 *
 * @property id コマンドで指定する名前
 * @property displayName 表示名
 */
enum class WorldDestination(
    val id: String,
    val displayName: String,
) {
    LIFE("life", "生活ワールド"),
    RESOURCE("resource", "資源ワールド"),
    RESOURCE_NETHER("resource_nether", "資源ネザー"),
    RESOURCE_END("resource_end", "資源エンド"),
    ;

    val isResource: Boolean get() = this != LIFE
}

/**
 * ワールド間の移動結果
 */
sealed class WorldTravelResult {
    data class Teleported(
        val result: TeleportResult,
    ) : WorldTravelResult()

    data object WorldNotLoaded : WorldTravelResult()

    data object AlreadyThere : WorldTravelResult()

    data object Closed : WorldTravelResult()
}

/**
 * 生活ワールドと資源ワールドの間の移動を扱うクラス
 */
class ResourceWorldService(
    private val plugin: Plugin,
    private val worldConfig: WorldConfig,
    private val spawnConfig: SpawnConfig,
    private val teleportService: TeleportService,
    private val logger: Logger,
) {
    /**
     * リセット待ちで資源ワールドへの入場を止めているか
     */
    @Volatile
    var isClosed: Boolean = false
        private set

    /**
     * ワールドを取得する
     *
     * @return 読み込まれていない場合は null
     */
    fun worldOf(destination: WorldDestination): World? =
        plugin.server.findWorld(
            when (destination) {
                WorldDestination.LIFE -> worldConfig.life
                WorldDestination.RESOURCE -> worldConfig.resource
                WorldDestination.RESOURCE_NETHER -> worldConfig.resourceNether
                WorldDestination.RESOURCE_END -> worldConfig.resourceEnd
            },
        )

    /**
     * 読み込まれている資源ワールドの一覧
     */
    fun loadedResourceWorlds(): List<World> = WorldDestination.entries.filter { it.isResource }.mapNotNull { worldOf(it) }

    /**
     * ワールドを移動する
     */
    fun travel(
        player: Player,
        destination: WorldDestination,
    ): CompletableFuture<WorldTravelResult> {
        val world = worldOf(destination) ?: return completed(WorldTravelResult.WorldNotLoaded)
        if (destination.isResource && isClosed) return completed(WorldTravelResult.Closed)
        if (player.world == world) return completed(WorldTravelResult.AlreadyThere)

        return when (destination) {
            WorldDestination.LIFE -> teleport(player, spawnLocation(world, player))
            WorldDestination.RESOURCE_END ->
                prepare(Location(world, 100.5, 49.0, 0.5, 90f, 0f)) { center ->
                    buildPlatform(world, center, END_PLATFORM_RADIUS)
                    center
                }.thenCompose { teleport(player, it) }
            else -> prepare(entryPoint(player, world, destination), ::findSafeLocation).thenCompose { teleport(player, it) }
        }
    }

    /**
     * 生活ワールドのスポーン地点へ移動する
     */
    fun teleportToSpawn(player: Player): CompletableFuture<WorldTravelResult> {
        val world = worldOf(WorldDestination.LIFE) ?: return completed(WorldTravelResult.WorldNotLoaded)
        return teleport(player, spawnLocation(world, player))
    }

    /**
     * 資源ワールドへの入場を止め，中にいる全員をスポーン地点へ戻す
     */
    fun closeAndEvacuate() {
        isClosed = true
        val resourceWorlds = loadedResourceWorlds()
        // World#getPlayers only covers the calling region on Folia, so start from the global player list.
        plugin.server.onlinePlayers
            .filter { it.world in resourceWorlds }
            .forEach { teleportToSpawn(it) }
    }

    /**
     * [registered] に移動させるときの，安全な到着地点を求める
     *
     * @return 資源ワールド以外か，そのままで安全な場合は [registered]
     */
    fun safeArrival(registered: Location): CompletableFuture<Location> {
        if (registered.world !in loadedResourceWorlds()) return CompletableFuture.completedFuture(registered)
        return prepare(registered) { if (it.isSafeArrival()) it else findSafeLocation(it) }
    }

    private fun entryPoint(
        player: Player,
        world: World,
        destination: WorldDestination,
    ): Location {
        val from = player.location
        if (destination == WorldDestination.RESOURCE_NETHER && from.world == worldOf(WorldDestination.RESOURCE)) {
            return Location(world, from.x / NETHER_SCALE, from.y, from.z / NETHER_SCALE, from.yaw, from.pitch)
        }
        return world.spawnLocation
    }

    private fun spawnLocation(
        world: World,
        player: Player,
    ): Location {
        val rotation = player.location
        return Location(world, spawnConfig.x, spawnConfig.y, spawnConfig.z, rotation.yaw, rotation.pitch)
    }

    /**
     * テレポート先のチャンクを読み込み，そのリージョンのスレッドで [block] を実行する
     */
    private fun prepare(
        target: Location,
        block: (Location) -> Location,
    ): CompletableFuture<Location> {
        val prepared = CompletableFuture<Location>()
        target.world.getChunkAtAsync(target).whenComplete { _, error ->
            if (error != null) {
                prepared.completeExceptionally(error)
                return@whenComplete
            }
            plugin.server.regionScheduler.execute(plugin, target) {
                runCatching { block(target) }
                    .onSuccess(prepared::complete)
                    .onFailure(prepared::completeExceptionally)
            }
        }
        return prepared.whenComplete { _, error ->
            error?.let { logger.warning("Failed to prepare ${target.world.key}: ${it.message}") }
        }
    }

    private fun teleport(
        player: Player,
        location: Location,
    ): CompletableFuture<WorldTravelResult> =
        teleportService.executeTeleport(player, location).thenApply { WorldTravelResult.Teleported(it) }

    private fun completed(result: WorldTravelResult) = CompletableFuture.completedFuture(result)
}
