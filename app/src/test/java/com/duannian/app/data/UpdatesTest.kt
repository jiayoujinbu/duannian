package com.duannian.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatesTest {

    private val page = "https://github.com/jiayoujinbu/duannian/releases"

    @Test
    fun 版本号按数字比较() {
        assertTrue(Updates.isNewer("1.0.10", "1.0.9"))
        assertTrue(Updates.isNewer("v1.1", "1.0.9"))
        assertFalse(Updates.isNewer("1.0.3", "1.0.3"))
        assertFalse(Updates.isNewer("1.0", "1.0.0"))
        assertFalse(Updates.isNewer("1.0.2", "1.0.3"))
        assertFalse(Updates.isNewer("乱写的", "1.0.3"))
    }

    @Test
    fun 优先给安装包的地址() {
        val info = Updates.parseRelease(
            """{"tag_name":"v1.0.5","html_url":"$page/tag/v1.0.5","body":" 改了按钮 ","assets":[
               {"browser_download_url":"$page/download/v1.0.5/说明.txt"},
               {"browser_download_url":"$page/download/v1.0.5/duannian.apk"}]}"""
        )
        assertEquals(UpdateInfo("1.0.5", "$page/download/v1.0.5/duannian.apk", "改了按钮"), info)
        assertEquals(info, UpdateInfo.fromJson(info.toJson()))
    }

    @Test
    fun 没有安装包就给发布页() {
        val info = Updates.parseRelease("""{"tag_name":"1.0.5","html_url":"$page/tag/1.0.5","body":null,"assets":[]}""")
        assertEquals(UpdateInfo("1.0.5", "$page/tag/1.0.5", ""), info)
    }

    @Test
    fun 不是自己仓库的地址不要() {
        val bad = """{"tag_name":"9.9","html_url":"https://example.com/a.apk","assets":[]}"""
        assertTrue(runCatching { Updates.parseRelease(bad) }.isFailure)
    }
}
