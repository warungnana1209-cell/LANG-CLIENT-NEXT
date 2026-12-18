package com.langclient.app.news

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.langclient.app.R
import com.langclient.app.navigation.LcRoutes

class NewsDetailActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_secondary)

        val title = intent.getStringExtra(LcRoutes.EXTRA_TITLE) ?: "NEWS"
        val body = intent.getStringExtra(LcRoutes.EXTRA_BODY) ?: ""
        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<TextView>(R.id.tvPageTitle).text = title
        findViewById<TextView>(R.id.tvPageBody).text = body
    }
}
