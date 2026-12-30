package dev.kimchi64.kimchiCore.config.model

data class Config(
    val plugin: PluginConfig,
    val database: DatabaseConfig,
    val teleport: TeleportConfig = TeleportConfig(),
    val world: WorldConfig,
)
