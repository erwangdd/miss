package com.dox.dxo.miss;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 买号 / 任务过滤器的内存版，对应原版 Lbi/m0（接单记录管理器）。
 *
 * 原版靠 LitePal 把「哪些买号曾经被派单失败」「哪些任务已经接过」落库，
 * 这样重启 App 也不会再重复尝试同一个坏买号。本项目不接数据库，
 * 就按「任务」维度在内存里维护两份集合，进程活着期间同样生效。
 *
 * 三个关键方法（与原版一一对应）：
 *   isInvalid(task)      对应 f(bean/task/h)：这个任务是否被标记过失效
 *   markInvalid(task,u)  对应 m(bean/task/h)：标记失效并落库
 *   save(task,u)         对应 o(bean/task/h)：记录一次「不可重复领取」类结果
 *
 * 注意：原版 o() 里有个前置条件 c(h) != 2，意思是「这条任务还没被标记成功过」才落库。
 * 这里保留同样的判断，避免把同一个任务反复写成失效。
 */
public final class AcceptRecordFilter {

    /** taskKey -> 该任务已失效的买号 id 集合 */
    private static final Map<String, List<String>> INVALID_USERS = new LinkedHashMap<>();
    /** taskKey -> 该任务是否已整体标记失效 */
    private static final Map<String, Boolean> INVALID_TASKS = new LinkedHashMap<>();
    /** taskKey|buyerId -> 已落库的失败记录，防止重复写 */
    private static final Map<String, Boolean> SAVED = new LinkedHashMap<>();

    private AcceptRecordFilter() {
    }

    /**
     * 对应原版 f(bean/task/h)：该任务是否已被标记为失效。
     * 命中后 ga/a 的分支会直接跳过这个任务，不再尝试接单。
     */
    static boolean isInvalid(AcceptTask task) {
        if (task == null) {
            return false;
        }
        Boolean value = INVALID_TASKS.get(task.key());
        return value != null && value;
    }

    /**
     * 对应原版 m(bean/task/h)：把买号标成失效。
     * 同时也把任务本身标失效（原版 m() 内部会落一条状态为 2 的记录）。
     */
    static void markInvalid(AcceptTask task, AcceptUserEntity user) {
        if (task == null) {
            return;
        }
        INVALID_TASKS.put(task.key(), true);
        if (user == null) {
            return;
        }
        String key = task.key();
        List<String> users = INVALID_USERS.get(key);
        if (users == null) {
            users = new ArrayList<>();
            INVALID_USERS.put(key, users);
        }
        if (!users.contains(user.key())) {
            users.add(user.key());
        }
    }

    /** 对应原版 f 的另一半：某个买号在该任务下是否已失效 */
    static boolean isInvalidUser(AcceptTask task, AcceptUserEntity user) {
        if (task == null || user == null) {
            return false;
        }
        List<String> users = INVALID_USERS.get(task.key());
        return users != null && users.contains(user.key());
    }

    /**
     * 对应原版 o(bean/task/h)：记录一次「不可重复领取 / 店铺限制」类结果。
     * 原版前置条件是 c(h) != 2（该任务尚无状态 2 的记录），这里等价于「还没整体标记过」。
     */
    static void save(AcceptTask task, AcceptUserEntity user) {
        if (task == null) {
            return;
        }
        if (isInvalid(task)) {
            // 原版 c(h) == 2 时直接 return，不落库
            return;
        }
        String key = task.key() + "|" + (user == null ? "" : user.key());
        if (SAVED.containsKey(key)) {
            return;
        }
        SAVED.put(key, true);
        // 原版 save 之后该任务就带着「已记录」标记，下一轮不再重复尝试同一个买号
        if (user != null) {
            List<String> users = INVALID_USERS.get(task.key());
            if (users == null) {
                users = new ArrayList<>();
                INVALID_USERS.put(task.key(), users);
            }
            if (!users.contains(user.key())) {
                users.add(user.key());
            }
        }
    }

    /** 任务被删除 / 重新开始时清掉它的记录，否则永远接不到单 */
    static void clear(AcceptTask task) {
        if (task == null) {
            return;
        }
        INVALID_TASKS.remove(task.key());
        INVALID_USERS.remove(task.key());
        SAVED.keySet().removeIf(key -> key.startsWith(task.key() + "|"));
    }

    /** 全部清空，退出登录时用 */
    static void clearAll() {
        INVALID_TASKS.clear();
        INVALID_USERS.clear();
        SAVED.clear();
    }
}
