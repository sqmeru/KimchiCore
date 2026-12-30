package dev.kimchi64.kimchiCore

import dev.kimchi64.kimchiCore.command.impl.KimchiDiceCommand
import dev.kimchi64.kimchiCore.command.impl.KimchiLogoutCommand
import dev.kimchi64.kimchiCore.command.impl.KimchiMenuCommand
import dev.kimchi64.kimchiCore.command.impl.KimchiPayCommand
import dev.kimchi64.kimchiCore.command.impl.KimchiPlayTimeCommand
import dev.kimchi64.kimchiCore.command.impl.KimchiPlayerInfoCommand
import dev.kimchi64.kimchiCore.command.impl.KimchiPlayerListCommand
import dev.kimchi64.kimchiCore.command.impl.KimchiShigenCommand
import dev.kimchi64.kimchiCore.command.impl.KimchiShopCommand
import dev.kimchi64.kimchiCore.command.impl.KimchiSpawnCommand
import dev.kimchi64.kimchiCore.command.impl.KimchiTrashCommand
import dev.kimchi64.kimchiCore.command.impl.KimchiWorldCommand
import dev.kimchi64.kimchiCore.command.impl.money.KimchiMoneyCommand
import dev.kimchi64.kimchiCore.command.impl.teleport.KimchiTpaCommand
import dev.kimchi64.kimchiCore.command.impl.teleport.KimchiTpcCommand
import dev.kimchi64.kimchiCore.command.impl.teleport.KimchiTppCommand
import dev.kimchi64.kimchiCore.command.impl.teleport.KimchiXtpCommand
import dev.kimchi64.kimchiCore.command.impl.warp.KimchiWarpCommand
import dev.kimchi64.kimchiCore.command.register.CommandRegistry
import dev.kimchi64.kimchiCore.component.actionbar.ActionBarManager
import dev.kimchi64.kimchiCore.config.ConfigManager
import dev.kimchi64.kimchiCore.database.DatabaseManager
import dev.kimchi64.kimchiCore.database.repository.PlayerRepository
import dev.kimchi64.kimchiCore.database.repository.StatsRepository
import dev.kimchi64.kimchiCore.database.repository.WarpPointRepository
import dev.kimchi64.kimchiCore.domain.money.MoneyService
import dev.kimchi64.kimchiCore.domain.player.PlayerService
import dev.kimchi64.kimchiCore.domain.teleport.TeleportCostCalculator
import dev.kimchi64.kimchiCore.domain.teleport.TeleportRequestManager
import dev.kimchi64.kimchiCore.domain.teleport.TeleportService
import dev.kimchi64.kimchiCore.domain.teleport.WarpTeleporter
import dev.kimchi64.kimchiCore.domain.world.ResetStateStore
import dev.kimchi64.kimchiCore.domain.world.ResourceSeedStore
import dev.kimchi64.kimchiCore.domain.world.ResourceWorldService
import dev.kimchi64.kimchiCore.domain.world.ServerRestartTask
import dev.kimchi64.kimchiCore.domain.world.applyWorldRules
import dev.kimchi64.kimchiCore.gui.cache.PlayerHeadCacheCleanupTask
import dev.kimchi64.kimchiCore.gui.cache.PlayerHeadCacheManager
import dev.kimchi64.kimchiCore.gui.impl.shop.ShopMainGui
import dev.kimchi64.kimchiCore.listener.ShopChatInputListener
import dev.kimchi64.kimchiCore.listener.TrashInventoryListener
import dev.kimchi64.kimchiCore.listener.player.PlayerLoginListener
import dev.kimchi64.kimchiCore.listener.player.PlayerPresenceListener
import dev.kimchi64.kimchiCore.listener.player.PlayerRewardListener
import dev.kimchi64.kimchiCore.listener.player.PlayerWorldTeleportListener
import dev.kimchi64.kimchiCore.listener.player.ResourceWorldLogoutListener
import org.bukkit.Bukkit
import org.bukkit.plugin.java.JavaPlugin
import xyz.xenondevs.invui.InvUI
import java.time.Clock
import java.time.LocalDateTime

class KimchiCore : JavaPlugin() {
    private lateinit var databaseManager: DatabaseManager
    private lateinit var playerRepository: PlayerRepository
    private lateinit var statsRepository: StatsRepository
    private lateinit var playerService: PlayerService
    private lateinit var moneyService: MoneyService
    private lateinit var headCacheCleanupTask: PlayerHeadCacheCleanupTask
    private lateinit var shopMainGui: ShopMainGui
    private lateinit var warpPointRepository: WarpPointRepository
    private lateinit var teleportRequestManager: TeleportRequestManager
    private lateinit var teleportCostCalculator: TeleportCostCalculator
    private lateinit var teleportService: TeleportService
    private lateinit var resourceWorldService: ResourceWorldService
    private lateinit var serverRestartTask: ServerRestartTask

