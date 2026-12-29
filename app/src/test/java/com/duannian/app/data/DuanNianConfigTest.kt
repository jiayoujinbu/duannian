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
        assertEquals(36, c.lines.size)
        assertEquals(8, c.seals.size)
        assertEquals(listOf("一个人", "深夜", "躺床上", "刷手机"), c.scenes.map { it.first })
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
