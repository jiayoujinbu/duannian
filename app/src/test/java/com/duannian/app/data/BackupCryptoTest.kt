package com.duannian.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCryptoTest {
    private val text = """{"diary":"今天很平静 🌱"}"""
    // 测试用少量迭代，省时间
    private val key = BackupCrypto.newKey("测试密码123", iterations = 1000)

    @Test
    fun 密码正确能还原() {
        val data = BackupCrypto.encrypt(text, key)
        assertTrue(BackupCrypto.isBackup(data))
        assertEquals(text, BackupCrypto.decrypt(data, "测试密码123"))
    }

    @Test
    fun 密码错误或文件损坏返回空() {
        val data = BackupCrypto.encrypt(text, key)
        assertNull(BackupCrypto.decrypt(data, "测试密码124"))
        for (i in listOf(10, data.size - 1)) {
            val bad = data.copyOf().also { it[i] = (it[i] + 1).toByte() }
            assertNull(BackupCrypto.decrypt(bad, "测试密码123"))
        }
        assertNull(BackupCrypto.decrypt(data.copyOf(data.size - 5), "测试密码123"))
    }

    @Test
    fun 密文里看不到原文且每次不同() {
        val a = BackupCrypto.encrypt(text, key)
        assertFalse(a.toString(Charsets.UTF_8).contains("diary"))
        assertFalse(a.contentEquals(BackupCrypto.encrypt(text, key)))
    }

    @Test
    fun 密钥存取后仍可用() {
        val again = BackupCrypto.Key.decode(key.encode())!!
        assertEquals(text, BackupCrypto.decrypt(BackupCrypto.encrypt(text, again), "测试密码123"))
        assertNull(BackupCrypto.Key.decode(null))
        assertNull(BackupCrypto.Key.decode("坏的"))
    }

    @Test
    fun 普通JSON不当作加密备份() {
        assertFalse(BackupCrypto.isBackup("""{"app":"觉察断念","startDate":1,"checkins":[1,2,3,4,5]}""".toByteArray()))
        assertFalse(BackupCrypto.isBackup(ByteArray(0)))
    }
}
