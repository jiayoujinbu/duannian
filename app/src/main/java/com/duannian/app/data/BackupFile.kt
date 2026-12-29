package com.duannian.app.data

import android.content.Context
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.IOException

/** 备份文件的读和写。都是慢操作，放后台线程调用 */
object BackupFile {
    private const val MAX_BYTES = 64 * 1024 * 1024

    fun read(context: Context, uri: Uri): ByteArray {
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException("打不开文件")
        return input.use {
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = it.read(buffer)
                if (n < 0) break
                out.write(buffer, 0, n)
                if (out.size() > MAX_BYTES) throw IOException("文件太大")
            }
            out.toByteArray()
        }
    }

    /** 写完再读回来核对，确认真的保存好了 */
    fun write(context: Context, uri: Uri, records: Records) {
        val data = records.toJson().toByteArray(Charsets.UTF_8)
        val output = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("打不开文件")
        output.use { it.write(data) }
        if (!read(context, uri).contentEquals(data)) throw IOException("核对不一致")
    }
}
