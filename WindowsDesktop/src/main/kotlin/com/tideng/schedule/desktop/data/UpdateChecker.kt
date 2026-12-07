package com.tideng.schedule.desktop.data

import com.tideng.schedule.core.ProjectLinks
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets
import javax.net.ssl.SSLException

data class UpdateInfo(
    val latestVersion: String,
    val tagName: String,
    val releaseUrl: String,
    val downloadUrl: String,
    val notes: String
)

sealed interface UpdateResult {
    data class Available(val info: UpdateInfo) : UpdateResult
    data object UpToDate : UpdateResult
    data class Failed(val message: String) : UpdateResult
}

data class UpdateState(
    val checking: Boolean = false,
    val result: UpdateResult? = null
)

/**
 * Windows 端检查 GitHub Releases，只认 Windows 安装包资源：
 * 只认 Windows 安装包资源：Windows_X64_<version>.exe。
 * Android 和 Windows 版本号独立，所以不能直接拿 release tag 当 Windows 版本。
 */
class WindowsUpdateChecker {

    fun check(currentVersion: String): UpdateResult {
        return try {
            val json = requestLatest()
            val tag = json.optString("tag_name", "").trim()
            val releaseUrl = json.optString("html_url", ProjectLinks.RELEASES_URL)
                .ifBlank { ProjectLinks.RELEASES_URL }
            val notes = json.optString("body", "").trim()

            var bestVersion = ""
            var bestUrl = ""
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (!name.startsWith(ProjectLinks.WINDOWS_ASSET_PREFIX) ||
                        !name.endsWith(ProjectLinks.WINDOWS_ASSET_SUFFIX)
                    ) continue
                    val version = name
                        .removePrefix(ProjectLinks.WINDOWS_ASSET_PREFIX)
                        .removeSuffix(ProjectLinks.WINDOWS_ASSET_SUFFIX)
                        .trim()
                    if (version.isBlank()) continue
                    if (bestVersion.isBlank() || isNewerVersion(version, bestVersion)) {
                        bestVersion = version
                        bestUrl = asset.optString("browser_download_url", "")
                    }
                }
            }

            if (bestVersion.isBlank()) {
                UpdateResult.Failed("最新发布里还没放 Windows 安装包，请稍后再试")
            } else if (!isNewerVersion(bestVersion, currentVersion)) {
                UpdateResult.UpToDate
            } else {
                UpdateResult.Available(
                    UpdateInfo(
                        latestVersion = bestVersion,
                        tagName = tag,
                        releaseUrl = releaseUrl,
                        downloadUrl = bestUrl.ifBlank { ProjectLinks.RELEASES_URL },
                        notes = notes
                    )
                )
            }
        } catch (e: Exception) {
            UpdateResult.Failed(friendly(e))
        }
    }

    private fun requestLatest(): JSONObject {
        val connection = URL(API_URL).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 8000
            connection.readTimeout = 8000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "TideSchedule-Windows")

            val code = connection.responseCode
            when {
                code == HttpURLConnection.HTTP_NOT_FOUND -> throw IOException("发布页还没有内容")
                code == HttpURLConnection.HTTP_FORBIDDEN -> throw IOException("检查太频繁，请稍后再试")
                code !in 200..299 -> throw IOException("GitHub 返回 $code")
            }
            val body = connection.inputStream.bufferedReader(StandardCharsets.UTF_8)
                .use { it.readText() }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun friendly(e: Exception): String = when (e) {
        is UnknownHostException -> "网络不通，检查更新失败"
        is SocketTimeoutException -> "连接 GitHub 超时，请稍后再试"
        is SSLException -> "和 GitHub 的安全连接失败，请检查网络"
        is IOException -> e.message?.ifBlank { "检查更新失败，请稍后再试" }
            ?: "检查更新失败，请稍后再试"
        else -> "检查更新失败，请稍后再试"
    }

    companion object {
        private const val API_URL =
            "https://api.github.com/repos/tidengsijiunian/TideSchedule/releases/latest"
    }
}

internal fun isNewerVersion(candidate: String, current: String): Boolean {
    val a = versionParts(candidate)
    val b = versionParts(current)
    val size = maxOf(a.size, b.size)
    for (i in 0 until size) {
        val left = a.getOrElse(i) { 0 }
        val right = b.getOrElse(i) { 0 }
        if (left != right) return left > right
    }
    return false
}

private fun versionParts(version: String): List<Int> {
    return version.trim()
        .removePrefix("v")
        .removePrefix("V")
        .split('.', '-', '+', ' ')
        .mapNotNull { part -> part.takeWhile(Char::isDigit).toIntOrNull() }
}
