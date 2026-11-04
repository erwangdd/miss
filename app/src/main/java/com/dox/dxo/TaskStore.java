package com.dox.dxo;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 任务列表仓库，替代原版 LitePal 的 taskconfig / tasksettingbean / platformsetwhere 三张表。
 *
 * 原版任务列表存在数据库里：
 *   · 首页点平台进配置页新建任务 → service.R(...) 写库
 *   · 任务页 ih/q 建页时从 TaskConfig 表里 select 全部
 *   · 删除 / 改名 / 勾选 / 状态变化都会 update 回库
 * 本项目没有数据库，用这个单例把 List 挂住，并整体序列化成 JSON 存进 SharedPreferences：
 *   · 第一次启动（prefs 里还没有这个键）→ 塞两条演示任务并立刻落盘
 *   · 之后每次 get() 都从磁盘读回来，杀进程重启数据还在
 *   · 任何写操作（新增 / 删除 / 改名 / 勾选 / 状态变化 / 云端还原）后调用 save() 落盘
 *
 * 之所以用 SharedPreferences 而不是 SQLite：任务条数只有个位数到几十条，
 * 整体 JSON 读写足够快，也不用写建表 SQL；键名沿用项目里其它 Store 的写法。
 */
public final class TaskStore {

    private static final String TAG = "TaskStore";
    private static final String FILE = "task_store";
    private static final String KEY_TASKS = "tasks";

    /** 全局列表，TaskFragment 的 adapter 直接持有这个实例 */
    private static List<TaskItem> tasks;
    /** Application context，由 FuYunApp 在 onCreate 里注入 */
    private static Context appContext;

    private TaskStore() {
    }

    /** FuYunApp#onCreate 调用一次，之后所有读写都用这个 context */
    static void install(Context context) {
        if (context != null) {
            appContext = context.getApplicationContext();
        }
    }

    /**
     * 取任务列表。
     * 第一次调用时从磁盘加载；磁盘里没有这个键（全新安装）才塞演示任务并落盘。
     * 注意：用户把任务全删光时磁盘里是空数组，不会重新塞演示任务。
     */
    static synchronized List<TaskItem> get() {
        if (tasks == null) {
            List<TaskItem> loaded = loadFromDisk();
            if (loaded != null) {
                tasks = loaded;
                if (normalizeStates(tasks)) {
                    save();
                }
            } else {
                tasks = new ArrayList<>();
                tasks.add(new TaskItem("轻享购", "15377114559", ""));
                tasks.add(new TaskItem("仙女座/秒度", "13982440973", ""));
                save();
            }
        }
        return tasks;
    }

    /** 首页新建任务、确认保存后调用，对应原版 service.R(...) 写库 */
    static void add(TaskItem item) {
        if (item == null) {
            return;
        }
        get().add(item);
        save();
    }

    /** 删除任务，对应原版 LitePal 的 delete() */
    static void remove(TaskItem item) {
        if (item == null) {
            return;
        }
        get().remove(item);
        save();
    }

    /** 云下载还原：整表覆盖，对应原版 Lih/q#T2 逐条写库 */
    static void replaceAll(List<TaskItem> source) {
        // 注意 source 通常就是 get() 返回的同一个 List（adapter 直接持有它），
        // 所以必须先拷一份再 clear，否则会把要还原的数据自己清掉。
        List<TaskItem> snapshot = new ArrayList<>();
        if (source != null) {
            for (TaskItem item : source) {
                if (item != null) {
                    snapshot.add(item.copy());
                }
            }
        }
        List<TaskItem> list = get();
        list.clear();
        list.addAll(snapshot);
        // 云端备份里可能是上次运行中上传的 RUN 状态，还原后同样没有线程在跑
        normalizeStates(list);
        save();
    }

    /**
     * 进程重启后执行线程/执行器都不存在了，磁盘里的 RUN / CLOSING 是上次没来得及落盘的残留。
     * 原版靠常驻服务续跑，本项目没有续跑逻辑，所以这里统一归一化成 STOP，
     * 否则这些任务会被 batchStart() 当成「运行中」永久跳过，点批量开始毫无反应。
     *
     * @return 是否改过（改过则调用方需要立刻落盘）
     */
    private static boolean normalizeStates(List<TaskItem> list) {
        boolean repaired = false;
        for (TaskItem item : list) {
            if (item == null) {
                continue;
            }
            if (item.state == TaskItem.STATE_RUN || item.state == TaskItem.STATE_CLOSING) {
                item.state = TaskItem.STATE_STOP;
                repaired = true;
            }
        }
        return repaired;
    }

    /** 把当前列表整体写盘。新增 / 删除 / 改名 / 勾选 / 状态变化后都要调一次 */
    public static synchronized void save() {
        if (appContext == null || tasks == null) {
            return;
        }
        try {
            JSONArray array = new JSONArray();
            for (TaskItem item : tasks) {
                if (item != null) {
                    array.put(item.toJson());
                }
            }
            prefs().edit().putString(KEY_TASKS, array.toString()).commit();
        } catch (Exception e) {
            Log.w(TAG, "save tasks failed", e);
        }
    }

    /**
     * 从磁盘读回来。
     * 返回 null 表示「这个键不存在」（全新安装），调用方会塞演示任务；
     * 返回空 List 表示「用户把任务全删了」，不能重新塞演示任务。
     */
    private static List<TaskItem> loadFromDisk() {
        if (appContext == null) {
            return null;
        }
        SharedPreferences prefs = prefs();
        if (!prefs.contains(KEY_TASKS)) {
            return null;
        }
        String raw = prefs.getString(KEY_TASKS, null);
        if (raw == null) {
            return null;
        }
        List<TaskItem> list = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.optJSONObject(i);
                TaskItem item = TaskItem.fromJson(object);
                if (item != null) {
                    list.add(item);
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "load tasks failed", e);
            return null;
        }
        return list;
    }

    private static SharedPreferences prefs() {
        return appContext.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
}
