package com.duannian.app.data

import android.content.Context
import com.duannian.app.BuildConfig
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/** 断念页的文字和做法，来自 assets/duannian.json */
data class DuanNianConfig(
    val buttonText: String,
    val idleHint: String,
    val guardTitle: String,
    val guardHint: String,
    val guardDone: String,
    val strongTitle: String,
    val buttonSize: Int,
    val actionSeconds: Int,
    val lines: List<Pair<String, String>>,
    val seals: List<String>,
    val scenes: List<Pair<String, List<String>>>
) {
    companion object {
        private val KEYS = setOf(
            "按钮文字", "未断念提示", "守念标题", "守念提示", "守念完成", "强烈标题",
            "按钮大小", "小操作停留秒数", "口诀", "一签", "场景"
        )

        /** 有任何不合规就抛异常，message 可直接给人看；测试会检查安装包里的文件 */
        fun parse(text: String): DuanNianConfig {
            val o = JSONObject(text)
            val keys = o.keys().asSequence().toSet()
            require(keys.all { it in KEYS }) { "不认识的项目：${(keys - KEYS).joinToString("、")}" }
            require(KEYS.all { it in keys }) { "缺少项目：${(KEYS - keys).joinToString("、")}" }

            fun text(key: String) = o.getString(key).trim().also { require(it.isNotEmpty()) { "「$key」不能为空" } }
            fun number(key: String, range: IntRange) =
                o.getInt(key).also { require(it in range) { "「$key」要在 ${range.first}～${range.last} 之间" } }
            fun strings(a: JSONArray, name: String): List<String> {
                val list = List(a.length()) { a.getString(it).trim() }
                require(list.isNotEmpty() && list.all { it.isNotEmpty() }) { "「$name」不能为空" }
                return list
            }

            val lines = o.getJSONArray("口诀").let { a ->
                List(a.length()) {
                    val pair = strings(a.getJSONArray(it), "口诀")
                    require(pair.size == 2) { "「口诀」第 ${it + 1} 条要写成 [口诀, 解释]" }
                    pair[0] to pair[1]
                }
            }
            require(lines.isNotEmpty()) { "「口诀」不能为空" }
            val scenes = o.getJSONArray("场景").let { a ->
                List(a.length()) {
                    val s = a.getJSONObject(it)
                    val name = s.getString("名称").trim()
                    require(name.isNotEmpty()) { "场景名称不能为空" }
                    name to strings(s.getJSONArray("做法"), name)
                }
            }
            require(scenes.size in 1..8) { "「场景」要有 1～8 个" }
            require(scenes.map { it.first }.toSet().size == scenes.size) { "场景名称不能重复" }

            return DuanNianConfig(
                buttonText = text("按钮文字"),
                idleHint = text("未断念提示"),
                guardTitle = text("守念标题"),
                guardHint = text("守念提示"),
                guardDone = text("守念完成"),
                strongTitle = text("强烈标题"),
                buttonSize = number("按钮大小", 140..260),
                actionSeconds = number("小操作停留秒数", 3..60),
                lines = lines,
                seals = strings(o.getJSONArray("一签"), "一签"),
                scenes = scenes
            )
        }
    }
}

object DuanNianConfigStore {
    @Volatile
    lateinit var current: DuanNianConfig
        private set

    /** 打开软件时读一次，用到一半不会突然换字；网上来的文字读不了就用安装包里的 */
    fun init(context: Context) {
        // 测试版只用电脑上正在改的文字，不会被 GitHub 上的盖住
        val online = file(context).takeUnless { BuildConfig.DEBUG }
        current = runCatching { online?.let { DuanNianConfig.parse(it.readText()) } }.getOrNull()
            ?: DuanNianConfig.parse(bundled(context))
    }

    /** 存下网上的新文字，下次打开时用；格式不对会抛异常，不会存 */
    fun save(context: Context, text: String) {
        DuanNianConfig.parse(text)
        val target = file(context)
        val temp = File(target.path + ".tmp")
        temp.writeText(text)
        if (!temp.renameTo(target)) temp.delete()
    }

    private fun bundled(context: Context) = context.assets.open("duannian.json").bufferedReader().use { it.readText() }

    /** 文件名带版本号：装了新版后先用新版自带的文字，不会被以前下载的盖住 */
    private fun file(context: Context) = File(context.filesDir, "duannian-${BuildConfig.VERSION_CODE}.json")
}
