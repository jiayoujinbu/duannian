package com.duannian.app.data

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

/** 备份文件的读和写。都是慢操作，放后台线程调用 */
object BackupFile {
    private const val MAX_BYTES = 64 * 1024 * 1024

    fun name(encrypted: Boolean = false): String {
        val time = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return if (encrypted) "断念备份_加密_$time.bak" else "断念备份_$time.json"
    }

    private fun shareFolder(context: Context) = File(context.cacheDir, "backup")

    /** 发送用的临时文件；password 为 null 时不加密。以前的临时文件先清掉 */
    fun prepareShare(context: Context, records: Records, password: String?): File {
        val folder = shareFolder(context)
        folder.deleteRecursively()
        if (!folder.mkdirs()) throw IOException("建不了文件夹")
        val text = records.toJson()
        val data = if (password == null) text.toByteArray(Charsets.UTF_8)
        else BackupCrypto.encrypt(text, BackupCrypto.newKey(password))
        return File(folder, name(password != null)).apply { writeBytes(data) }
    }

    /** 打开系统的发送窗口；选好发给谁以后，[BackupSentReceiver] 记下时间 */
    fun shareIntent(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/octet-stream")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(file.name, uri)
        val sent = PendingIntent.getBroadcast(
            context, 0, Intent(context, BackupSentReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return Intent.createChooser(send, "发送备份", sent.intentSender)
    }

    /** 发送用的临时文件里有写下的念头，过一天就删掉 */
    fun clearOld(context: Context) {
        val limit = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
        shareFolder(context).listFiles()?.forEach { if (it.lastModified() < limit) it.delete() }
    }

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

/** 在发送窗口里选好了发给谁 */
class BackupSentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        SaveScope.launch {
            try {
                Repository(context.applicationContext).setBackedUp()
            } finally {
                pending.finish()
            }
        }
    }
}
