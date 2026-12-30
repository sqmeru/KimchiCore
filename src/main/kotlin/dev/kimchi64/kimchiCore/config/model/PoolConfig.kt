package dev.kimchi64.kimchiCore.config.model

data class PoolConfig(
    val maximumSize: Int,
    val minimumIdle: Int,
    val idleTimeout: Long,
    val connectionTimeout: Long,
)
