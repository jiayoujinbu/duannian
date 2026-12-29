package com.duannian.app.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * 保存数据专用的协程作用域，跟随进程而不是页面。
 * rememberCoroutineScope() 会在页面/弹窗关闭时取消，「保存后立即退出」的写入可能因此丢失。
 * 凡是写库的操作都用它启动；动画等只和界面有关的仍用 rememberCoroutineScope()。
 */
val SaveScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
