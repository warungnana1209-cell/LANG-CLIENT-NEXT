package com.langclient.game.bridge

import com.langclient.core.common.LauncherContracts

object NativeEngineBridge {
    private var libraryLoaded = false

    init {
        try {
            System.loadLibrary("langclient_native")
            libraryLoaded = true
        } catch (_: UnsatisfiedLinkError) {
            libraryLoaded = false
        }
    }

    fun isAvailable(): Boolean = libraryLoaded

    fun prepareSession(host: String, port: Int, nickname: String, fpsLimit: Int): Boolean {
        if (!libraryLoaded) return false
        val okInit = nativeInit(LauncherContracts.LOCKED_ENGINE_PACKAGE, fpsLimit)
        return okInit && nativeConnect(host, port, nickname)
    }

    fun cleanupSession() {
        if (libraryLoaded) nativeDisconnectAndCleanup()
    }

    fun abi(): String = if (libraryLoaded) nativeAbiInfo() else "unavailable"

    private external fun nativeInit(packageName: String, fpsLimit: Int): Boolean
    private external fun nativeConnect(host: String, port: Int, nickname: String): Boolean
    private external fun nativeDisconnectAndCleanup()
    private external fun nativeAbiInfo(): String
}
