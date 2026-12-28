package com.v2ray.ang.handler

import com.v2ray.ang.BuildConfig
import com.v2ray.ang.dto.GitHubRelease
import com.v2ray.ang.dto.UrlContentRequest
import com.v2ray.ang.util.HttpUtil
import com.v2ray.ang.util.JsonUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * My VPN v3: "بررسی به‌روزرسانی" on the About screen. Looks at the latest GitHub Release of
 * [MyVpnPrefs.GITHUB_REPO]; never the upstream v2rayNG releases.
 */
object MyVpnUpdate {

    sealed interface Result {
        data object Latest : Result
        data class Available(val version: String, val url: String) : Result
        /** No repo configured yet / repo or release not published. */
        data object Unavailable : Result
        data object Failed : Result
    }

    fun apiUrl(repo: String): String = "https://api.github.com/repos/$repo/releases/latest"
    fun releasesPage(repo: String): String = "https://github.com/$repo/releases/latest"

    /** Pure: >0 when [a] is newer than [b]; non-numeric parts count as 0. */
    fun compareVersions(a: String, b: String): Int {
        val x = a.trim().removePrefix("v").split('.', '-')
        val y = b.trim().removePrefix("v").split('.', '-')
        for (i in 0 until maxOf(x.size, y.size)) {
            val n1 = x.getOrNull(i)?.toIntOrNull() ?: 0
            val n2 = y.getOrNull(i)?.toIntOrNull() ?: 0
            if (n1 != n2) return n1 - n2
        }
        return 0
    }

    suspend fun check(repo: String = MyVpnPrefs.GITHUB_REPO, current: String = BuildConfig.VERSION_NAME): Result =
        withContext(Dispatchers.IO) {
            if (repo.isBlank()) return@withContext Result.Unavailable
            try {
                val url = apiUrl(repo)
                var body = HttpUtil.getUrlContent(UrlContentRequest(url = url, timeout = 8000))
                if (body.isNullOrEmpty()) {
                    body = HttpUtil.getUrlContent(
                        UrlContentRequest(
                            url = url, timeout = 8000,
                            httpPort = SettingsManager.getHttpPort(),
                            proxyUsername = SettingsManager.getSocksUsername(),
                            proxyPassword = SettingsManager.getSocksPassword()
                        )
                    )
                }
                if (body.isNullOrEmpty()) return@withContext Result.Failed
                val release = JsonUtil.fromJsonSafe(body, GitHubRelease::class.java)
                val tag = release?.tagName
                if (tag.isNullOrBlank()) return@withContext Result.Unavailable
                if (compareVersions(tag, current) > 0) Result.Available(tag.removePrefix("v"), releasesPage(repo))
                else Result.Latest
            } catch (e: Exception) {
                Result.Failed
            }
        }
}
