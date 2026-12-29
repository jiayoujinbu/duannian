package com.duannian.app.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordsTest {

    /** 「觉察断念」导出文件的样子，里面还有别的内容 */
    private val old = JSONObject().apply {
        put("app", "觉察断念")
        put("startDate", 1L)
        put("checkins", JSONArray(listOf(1L, 2L)))
        put("diary", JSONArray().put(JSONObject().put("text", "日记")))
        put("impulses", JSONArray()
            .put(JSONObject().put("id", 7L).put("time", 700L).put("intensity", 50).put("note", "断念｜想刷手机").put("resisted", true))
            .put(JSONObject().put("id", 8L).put("time", 800L).put("intensity", 90).put("note", "别的冲动").put("resisted", false)))
        put("duanNianTimes", JSONArray(listOf(100L, 200L, 300L)))
        put("duanNianScenes", JSONObject().put("200", "深夜"))
        put("favoriteSeals", JSONArray(listOf("断念不是压抑，是松开。")))
    }.toString()

    @Test
    fun 旧文件只取断念的内容() {
        val r = Records.parse(old)
        assertEquals(listOf(100L, 200L, 300L), r.times)
        assertEquals(mapOf(200L to "深夜"), r.scenes)
        assertEquals(listOf(Thought(7, 700, "想刷手机")), r.thoughts)
        assertEquals(listOf("断念不是压抑，是松开。"), r.favorites)
    }

    @Test
    fun 旧文件加密后也能读() {
        val data = BackupCrypto.encrypt(old, BackupCrypto.newKey("测试密码", iterations = 1000))
        assertEquals(Records.parse(old), Records.parse(BackupCrypto.decrypt(data, "测试密码")!!))
    }

    @Test
    fun 带入是合并而且重复带入不变多() {
        val mine = Records().add(150).add(200, "刷手机").addThought(Thought(9, 900, "新念头"))
        val once = mine.merge(Records.parse(old))
        assertEquals(listOf(100L, 150L, 200L, 300L), once.times)
        assertEquals("现有的场景优先", "刷手机", once.scenes[200L])
        assertEquals(2, once.thoughts.size)
        assertEquals(once, once.merge(Records.parse(old)))
    }

    @Test
    fun 坏文件会报错而不是当成空记录() {
        for (bad in listOf("", "不是备份", old.dropLast(30), """{"duanNianTimes":["x"]}""", """{"duanNianTimes":[-5]}""")) {
            assertThrows(bad, Exception::class.java) { Records.parse(bad) }
        }
    }

    @Test
    fun 没有断念内容时是空记录() {
        assertTrue(Records.parse("""{"app":"觉察断念","impulses":[{"id":1,"time":1,"note":"别的"}]}""").isEmpty)
    }

    @Test
    fun 备份存取后完全一样() {
        val r = Records().add(1, "深夜").add(2).addThought(Thought(3, 3, "引号\"和\n换行")).toggleFavorite("一句话")
        assertEquals(r, Records.parse(r.toJson()))
    }

    @Test
    fun 撤销只去掉那一次() {
        val r = Records().add(1).add(2, "深夜").add(3).remove(listOf(2))
        assertEquals(listOf(1L, 3L), r.times)
        assertTrue(r.scenes.isEmpty())
        assertEquals("撤销后再补场景不会留下多余内容", r, r.setScene(2, "刷手机"))
    }

    @Test
    fun 写念头不增加断念次数() {
        assertEquals(1, Records().add(1).addThought(Thought(2, 2, "想")).times.size)
    }

    @Test
    fun 改念头只改文字() {
        val r = Records().add(1).addThought(Thought(2, 2, "旧")).addThought(Thought(3, 3, "别的"))
        val changed = r.editThought(2, "新")
        assertEquals(listOf(Thought(2, 2, "新"), Thought(3, 3, "别的")), changed.thoughts)
        assertEquals(r.times, changed.times)
        assertEquals("改过以后再带入旧备份，不会变回去", changed.thoughts, changed.merge(r).thoughts)
    }

    @Test
    fun 同一毫秒连点也分得开() {
        val a = TapClock.next(5_000)
        val b = TapClock.next(5_000)
        val c = TapClock.next(5_000)
        assertEquals(3, setOf(a, b, c).size)
        assertNotEquals(a, b)
    }
}
