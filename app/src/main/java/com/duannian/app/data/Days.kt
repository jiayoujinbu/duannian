package com.duannian.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 按手机所在时区算「哪一天」 */
object Days {
    fun date(ts: Long): LocalDate = Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).toLocalDate()

    fun index(ts: Long): Long = date(ts).toEpochDay()

    fun today(): Long = index(System.currentTimeMillis())
}
