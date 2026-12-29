package com.duannian.app.widget

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import com.duannian.app.data.Repository
import com.duannian.app.data.SaveScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 下拉栏快捷开关：点一下记一次断念，不用打开软件，锁屏下拉也能用。
 *
 * 只在拿到最新次数后更新一次名称，不切换亮/暗：ColorOS 会把亮→暗做成回弹动画。
 * 刷新和记录排队执行，先读到的旧次数不会盖掉后写入的新次数。
 */
class DuanNianTileService : TileService() {

    override fun onStartListening() {
        // 先用上次的名称，避免下拉栏刚展开时闪一下默认名
        lastLabel?.let { setLabel(it) }
        SaveScope.launch {
            lock.withLock { setLabel(labelOf(Repository(applicationContext).snapshot().todayCount())) }
        }
    }

    override fun onClick() {
        SaveScope.launch {
            val state = lock.withLock {
                val repository = Repository(applicationContext)
                repository.add()
                repository.snapshot().also { setLabel(labelOf(it.todayCount())) }
            }
            if (state.vibrate) shortVibrate(applicationContext)
            // 连点时只留最后一条提示，不排队刷屏
            toast?.cancel()
            toast = Toast.makeText(applicationContext, "断掉了，今天 ${state.todayCount()} 次", Toast.LENGTH_SHORT)
                .also { it.show() }
        }
    }

    private fun labelOf(count: Int) = if (count == 0) "断念" else "断念 $count 次"

    private fun setLabel(label: String) {
        lastLabel = label
        val tile = qsTile ?: return // 下拉栏已收起，下次展开时再刷新
        tile.label = label
        tile.state = Tile.STATE_INACTIVE
        tile.updateTile()
    }

    private companion object {
        val lock = Mutex()
        var lastLabel: String? = null
        var toast: Toast? = null
    }
}
