package com.langclient.app.bridge

enum class GameState {
    UNINITIALIZED,
    READY,
    RUNNING,
    PAUSED,
    STOPPED,
    ERROR
}

interface GameBridge {
    fun initializeEngine(): Boolean
    fun startGame(host: String, port: Int, nickname: String): Boolean
    fun stopGame()
    fun pauseGame()
    fun resumeGame()
    fun getGameState(): GameState
}

class NativeGameBridge : GameBridge {
    private var libraryLoaded = false
    private var state = GameState.UNINITIALIZED

    init {
        libraryLoaded = runCatching {
            System.loadLibrary("langclient_bridge")
            true
        }.getOrDefault(false)
    }

    override fun initializeEngine(): Boolean {
        if (!libraryLoaded) {
            state = GameState.ERROR
            return false
        }
        val ok = runCatching { nativeInit() }.getOrDefault(false)
        state = if (ok) GameState.READY else GameState.ERROR
        return ok
    }

    override fun startGame(host: String, port: Int, nickname: String): Boolean {
        if (state != GameState.READY && state != GameState.STOPPED) return false
        val ok = runCatching { nativeStart(host, port, nickname) }.getOrDefault(false)
        state = if (ok) GameState.RUNNING else GameState.ERROR
        return ok
    }

    override fun stopGame() {
        if (libraryLoaded) runCatching { nativeStop() }
        state = GameState.STOPPED
    }

    override fun pauseGame() {
        if (libraryLoaded) runCatching { nativePause() }
        if (state == GameState.RUNNING) state = GameState.PAUSED
    }

    override fun resumeGame() {
        if (libraryLoaded) runCatching { nativeResume() }
        if (state == GameState.PAUSED) state = GameState.RUNNING
    }

    override fun getGameState(): GameState = state

    private external fun nativeInit(): Boolean
    private external fun nativeStart(host: String, port: Int, nickname: String): Boolean
    private external fun nativeStop()
    private external fun nativePause()
    private external fun nativeResume()
}
