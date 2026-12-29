package com.duannian.app.data

import java.nio.ByteBuffer
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * 备份文件加密：密码经 PBKDF2 得到密钥，再用 AES-256-GCM 加密。
 *
 * 文件结构：标记 4 字节 | 迭代次数 4 字节 | 盐 16 字节 | 随机数 12 字节 | 密文。
 * 文件自带盐和迭代次数，换手机、重装后只凭密码就能打开。
 */
object BackupCrypto {
    private val MAGIC = "JDB1".toByteArray(Charsets.US_ASCII)
    private const val ITERATIONS = 600_000
    private const val MAX_ITERATIONS = 5_000_000
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val HEADER_LEN = 4 + 4 + SALT_LEN + IV_LEN

    const val MIN_PASSWORD = 6

    /** 自动备份时用的密钥。只存密钥、不存密码 */
    class Key(val iterations: Int, val salt: ByteArray, val secret: ByteArray) {
        fun encode(): String {
            val b = Base64.getEncoder()
            return "$iterations:${b.encodeToString(salt)}:${b.encodeToString(secret)}"
        }

        companion object {
            fun decode(s: String?): Key? = try {
                val (n, salt, secret) = s.orEmpty().split(":")
                val b = Base64.getDecoder()
                Key(n.toInt(), b.decode(salt), b.decode(secret))
            } catch (_: Exception) {
                null
            }
        }
    }

    /** 由密码生成新密钥，比较慢，放后台线程 */
    fun newKey(password: String, iterations: Int = ITERATIONS): Key {
        val salt = ByteArray(SALT_LEN).also { SecureRandom().nextBytes(it) }
        return Key(iterations, salt, derive(password, salt, iterations))
    }

    fun isBackup(data: ByteArray): Boolean =
        data.size > HEADER_LEN && data.copyOf(MAGIC.size).contentEquals(MAGIC)

    fun encrypt(text: String, key: Key): ByteArray {
        val iv = ByteArray(IV_LEN).also { SecureRandom().nextBytes(it) }
        val header = ByteBuffer.allocate(HEADER_LEN)
            .put(MAGIC).putInt(key.iterations).put(key.salt).put(iv).array()
        val cipher = cipher(Cipher.ENCRYPT_MODE, key.secret, iv, header)
        return header + cipher.doFinal(text.toByteArray(Charsets.UTF_8))
    }

    /** 密码不对或文件损坏时返回 null */
    fun decrypt(data: ByteArray, password: String): String? = try {
        require(isBackup(data))
        val header = data.copyOf(HEADER_LEN)
        val buf = ByteBuffer.wrap(header).apply { position(MAGIC.size) }
        val iterations = buf.int
        require(iterations in 1..MAX_ITERATIONS)
        val salt = ByteArray(SALT_LEN).also { buf.get(it) }
        val iv = ByteArray(IV_LEN).also { buf.get(it) }
        cipher(Cipher.DECRYPT_MODE, derive(password, salt, iterations), iv, header)
            .doFinal(data, HEADER_LEN, data.size - HEADER_LEN)
            .toString(Charsets.UTF_8)
    } catch (_: Exception) {
        null
    }

    private fun derive(password: String, salt: ByteArray, iterations: Int): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(password.toCharArray(), salt, iterations, 256))
            .encoded

    private fun cipher(mode: Int, secret: ByteArray, iv: ByteArray, header: ByteArray): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(secret, "AES"), GCMParameterSpec(128, iv))
            updateAAD(header)
        }
}
