package com.langclient.app.menu

import android.graphics.BitmapFactory
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.langclient.app.download.DownloadActivity
import com.langclient.app.navigation.LcRoutes
import com.langclient.app.news.NewsDetailActivity
import com.langclient.app.server.ServerDetailActivity
import com.langclient.app.settings.SettingsActivity
import com.langclient.app.game.GameActivity
import com.langclient.app.R
import com.langclient.app.news.NewsItem
import com.langclient.app.server.ServerItem
import com.langclient.app.server.ServerStatus

class MainActivity : AppCompatActivity() {

    private var selectedServer: ServerItem? = null
    private var isLaunching = false

    private val devServers = listOf(
        ServerItem("lc-dev-1", "LANG RP [DEV MODE]", "Roleplay", "127.0.0.1", 7777, ServerStatus.ONLINE, 0, 500, isDevDemo = true),
        ServerItem("lc-dev-2", "LANG Freeroam [DEV MODE]", "Freeroam", "127.0.0.1", 7778, ServerStatus.MAINTENANCE, 0, 200, isDevDemo = true)
    )

    private val devNews = listOf(
        NewsItem("n1", "Stage 5 Main Menu", "3-column landscape UI wired with LC assets.", "2026-12-18", "DEV"),
        NewsItem("n2", "Engine Bridge Pending", "Attach verified SA-MP runtime before live connect.", "2026-12-18", "SYSTEM")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val ivBg = findViewById<ImageView>(R.id.ivMainBg)
        val ivLogo = findViewById<ImageView>(R.id.ivMainLogo)
        val rvServers = findViewById<RecyclerView>(R.id.rvServers)
        val rvNews = findViewById<RecyclerView>(R.id.rvNews)
        val btnPlay = findViewById<Button>(R.id.btnPlay)
        val btnRefresh = findViewById<Button>(R.id.btnRefreshServers)
        val tvPlayState = findViewById<TextView>(R.id.tvPlayState)
        val btnSettings = findViewById<Button>(R.id.btnSettings)
        val btnDownloads = findViewById<Button>(R.id.btnDownloads)

        btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        btnDownloads.setOnClickListener {
            startActivity(Intent(this, DownloadActivity::class.java))
        }

        runCatching {
            assets.open("backgrounds/lc_main_menu_bg.jpg").use { ivBg.setImageBitmap(BitmapFactory.decodeStream(it)) }
            assets.open("branding/lc_logo.jpg").use { ivLogo.setImageBitmap(BitmapFactory.decodeStream(it)) }
        }

        selectedServer = devServers.firstOrNull()
        updateSelectedUi()

        rvServers.layoutManager = LinearLayoutManager(this)
        lateinit var serverAdapter: ServerAdapter
        serverAdapter = ServerAdapter(devServers, { selectedServer?.id }) { item ->
            selectedServer = item
            serverAdapter.notifyDataSetChanged()
            updateSelectedUi()
        }
        rvServers.adapter = serverAdapter

        rvNews.layoutManager = LinearLayoutManager(this)
        rvNews.adapter = NewsAdapter(devNews) { news ->
            startActivity(
                Intent(this, NewsDetailActivity::class.java)
                    .putExtra(LcRoutes.EXTRA_TITLE, news.title)
                    .putExtra(LcRoutes.EXTRA_BODY, "${news.date} • ${news.category}\n\n${news.description}")
            )
        }

        btnRefresh.setOnClickListener {
            Toast.makeText(this, "DEV MODE: configure API endpoint in Stage 7", Toast.LENGTH_SHORT).show()
        }

        btnPlay.setOnClickListener {
            if (isLaunching) return@setOnClickListener
            val target = selectedServer
            if (target == null) {
                tvPlayState.text = "ERROR: No server selected"
                return@setOnClickListener
            }
            if (target.status != ServerStatus.ONLINE) {
                tvPlayState.text = "DISABLED: ${target.status}"
                return@setOnClickListener
            }
            isLaunching = true
            tvPlayState.text = "LAUNCHING"
            startActivity(
                Intent(this, GameActivity::class.java)
                    .putExtra("lc_host", target.host)
                    .putExtra("lc_port", target.port)
                    .putExtra("lc_nick", "Player")
            )
            isLaunching = false
        }
    }

    private fun updateSelectedUi() {
        val tvName = findViewById<TextView>(R.id.tvSelectedServer)
        val tvMeta = findViewById<TextView>(R.id.tvServerMeta)
        val item = selectedServer
        if (item == null) {
            tvName.text = "No server selected"
            tvMeta.text = "IDLE"
        } else {
            tvName.text = item.name
            tvMeta.text = "${item.status} • ${item.host}:${item.port} • ${item.currentPlayers}/${item.maxPlayers}"
        }
    }

    private class ServerAdapter(
        private val items: List<ServerItem>,
        private val selectedId: () -> String?,
        private val onClick: (ServerItem) -> Unit
    ) : RecyclerView.Adapter<ServerAdapter.VH>() {
        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val root: View = v.findViewById(R.id.cardRoot)
            val name: TextView = v.findViewById(R.id.tvServerName)
            val sub: TextView = v.findViewById(R.id.tvServerSub)
        }
        override fun onCreateViewHolder(p: ViewGroup, t: Int) =
            VH(LayoutInflater.from(p.context).inflate(R.layout.item_server_card, p, false))
        override fun onBindViewHolder(h: VH, pos: Int) {
            val item = items[pos]
            h.name.text = item.name
            h.sub.text = "${item.category} • ${item.status}"
            h.root.setBackgroundResource(
                if (item.id == selectedId()) R.drawable.bg_lc_card_selected else R.drawable.bg_lc_panel
            )
            h.itemView.setOnClickListener { onClick(item) }
        }
        override fun getItemCount() = items.size
    }

    private class NewsAdapter(private val items: List<NewsItem>, private val onClick: (NewsItem) -> Unit) : RecyclerView.Adapter<NewsAdapter.VH>() {
        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val title: TextView = v.findViewById(R.id.tvNewsTitle)
            val desc: TextView = v.findViewById(R.id.tvNewsDesc)
        }
        override fun onCreateViewHolder(p: ViewGroup, t: Int) =
            VH(LayoutInflater.from(p.context).inflate(R.layout.item_news_card, p, false))
        override fun onBindViewHolder(h: VH, pos: Int) {
            val item = items[pos]
            h.title.text = item.title
            h.desc.text = "${item.date} • ${item.description}"
            h.itemView.setOnClickListener { onClick(item) }
        }
        override fun getItemCount() = items.size
    }
}
