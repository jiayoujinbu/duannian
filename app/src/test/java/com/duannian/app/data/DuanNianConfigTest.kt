package com.duannian.app.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DuanNianConfigTest {

    private val bundled = File("src/main/assets/duannian.json").readText()

    private fun edited(change: JSONObject.() -> Unit) = JSONObject(bundled).apply(change).toString()

    private fun errorOf(text: String): String =
        assertThrows(Exception::class.java) { DuanNianConfig.parse(text) }.message.orEmpty()

    @Test
    fun bundledFileIsValid() {
        val c = DuanNianConfig.parse(bundled)
        assertEquals("断念", c.buttonText)
        assertEquals(37, c.lines.size)
        assertEquals("一签有重复的句子", c.seals.distinct(), c.seals)
        // 「全部口诀」里点星星，存的就是一签里的这一句；写法不一样就会变成两条收藏
        assertEquals(emptyList<String>(), c.lines.map { (line, desc) -> "$line。$desc" } - c.seals.toSet())
        assertEquals(listOf("躺床上", "深夜", "一个人", "刷手机"), c.scenes.map { it.first })
    }

    @Test
    fun rejectsBadValuesWithReadableReason() {
        assertTrue(errorOf(edited { put("按钮大小", 999) }).contains("140～260"))
        assertTrue(errorOf(edited { put("按扭文字", "x") }).contains("按扭文字"))
        assertTrue(errorOf(edited { remove("守念提示") }).contains("守念提示"))
        assertTrue(errorOf(edited { put("口诀", JSONArray()) }).contains("口诀"))
    }

    @Test
    fun rejectsBrokenJson() {
        errorOf(bundled.dropLast(20))
    }
}
