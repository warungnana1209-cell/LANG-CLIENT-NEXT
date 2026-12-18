package com.langclient.app.data

import com.langclient.app.network.BackendConfig
import com.langclient.app.news.NewsItem
import com.langclient.app.server.ServerItem
import com.langclient.app.server.ServerStatus

class ServerRepository(private val config: BackendConfig) {
    fun getServers(allowDevFallback: Boolean = config.devMode): Result<List<ServerItem>> {
        if (config.baseUrl.isBlank()) {
            return if (allowDevFallback) {
                Result.success(
                    listOf(
                        ServerItem("lc-dev-1", "LANG RP [DEV MODE]", "Roleplay", "127.0.0.1", 7777, ServerStatus.ONLINE, 0, 500, isDevDemo = true),
                        ServerItem("lc-dev-2", "LANG Freeroam [DEV MODE]", "Freeroam", "127.0.0.1", 7778, ServerStatus.MAINTENANCE, 0, 200, isDevDemo = true)
                    )
                )
            } else {
                Result.failure(IllegalStateException("Backend baseUrl is not configured"))
            }
        }
        return Result.failure(UnsupportedOperationException("Configure HTTPS client for ${config.baseUrl}"))
    }
}

class NewsRepository(private val config: BackendConfig) {
    fun getNews(allowDevFallback: Boolean = config.devMode): Result<List<NewsItem>> {
        if (config.baseUrl.isBlank()) {
            return if (allowDevFallback) {
                Result.success(
                    listOf(
                        NewsItem("n1", "Stage 7 Backend Ready", "Configure HTTPS endpoint to replace DEV MODE items.", "2026-12-18", "DEV")
                    )
                )
            } else {
                Result.failure(IllegalStateException("News endpoint is not configured"))
            }
        }
        return Result.failure(UnsupportedOperationException("Configure HTTPS client for ${config.baseUrl}"))
    }
}
