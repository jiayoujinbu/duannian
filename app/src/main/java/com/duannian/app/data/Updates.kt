package com.duannian.app.data

import android.content.Context
import com.duannian.app.BuildConfig
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** 网上的一个新版本 */
data class UpdateInfo(val version: String, val url: String, val notes: String) {

    fun toJson(): String = JSONObject().put("version", version).put("url", url).put("notes", notes).toString()

    companion object {
        fun fromJson(text: String): UpdateInfo = JSONObject(text).let {
            UpdateInfo(it.getString("version"), it.getString("url"), it.optString("notes"))
        }
    }
}

sealed interface CheckResult {
    data object Latest : CheckResult
    data class New(val info: UpdateInfo) : CheckResult
    data object Failed : CheckResult
}

/** 检查更新：只从自己的 Gitee 和 GitHub 仓库读取，不上传任何内容 */
object Updates {
    private const val REPO = "jiayoujinbu/duannian"
    private const val FILE = "app/src/main/assets/duannian.json"

    /** page：发布页；release：查最新版本；content：最新的文字 */
    class Source(val page: String, val release: String, val content: String)

    val GITEE = Source(
        "https://gitee.com/$REPO/releases/",
        "https://gitee.com/api/v5/repos/$REPO/releases/latest",
        "https://gitee.com/$REPO/raw/main/$FILE"
    )
    val GITHUB = Source(
        "https://github.com/$REPO/releases/",
        "https://api.github.com/repos/$REPO/releases/latest",
        "https://raw.githubusercontent.com/$REPO/main/$FILE"
    )

    /** 国内先连得上 Gitee；不行再找 GitHub */
    private val SOURCES = listOf(GITEE, GITHUB)
    private const val DAY = 24 * 60 * 60 * 1000L
    private const val MAX_BYTES = 512 * 1024

    /** 打开软件时用：关掉了开关，或者一天内查过，就不联网 */
    suspend fun checkDaily(context: Context, repository: Repository) {
        val state = repository.snapshot()
        val passed = System.currentTimeMillis() - state.lastCheck
        // 手机时间被调回过去时 passed 是负数，也重新查
        if (state.autoUpdate && passed !in 0 until DAY) check(context, repository)
    }

    suspend fun check(context: Context, repository: Repository): CheckResult {
        // 新文字在后台下载，不让查版本等它
        SaveScope.launch(Dispatchers.IO) {
            SOURCES.any { s -> runCatching { DuanNianConfigStore.save(context, get(s.content)!!) }.isSuccess }
        }
        val result = withContext(Dispatchers.IO) {
            val info = SOURCES.firstNotNullOfOrNull { s ->
                runCatching { get(s.release)?.let { parseRelease(it, s) } }.getOrNull()
            }
            when {
                info == null -> CheckResult.Failed
                isNewer(info.version, BuildConfig.VERSION_NAME) -> CheckResult.New(info)
                else -> CheckResult.Latest
            }
        }
        if (result != CheckResult.Failed) {
            repository.setChecked(System.currentTimeMillis(), (result as? CheckResult.New)?.info)
        }
        return result
    }

    /** 1.0.10 比 1.0.9 新；开头的 v 不算 */
    fun isNewer(version: String, than: String): Boolean {
        val a = numbers(version)
        val b = numbers(than)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private fun numbers(version: String) =
        version.trim().removePrefix("v").split('.').map { part -> part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }

    /** 有安装包就直接给安装包的地址，没有就给发布页；只认自己仓库的地址 */
    fun parseRelease(text: String, source: Source): UpdateInfo {
        val o = JSONObject(text)
        val assets = o.optJSONArray("assets")
        val apk = (0 until (assets?.length() ?: 0))
            .map { assets!!.getJSONObject(it).getString("browser_download_url") }
            .firstOrNull { it.endsWith(".apk") }
        // Gitee 不给发布页的地址，自己拼一个
        val url = apk ?: o.optString("html_url").ifEmpty { source.page + "tag/" + o.getString("tag_name").trim() }
        require(url.startsWith(source.page)) { "不是自己仓库的地址" }
        return UpdateInfo(
            version = o.getString("tag_name").trim().removePrefix("v"),
            url = url,
            notes = if (o.isNull("body")) "" else o.getString("body").trim().take(600)
        )
    }

    /** 找不到（404）返回 null；其他问题抛异常 */
    private fun get(url: String): String? {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8_000
            c.readTimeout = 8_000
            c.setRequestProperty("User-Agent", "DuanNian")
            if (c.responseCode == HttpURLConnection.HTTP_NOT_FOUND) return null
            if (c.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${c.responseCode}")
            val out = ByteArrayOutputStream()
            c.inputStream.use { input ->
                val buffer = ByteArray(8 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    if (out.size() > MAX_BYTES) throw IOException("内容太大")
                }
            }
            return out.toString("UTF-8")
        } finally {
            c.disconnect()
        }
    }
}
