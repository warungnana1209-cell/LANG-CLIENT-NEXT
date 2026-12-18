package com.langclient.app.download

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.langclient.app.R
import java.io.File

class DownloadActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_secondary)

        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<TextView>(R.id.tvPageTitle).text = "DOWNLOAD MANAGER"

        val manager = ResourceDownloadManager()
        val stagedZip = File("/data/data/com.termux/files/home/lc_stage/ro.alyn_sampmobile.game.zip")
        val report = manager.verifyLocalFile(stagedZip)

        findViewById<TextView>(R.id.tvPageBody).text = """
            Staging Verification
            • Path: ${stagedZip.path}
            • Exists: ${report.exists}
            • Size: ${report.sizeBytes} bytes
            • Status: ${report.message}
            • SHA-256: ${report.sha256 ?: "N/A"}

            Policy: HTTPS only, checksum required before activation, no arbitrary binary execution.
        """.trimIndent()
    }
}
