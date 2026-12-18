package com.langclient.app.server

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.langclient.app.R
import com.langclient.app.navigation.LcRoutes

class ServerDetailActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_secondary)

        val serverId = intent.getStringExtra(LcRoutes.EXTRA_SERVER_ID) ?: "unknown"
        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<TextView>(R.id.tvPageTitle).text = "SERVER DETAILS"
        findViewById<TextView>(R.id.tvPageBody).text = """
            Selected Server ID: $serverId
            Mode: DEVELOPMENT MODE
            Live ping, whitelist, and rules sync will bind to backend repository in Stage 7.
        """.trimIndent()
    }
}
