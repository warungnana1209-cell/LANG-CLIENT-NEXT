package com.langclient.app.settings

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.langclient.app.R

class SettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_secondary)

        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<TextView>(R.id.tvPageTitle).text = "SETTINGS"
        findViewById<TextView>(R.id.tvPageBody).text = """
            GENERAL
            • Language: System / Engine supported
            • Orientation: Landscape locked

            GRAPHICS
            • Engine-dependent presets (configure after runtime verification)

            AUDIO
            • Master / Music / SFX (wired in Stage 12 DataStore)

            CONTROLS
            • Touch layout & HUD scaling (engine-dependent)

            ABOUT
            • Package: com.langclient.app
            • Sub-brand: LANG LABS
        """.trimIndent()
    }
}
