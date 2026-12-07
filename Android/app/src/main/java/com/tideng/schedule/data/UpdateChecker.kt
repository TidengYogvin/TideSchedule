package com.tideng.schedule.data

import com.tideng.schedule.core.ProjectLinks
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets
import javax.net.ssl.SSLException

data class WindowsRelease(
    val version: String,
    val assetName: String,
    val downloadUrl: String
)

data class UpdateInfo(
    val latestVersion: String,
    val tagName: String,
    val releaseUrl: String,
    val notes: String,
    val windows: WindowsRelease? = null
)

sealed interface UpdateResult {
    data class Available(val info: UpdateInfo) : UpdateResult
    data class UpToDate(val windows: WindowsRelease? = null) : UpdateResult
    data class Failed(val message: String) : UpdateResult
}

/**
 * 用 GitHub Releases API 检查更新。公开仓库不需要 token，
 * 请求失败时只返回中文提示，界面提供「打开发布页」兜底。
 */
class UpdateChecker {

    fun check(currentVersion: String): UpdateResult {
        return try {
            val json = requestLatest()
            val tag = json.optString("tag_name", "").trim()
            val latest = tag.removePrefix("v").removePrefix("V").trim()
            val windows = parseWindowsRelease(json)
            if (latest.isBlank()) {
                UpdateResult.Failed("没有读到新版本信息，请稍后再试")
            } else if (!isNewerVersion(latest, currentVersion)) {
                UpdateResult.UpToDate(windows = windows)
            } else {
                UpdateResult.Available(
                    UpdateInfo(
                        latestVersion = latest,
                        tagName = tag,
                        releaseUrl = json.optString("html_url", RELEASES_URL)
                            .ifBlank { RELEASES_URL },
                        notes = json.optString("body", "").trim(),
                        windows = windows
                    )
                )
            }
        } catch (e: Exception) {
            UpdateResult.Failed(friendly(e))
        }
    }

    /** 从最新 Release 的资产里找 Windows_X64_<版本>.exe，版本与下载地址都动态解析。 */
    private fun parseWindowsRelease(json: JSONObject): WindowsRelease? {
        val assets = json.optJSONArray("assets") ?: return null
        var best: WindowsRelease? = null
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
            if (best == null || isNewerVersion(version, best.version)) {
                best = WindowsRelease(
                    version = version,
                    assetName = name,
                    downloadUrl = asset.optString("browser_download_url", "")
                )
            }
        }
        return best
    }

    private fun requestLatest(): JSONObject {
        val connection = URL(API_URL).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 8000
            connection.readTimeout = 8000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "TideSchedule-Android")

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
        const val RELEASES_URL = ProjectLinks.RELEASES_URL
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
