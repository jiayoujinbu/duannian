package com.duannian.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.duannian.app.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("duannian")

enum class DarkMode(val label: String) { System("跟随手机"), Light("浅色"), Dark("深色") }

data class AppState(
    val records: Records = Records(),
    val vibrate: Boolean = false,
    /** 守完 60 秒轻轻振一次，和「点击振动」分开 */
    val guardVibrate: Boolean = true,
    /** 写到一半的念头，还没有保存 */
    val draft: String = "",
    /** 上次保存或发出备份的时间，0 = 还没有 */
    val lastBackup: Long = 0L,
    val theme: String = "orange",
    val darkMode: DarkMode = DarkMode.System,
    /** 每天自动检查一次更新 */
    val autoUpdate: Boolean = true,
    val lastCheck: Long = 0L,
    /** 查到的新版本；已经装好的不算 */
    val update: UpdateInfo? = null
) {
    fun todayCount(): Int = Days.today().let { today -> records.times.count { Days.index(it) == today } }
}

class Repository(private val context: Context) {

    val state: Flow<AppState> = context.dataStore.data.map { p ->
        AppState(
            records = read(p),
            vibrate = p[VIBRATE] ?: false,
            guardVibrate = p[GUARD_VIBRATE] ?: true,
            draft = p[DRAFT].orEmpty(),
            lastBackup = p[LAST_BACKUP] ?: 0L,
            theme = p[THEME] ?: "orange",
            darkMode = DarkMode.entries.firstOrNull { it.name == p[DARK] } ?: DarkMode.System,
            autoUpdate = p[AUTO_UPDATE] ?: true,
            lastCheck = p[LAST_CHECK] ?: 0L,
            update = p[UPDATE]?.let { runCatching { UpdateInfo.fromJson(it) }.getOrNull() }
                ?.takeIf { Updates.isNewer(it.version, BuildConfig.VERSION_NAME) }
        )
    }

    suspend fun snapshot(): AppState = state.first()

    suspend fun add(ts: Long = TapClock.next(), scene: String? = null) = change { it.add(ts, scene) }
    suspend fun setScene(ts: Long, scene: String) = change { it.setScene(ts, scene) }
    suspend fun remove(ts: Long) = remove(listOf(ts))
    suspend fun remove(times: Collection<Long>) = change { it.remove(times) }
    suspend fun addThought(text: String) = TapClock.next().let { ts -> change { it.addThought(Thought(ts, ts, text)) } }
    suspend fun editThought(id: Long, text: String) = change { it.editThought(id, text) }
    suspend fun removeThought(id: Long) = change { it.removeThought(id) }
    suspend fun toggleFavorite(text: String) = change { it.toggleFavorite(text) }
    suspend fun merge(other: Records) = change { it.merge(other) }

    suspend fun setVibrate(on: Boolean) { context.dataStore.edit { it[VIBRATE] = on } }
    suspend fun setGuardVibrate(on: Boolean) { context.dataStore.edit { it[GUARD_VIBRATE] = on } }
    suspend fun setDraft(text: String) {
        context.dataStore.edit { if (text.isBlank()) it.remove(DRAFT) else it[DRAFT] = text }
    }
    suspend fun setBackedUp(time: Long = System.currentTimeMillis()) { context.dataStore.edit { it[LAST_BACKUP] = time } }
    suspend fun setTheme(name: String) { context.dataStore.edit { it[THEME] = name } }
    suspend fun setDarkMode(mode: DarkMode) { context.dataStore.edit { it[DARK] = mode.name } }

    suspend fun setAutoUpdate(on: Boolean) { context.dataStore.edit { it[AUTO_UPDATE] = on } }
    suspend fun setChecked(time: Long, update: UpdateInfo?) {
        context.dataStore.edit {
            it[LAST_CHECK] = time
            if (update == null) it.remove(UPDATE) else it[UPDATE] = update.toJson()
        }
    }

    private suspend fun change(block: (Records) -> Records) {
        context.dataStore.edit { p ->
            val raw = p[RECORDS]
            // 万一读不出来，先把原文另存一份再继续，不直接覆盖掉
            if (raw != null && runCatching { Records.parse(raw) }.isFailure) p[BROKEN] = raw
            p[RECORDS] = block(read(p)).toJson()
        }
    }

    private fun read(p: Preferences): Records =
        p[RECORDS]?.let { runCatching { Records.parse(it) }.getOrNull() } ?: Records()

    private companion object {
        val RECORDS = stringPreferencesKey("records")
        val BROKEN = stringPreferencesKey("records_broken")
        val VIBRATE = booleanPreferencesKey("vibrate")
        val GUARD_VIBRATE = booleanPreferencesKey("guard_vibrate")
        val DRAFT = stringPreferencesKey("draft")
        val LAST_BACKUP = longPreferencesKey("last_backup")
        val THEME = stringPreferencesKey("theme")
        val DARK = stringPreferencesKey("dark")
        val AUTO_UPDATE = booleanPreferencesKey("auto_update")
        val LAST_CHECK = longPreferencesKey("last_check")
        val UPDATE = stringPreferencesKey("update")
    }
}
