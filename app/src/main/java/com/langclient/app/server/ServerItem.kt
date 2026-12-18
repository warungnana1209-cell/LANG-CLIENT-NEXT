package com.langclient.app.server

enum class ServerStatus {
    ONLINE, OFFLINE, MAINTENANCE, COMING_SOON, WHITELIST
}

data class ServerItem(
    val id: String,
    val name: String,
    val category: String,
    val host: String,
    val port: Int,
    val status: ServerStatus,
    val currentPlayers: Int,
    val maxPlayers: Int,
    val requiresWhitelist: Boolean = false,
    val isDevDemo: Boolean = true
)
