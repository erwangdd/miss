package com.dox.dxo;

import java.util.ArrayList;
import java.util.List;

/**
 * 「云上传 / 云下载」用的本地备份仓库。
 *
 * 原版这一对功能是把任务列表（TaskConfig）和任务配置（TaskSettingBean）打包成
 * TaskBackups 传到服务器，再从服务器拉回来覆盖本地。本项目没有服务器，
 * 用这个内存单例模拟「云端」：上传时存一份快照，下载时把快照还回去。
 * 与原版保持一致的地方：
 *   - 没上传过就下载 → 视为「未找到备份数据！」
 *   - 快照只有任务、没有配置 → 视为「读取任务配置失败2！」
 *   - 快照为空 → 视为「读取任务配置失败1！」
 */
final class TaskBackupStore {

    private static List<TaskItem> tasks;

    private TaskBackupStore() {
    }

    /** 对应原版 Lbi/v#f(List)：把列表深拷贝一份存下来 */
    static void save(List<TaskItem> source) {
        List<TaskItem> copy = new ArrayList<>();
        if (source != null) {
            for (TaskItem item : source) {
                if (item != null) {
                    copy.add(item.copy());
                }
            }
        }
        tasks = copy;
    }

    /** 对应原版 Lbi/v#g(long)：取出上次备份的任务列表，没有就返回 null */
    static List<TaskItem> load() {
        return tasks;
    }

    static boolean hasBackup() {
        return tasks != null && !tasks.isEmpty();
    }
}