    override fun onEnable() {
        InvUI.getInstance().setPlugin(this)

        saveDefaultConfig()
        val config = ConfigManager.load(config)

        databaseManager = DatabaseManager(config.database, logger)
        try {
            databaseManager.connect()
        } catch (e: Exception) {
            logger.severe("Failed to connect to database. Shutting down...: ${e.message}")
            Bukkit.shutdown()
            return
        }

        playerRepository = PlayerRepository()
        statsRepository = StatsRepository()

        playerService = PlayerService(playerRepository, statsRepository, logger)
        moneyService = MoneyService(playerService, logger)
        shopMainGui = ShopMainGui(moneyService)

        warpPointRepository = WarpPointRepository()
        teleportCostCalculator = TeleportCostCalculator(config.teleport.costs)
        teleportService = TeleportService(moneyService, logger)
        teleportRequestManager = TeleportRequestManager(this, config.teleport.requestTimeoutSeconds)
        teleportRequestManager.start()

        resourceWorldService = ResourceWorldService(this, config.world, config.spawn, teleportService, logger)
        applyWorldRules(this, config.world, resourceWorldService)
        val resetStateStore = ResetStateStore(dataPath, logger)
        val lastReset = resetStateStore.loadLastReset(LocalDateTime.now(config.restart.timezone))
        serverRestartTask =
            ServerRestartTask(
                plugin = this,
                restart = config.restart,
                reset = config.reset,
                resourceWorldService = resourceWorldService,
                stateStore = resetStateStore,
                seedStore = ResourceSeedStore(dataPath, logger),
                clock = Clock.system(config.restart.timezone),
                logger = logger,
            )
        serverRestartTask.start()

        ActionBarManager.initialize(this)

        CommandRegistry(this)
            .register(KimchiMoneyCommand(moneyService))
            .register(KimchiDiceCommand())
            .register(KimchiLogoutCommand())
            .register(KimchiMenuCommand(moneyService))
            .register(KimchiPayCommand(moneyService))
            .register(KimchiPlayerInfoCommand(playerService))
            .register(KimchiPlayerListCommand())
            .register(KimchiPlayTimeCommand())
            .register(KimchiShopCommand(shopMainGui))
            .register(KimchiTrashCommand())
            .register(KimchiTppCommand(teleportRequestManager, teleportCostCalculator, moneyService))
            .register(KimchiTpaCommand(teleportRequestManager, teleportService, moneyService))
            .register(KimchiTpcCommand(teleportRequestManager))
            .register(KimchiXtpCommand(teleportService, config.teleport.costs.xtpCost))
            .register(
                KimchiWarpCommand(
                    warpPointRepository,
                    WarpTeleporter(resourceWorldService, teleportService),
                    teleportCostCalculator,
                    moneyService,
                    config.teleport,
                ),
            ).register(KimchiWorldCommand(resourceWorldService))
            .register(KimchiShigenCommand(resourceWorldService))
            .register(KimchiSpawnCommand(resourceWorldService))
            .registerAll(lifecycleManager)

        server.pluginManager.registerEvents(PlayerRewardListener(playerService, moneyService), this)
        server.pluginManager.registerEvents(PlayerLoginListener(playerService, logger), this)
        server.pluginManager.registerEvents(PlayerPresenceListener(moneyService), this)
        server.pluginManager.registerEvents(
            PlayerWorldTeleportListener(resourceWorldService),
            this,
        )
        server.pluginManager.registerEvents(ResourceWorldLogoutListener(this, resourceWorldService, lastReset), this)
        server.pluginManager.registerEvents(TrashInventoryListener(this, moneyService), this)
        server.pluginManager.registerEvents(ShopChatInputListener(this, moneyService, shopMainGui), this)

        headCacheCleanupTask = PlayerHeadCacheCleanupTask(this, logger)
        headCacheCleanupTask.start()

        logger.info("KimchiCore enabled.")
    }

    override fun onDisable() {
        if (::serverRestartTask.isInitialized) {
            serverRestartTask.stop()
        }

        if (::teleportRequestManager.isInitialized) {
            teleportRequestManager.stop()
        }

        if (::databaseManager.isInitialized) {
            databaseManager.disconnect()
        }

        ActionBarManager.shutdown()

        if (::playerService.isInitialized) {
            playerService.clearAllCache()
        }

        PlayerHeadCacheManager.clearAllCache()

        if (::headCacheCleanupTask.isInitialized) {
            headCacheCleanupTask.stop()
        }

        logger.info("KimchiCore disabled.")
    }
}
