package org.lyralis.runeCore

import org.bukkit.Bukkit
import org.bukkit.plugin.java.JavaPlugin
import org.lyralis.runeCore.command.impl.RuneDiceCommand
import org.lyralis.runeCore.command.impl.RuneLogoutCommand
import org.lyralis.runeCore.command.impl.RuneMenuCommand
import org.lyralis.runeCore.command.impl.RunePayCommand
import org.lyralis.runeCore.command.impl.RunePlayTimeCommand
import org.lyralis.runeCore.command.impl.RunePlayerInfoCommand
import org.lyralis.runeCore.command.impl.RunePlayerListCommand
import org.lyralis.runeCore.command.impl.RuneShopCommand
import org.lyralis.runeCore.command.impl.RuneTrashCommand
import org.lyralis.runeCore.command.impl.RuneWorldCommand
import org.lyralis.runeCore.command.impl.money.RuneMoneyCommand
import org.lyralis.runeCore.command.impl.teleport.RuneTpaCommand
import org.lyralis.runeCore.command.impl.teleport.RuneTpcCommand
import org.lyralis.runeCore.command.impl.teleport.RuneTppCommand
import org.lyralis.runeCore.command.impl.warp.RuneWarpCommand
import org.lyralis.runeCore.command.register.CommandRegistry
import org.lyralis.runeCore.component.actionbar.ActionBarManager
import org.lyralis.runeCore.config.ConfigManager
import org.lyralis.runeCore.database.DatabaseManager
import org.lyralis.runeCore.database.repository.PlayerRepository
import org.lyralis.runeCore.database.repository.StatsRepository
import org.lyralis.runeCore.database.repository.WarpPointRepository
import org.lyralis.runeCore.domain.money.MoneyService
import org.lyralis.runeCore.domain.player.PlayerService
import org.lyralis.runeCore.domain.teleport.TeleportCostCalculator
import org.lyralis.runeCore.domain.teleport.TeleportRequestManager
import org.lyralis.runeCore.domain.teleport.TeleportService
import org.lyralis.runeCore.gui.cache.PlayerHeadCacheCleanupTask
import org.lyralis.runeCore.gui.cache.PlayerHeadCacheManager
import org.lyralis.runeCore.gui.impl.shop.ShopMainGui
import org.lyralis.runeCore.listener.ShopChatInputListener
import org.lyralis.runeCore.listener.TrashInventoryListener
import org.lyralis.runeCore.listener.player.PlayerLoginListener
import org.lyralis.runeCore.listener.player.PlayerPresenceListener
import org.lyralis.runeCore.listener.player.PlayerRewardListener
import org.lyralis.runeCore.listener.player.PlayerWorldTeleportListener
import xyz.xenondevs.invui.InvUI

class RuneCore : JavaPlugin() {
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

        ActionBarManager.initialize(this)

        CommandRegistry(this)
            .register(RuneMoneyCommand(moneyService))
            .register(RuneDiceCommand())
            .register(RuneLogoutCommand())
            .register(RuneMenuCommand(moneyService))
            .register(RunePayCommand(moneyService))
            .register(RunePlayerInfoCommand(playerService))
            .register(RunePlayerListCommand())
            .register(RunePlayTimeCommand())
            .register(RuneShopCommand(shopMainGui))
            .register(RuneTrashCommand())
            .register(RuneTppCommand(teleportRequestManager, teleportCostCalculator, moneyService))
            .register(RuneTpaCommand(teleportRequestManager, teleportService, moneyService))
            .register(RuneTpcCommand(teleportRequestManager))
            .register(
                RuneWarpCommand(
                    warpPointRepository,
                    teleportService,
                    teleportCostCalculator,
                    moneyService,
                    config.teleport,
                ),
            ).register(
                RuneWorldCommand(
                    config.world,
                    teleportService,
                    moneyService,
                    config.teleport.costs.crossWorldBaseCost,
                ),
            ).registerAll(lifecycleManager)

        server.pluginManager.registerEvents(PlayerRewardListener(playerService, moneyService), this)
        server.pluginManager.registerEvents(PlayerLoginListener(playerService, logger), this)
        server.pluginManager.registerEvents(PlayerPresenceListener(moneyService), this)
        server.pluginManager.registerEvents(
            PlayerWorldTeleportListener(),
            this,
        )
        server.pluginManager.registerEvents(TrashInventoryListener(this, moneyService), this)
        server.pluginManager.registerEvents(ShopChatInputListener(this, moneyService, shopMainGui), this)

        headCacheCleanupTask = PlayerHeadCacheCleanupTask(this, logger)
        headCacheCleanupTask.start()

        logger.info("RuneCore enabled.")
    }

    override fun onDisable() {
        if (::teleportRequestManager.isInitialized) {
            teleportRequestManager.stop()
        }

        if (::databaseManager.isInitialized) {
            databaseManager.disconnect()
        }

        ActionBarManager.shutdown()

        playerService.clearAllCache()

        PlayerHeadCacheManager.clearAllCache()

        if (::headCacheCleanupTask.isInitialized) {
            headCacheCleanupTask.stop()
        }

        logger.info("RuneCore disabled.")
    }
}
