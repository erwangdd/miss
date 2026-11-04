package com.dox.dxo.miss;

import com.dox.dxo.PlatformData;
import com.dox.dxo.TaskItem;

import android.util.Log;

/**
 * 执行器分发，对应原版 Lg4/oc#M5(Context, TaskConfig, Ll4/f)。
 *
 * 原版 M5 的做法（反编译 + 实测日志 `### M5 => fa.r sn=huanledou ico=@meituanquan user=12`）：
 *   1. taskConfig.getPlatform() 为空或 !isUsable() → 返回 null
 *   2. 取 platform.getIco()，去掉 "mipmap/" 前缀并小写；取不到就用
 *      taskConfig.getPlatformSN().toLowerCase()
 *   3. 拿这个 key 查静态表 g4.oc.a（Map<String, Provider<h4.i>>）
 *   4. 命中的 Provider.get() 拿到实例，getClass().newInstance() 造一个新对象
 *   5. 依次 setContext(y0)、setTask(v0)，返回给上层
 *
 * 命中不到时返回 null —— 上层 Lyg/r#I 就是据此 Toast「请更新到最新版或重试几次」。
 *
 * 本项目只实现了欢乐豆（pid 412 / platform=huanledou），所以这里按
 * 「pid 或 platform 标识」两路判定，其余平台一律 null。
 *
 * ★ 多任务隔离 ★
 * 每次调用都 new 一个新的执行器实例，实例内部自带 TaskHttpClient
 * （独立连接池 + 独立 Cookie 表 + 独立头表），所以两个欢乐豆同时跑
 * 不会共享 header/cookie。这是 M5 里 `newInstance()` 的语义，不能改成单例。
 */
public final class TaskExecutorFactory {

    private static final String TAG = "ExecutorFactory";

    private TaskExecutorFactory() {
    }

    /**
     * 对应 Lg4/oc#M5。查得到就返回新实例，查不到返回 null。
     *
     * @param item     任务（原版传的是 TaskConfig + 它的 PlatformConfig）
     * @param listener 回写通道
     */
    public static TaskExecutorBase create(TaskItem item, TaskExecutorBase.Listener listener) {
        if (item == null) {
            return null;
        }
        PlatformData platform = PlatformData.findOf(item.title);
        String key = dispatchKey(item, platform);
        Log.i(TAG, "dispatch => title=" + item.title
                + " platform=" + (platform == null ? "null" : platform.platform)
                + " pid=" + (platform == null ? -1 : platform.pid)
                + " key=" + key
                + " user=" + item.account);

        if (isHuanLeDou(platform, key)) {
            return new HuanLeDouExecutor(item, listener);
        }
        // 其余平台原版有对应类，本项目还没复刻 → 返回 null，上层弹「请更新到最新版或重试几次」
        return null;
    }

    /**
     * 原版的查表 key：先 ico（去 mipmap/ 前缀、小写），再 platformSN 小写。
     * 本项目没有 ico 字段的独立来源，直接用 platform 标识（huanledou），
     * 并在为空时退回「平台名小写」，保证新增平台也能拿到一个 key 打日志。
     */
    private static String dispatchKey(TaskItem item, PlatformData platform) {
        if (platform != null) {
            if (platform.platform != null && platform.platform.length() > 0) {
                return platform.platform.toLowerCase();
            }
            if (platform.pid > 0) {
                return String.valueOf(platform.pid);
            }
        }
        return item.title == null ? "" : item.title.toLowerCase();
    }

    private static boolean isHuanLeDou(PlatformData platform, String key) {
        if (platform != null) {
            if (platform.pid == HuanLeDouExecutor.PID) {
                return true;
            }
            if (HuanLeDouExecutor.PLATFORM.equalsIgnoreCase(platform.platform)) {
                return true;
            }
        }
        return HuanLeDouExecutor.PLATFORM.equalsIgnoreCase(key)
                || String.valueOf(HuanLeDouExecutor.PID).equals(key);
    }
}
