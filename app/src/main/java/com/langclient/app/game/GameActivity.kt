package com.langclient.app.game

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.langclient.app.R
import com.langclient.app.bridge.NativeGameBridge

class GameActivity : AppCompatActivity() {

    private val bridge by lazy { NativeGameBridge() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_secondary)

        val host = intent.getStringExtra("lc_host") ?: "127.0.0.1"
        val port = intent.getIntExtra("lc_port", 7777)
        val nick = intent.getStringExtra("lc_nick") ?: "Player"

        findViewById<Button>(R.id.btnBack).setOnClickListener {
            bridge.stopGame()
            finish()
        }

        val initOk = bridge.initializeEngine()
        val started = if (initOk) bridge.startGame(host, port, nick) else false

        findViewById<TextView>(R.id.tvPageTitle).text = "GAME RUNTIME BRIDGE"
        findViewById<TextView>(R.id.tvPageBody).text = """
            Target: $host:$port ($nick)
            Native lib loaded & init: $initOk
            Start requested: $started
            Bridge state: ${bridge.getGameState()}

            Note: Attach verified GTA SA / SA-MP libraries in Stage 10 before live play.
        """.trimIndent()
    }

    override fun onPause() {
        super.onPause()
        bridge.pauseGame()
    }

    override fun onResume() {
        super.onResume()
        bridge.resumeGame()
    }

    override fun onDestroy() {
        bridge.stopGame()
        super.onDestroy()
    }
}
