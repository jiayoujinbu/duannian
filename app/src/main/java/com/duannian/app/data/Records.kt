package com.duannian.app.data

import org.json.JSONArray
import org.json.JSONObject

/** 写下来的一个念头，不算进断念次数 */
data class Thought(val id: Long, val time: Long, val text: String)

/**
 * 全部断念记录。只做纯计算，不碰存储，方便测试。
 * 每次断念的时间都不同（见 [TapClock]），所以时间就是这次断念的编号。
 */
data class Records(
    val times: List<Long> = emptyList(),
    val scenes: Map<Long, String> = emptyMap(),
    val thoughts: List<Thought> = emptyList(),
    val favorites: List<String> = emptyList()
) {
    val isEmpty: Boolean get() = times.isEmpty() && thoughts.isEmpty() && favorites.isEmpty()

    fun add(ts: Long, scene: String? = null): Records =
        copy(times = times + ts, scenes = if (scene == null) scenes else scenes + (ts to scene))

    /** 这次断念已经撤销或删除时什么也不做 */
    fun setScene(ts: Long, scene: String): Records =
        if (ts in times) copy(scenes = scenes + (ts to scene)) else this

    fun remove(drop: Collection<Long>): Records {
        val set = drop.toSet()
        return copy(times = times.filter { it !in set }, scenes = scenes - set)
    }

    fun addThought(thought: Thought): Records = copy(thoughts = thoughts + thought)

    /** 只改文字，写下的时间不变 */
    fun editThought(id: Long, text: String): Records =
        copy(thoughts = thoughts.map { if (it.id == id) it.copy(text = text) else it })

    fun removeThought(id: Long): Records = copy(thoughts = thoughts.filter { it.id != id })

    fun toggleFavorite(text: String): Records =
        copy(favorites = if (text in favorites) favorites - text else favorites + text)

    /** 合并另一份记录：已有的保持不变，同一份合并多次也不会变多 */
    fun merge(other: Records): Records = Records(
        times = (times + other.times).distinct().sorted(),
        scenes = other.scenes + scenes,
        thoughts = (thoughts + other.thoughts).distinctBy { it.id }.sortedBy { it.time },
        favorites = (favorites + other.favorites).distinct()
    )

    fun toJson(): String = JSONObject().apply {
        put("app", APP)
        put("version", 1)
        put(TIMES, JSONArray(times))
        put(SCENES, JSONObject().apply { scenes.forEach { (k, v) -> put(k.toString(), v) } })
        put(THOUGHTS, JSONArray().apply {
            thoughts.forEach { put(JSONObject().put("id", it.id).put("time", it.time).put("text", it.text)) }
        })
        put(FAVORITES, JSONArray(favorites))
    }.toString()

    companion object {
        private const val APP = "duannian"
        private const val TIMES = "duanNianTimes"
        private const val SCENES = "duanNianScenes"
        private const val THOUGHTS = "duanNianThoughts"
        private const val FAVORITES = "favoriteSeals"

        /** 「觉察断念」把念头存在冲动记录里，用这个开头区分 */
        private const val OLD_THOUGHTS = "impulses"
        private const val OLD_PREFIX = "断念｜"

        /**
         * 读取本软件的备份，或「觉察断念」导出的数据（只取断念的内容）。
         * 内容损坏时抛异常；是完好的 JSON 但没有断念内容时返回空记录。
         */
        fun parse(text: String): Records {
            val o = JSONObject(text.removePrefix("\uFEFF"))
            val times = o.array(TIMES).let { a -> List(a.length()) { a.getLong(it) } }.distinct().sorted()
            require(times.all { it > 0 }) { "时间不对" }
            val known = times.toSet()
            val scenes = o.obj(SCENES).let { s ->
                s.keys().asSequence().associate { it.toLong() to s.getString(it) }.filterKeys { it in known }
            }
            val own = o.array(THOUGHTS).let { a ->
                List(a.length()) { i ->
                    a.getJSONObject(i).let { Thought(it.getLong("id"), it.getLong("time"), it.getString("text")) }
                }
            }
            val old = o.array(OLD_THOUGHTS).let { a ->
                List(a.length()) { a.getJSONObject(it) }
                    .filter { it.optString("note").startsWith(OLD_PREFIX) }
                    .map { Thought(it.getLong("id"), it.getLong("time"), it.getString("note").removePrefix(OLD_PREFIX)) }
            }
            val favorites = o.array(FAVORITES).let { a -> List(a.length()) { a.getString(it) } }
            return Records(times, scenes, (own + old).distinctBy { it.id }, favorites.distinct())
        }

        // 旧备份里的数组可能存成了文字，两种都认
        private fun JSONObject.array(key: String): JSONArray = when (val v = opt(key)) {
            null, JSONObject.NULL -> JSONArray()
            is JSONArray -> v
            else -> JSONArray(v.toString())
        }

        private fun JSONObject.obj(key: String): JSONObject = when (val v = opt(key)) {
            null, JSONObject.NULL -> JSONObject()
            is JSONObject -> v
            else -> JSONObject(v.toString())
        }
    }
}

/** 给每次记录一个不重复的时间：同一毫秒点两次也分得开，撤销时不会多删 */
object TapClock {
    private var last = 0L

    @Synchronized
    fun next(now: Long = System.currentTimeMillis()): Long {
        last = if (now > last || last - now > 1_000L) now else last + 1
        return last
    }
}
