package com.langclient.core.common

object LauncherContracts {
    const val LOCKED_ENGINE_PACKAGE = "ru.unisamp_mobile.game"
    const val DEFAULT_HOST = "127.0.0.1"
    const val DEFAULT_PORT = 7777
    const val PREF_NAME = "lc_prefs"
}

data class ProfileConfig(
    val nickname: String,
    val fpsLimit: Int,
    val autoReconnect: Boolean,
    val voiceEnabled: Boolean
)

sealed class LaunchResult {
    data class Ready(val host: String, val port: Int, val nickname: String) : LaunchResult()
    data class Blocked(val reason: String) : LaunchResult()
}
