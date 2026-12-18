package com.langclient.app.loading

import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.langclient.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LoadingActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_loading)

        val ivBg = findViewById<ImageView>(R.id.ivBackground)
        val ivLogo = findViewById<ImageView>(R.id.ivLogo)
        val tvTask = findViewById<TextView>(R.id.tvTaskTitle)
        val tvDetail = findViewById<TextView>(R.id.tvStatusDetail)
        val tvPct = findViewById<TextView>(R.id.tvProgressPct)
        val pb = findViewById<ProgressBar>(R.id.pbLoading)

        fun updateStep(stepPct: Int, task: String, detail: String) {
            pb.progress = stepPct
            tvPct.text = "$stepPct%"
            tvTask.text = task
            tvDetail.text = detail
        }

        lifecycleScope.launch {
            updateStep(15, "Application initialization", "Starting LANG CLIENT...")

            val bgBitmap = withContext(Dispatchers.IO) {
                assets.open("backgrounds/lc_loading_bg.jpg").use { BitmapFactory.decodeStream(it) }
            }
            if (bgBitmap != null) ivBg.setImageBitmap(bgBitmap)
            updateStep(40, "Checking client files", "Loaded backgrounds/lc_loading_bg.jpg")

            val logoBitmap = withContext(Dispatchers.IO) {
                assets.open("branding/lc_logo.jpg").use { BitmapFactory.decodeStream(it) }
            }
            if (logoBitmap != null) ivLogo.setImageBitmap(logoBitmap)
            updateStep(70, "Checking game resources", "Loaded branding/lc_logo.jpg")

            val menuBgExists = withContext(Dispatchers.IO) {
                runCatching { assets.open("backgrounds/lc_main_menu_bg.jpg").close(); true }
                    .getOrDefault(false)
            }
            if (menuBgExists) {
                updateStep(100, "Ready", "Assets verified • Ready for Main Menu")
            } else {
                updateStep(85, "Checking game resources", "Missing backgrounds/lc_main_menu_bg.jpg")
            }
        }
    }
}
