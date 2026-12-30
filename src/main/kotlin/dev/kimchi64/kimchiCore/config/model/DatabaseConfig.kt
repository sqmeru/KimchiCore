package dev.kimchi64.kimchiCore.config.model

data class DatabaseConfig(
    val host: String,
    val port: Int,
    val name: String,
    val username: String,
    val password: String,
    val pool: PoolConfig,
)
