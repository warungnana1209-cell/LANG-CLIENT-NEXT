package com.langclient.app.network

import com.langclient.app.news.NewsItem
import com.langclient.app.server.ServerItem

data class BackendConfig(
    val baseUrl: String = "",
    val timeoutSeconds: Long = 15L,
    val devMode: Boolean = true
)

interface LangApiService {
    suspend fun fetchServers(baseUrl: String): Result<List<ServerItem>>
    suspend fun fetchNews(baseUrl: String): Result<List<NewsItem>>
    suspend fun checkClientVersion(baseUrl: String, currentVersion: String): Result<Boolean>
}
