package com.dox.dxo;

import android.app.Application;

/**
 * 对应原版 Lcom/xiao/jun/appliction/App（原版标题里就是这个词）。
 *
 * 原版在这里初始化 LitePal、启动常驻服务、拿全局 Context。
 * 本项目只需要一件事：把 Application context 交给 TaskStore，
 * 让任务列表在进程最早的时候就能从磁盘读出来（TaskFragment / BalanceActivity 都依赖它）。
 */
public class FuYunApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // 对应原版 LitePal.initialize(this)：任务列表从这里开始可以读写磁盘
        TaskStore.install(this);
    }
}
