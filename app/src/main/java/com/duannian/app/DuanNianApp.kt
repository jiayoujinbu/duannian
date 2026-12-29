package com.duannian.app

import android.app.Application
import com.duannian.app.data.BackupFile
import com.duannian.app.data.DuanNianConfigStore
import com.duannian.app.data.Repository
import com.duannian.app.data.SaveScope
import com.duannian.app.widget.DuanNianWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class DuanNianApp : Application() {
    override fun onCreate() {
        super.onCreate()
        DuanNianConfigStore.init(this)
        SaveScope.launch(Dispatchers.IO) { BackupFile.clearOld(this@DuanNianApp) }
        // 不管从哪里记的（软件、下拉栏、小组件），次数一变就更新桌面小组件
        SaveScope.launch {
            Repository(this@DuanNianApp).state
                .map { it.todayCount() }
                .distinctUntilChanged()
                .collect { DuanNianWidget.show(this@DuanNianApp, it) }
        }
    }
}
