package dev.kimchi64.kimchiCore.config.model

data class PluginConfig(
    val motd: List<String> = listOf(" --- Welcome to KimchiCore! --- "),
    val firstMotd: List<String> = listOf("KimchiCore へようこそ!"),
    val tutorialDollar: Long = 1000,
)
