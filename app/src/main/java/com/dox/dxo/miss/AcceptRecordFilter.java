package com.dox.dxo.miss;

import java.util.ArrayList;
import java.util.List;

/**
 * 「接单记录」内存版，对应原版 Lbi/m0（LitePal 表 TaskInfoManagerLog）。
 *
 * 原版每条记录的关键列：
 *   indexKey = platformSN + "_" + username + "_" + 买号Id(没有就 0) + "_" + taskId
 *   invalid  0 正常 / 1 失效
 *   allowTime 这条记录最早生效时间（取 task.putTime）
 *   data     序列化后的 task
 *
 * 原版每个执行器 new 一个 m0(TaskConfig)，本类也每个执行器 new 一个实例，
 * 所以两个欢乐豆任务的记录互不影响。
 *
 * 方法对照：
 *   filterUsers (b)   过滤掉「该任务+该买号」已经有记录的买号
 *   stateOf     (c)   无记录返回 2，否则返回 invalid
 *   existsKey   (d)   indexKey 存在且 invalid==1
 *   isInvalid   (e/f) 该任务（+买号）是否已标失效
 *   takePending (i)   取 invalid=0 且 allowTime<=now 的记录，id 倒序，并删除
 *   markPendingInvalid (j(false)) 同上但只置 invalid=1
 *   markKey     (k)   按字符串造一条 invalid=1
 *   markInvalid (l/m) 按任务（+买号）落一条 invalid=1
 *   markInvalidNow (n) markInvalid + putTime=now
 *   save        (o)   仅当 stateOf(task)==2 时落一条 invalid=0
 */
final class AcceptRecordFilter {

    /** 一条接单记录，对应 TaskInfoManagerLog */
    static final class Record {
        final long id;
        final String indexKey;
        final String taskId;
        final String acceptUser;
        final AcceptTask task;
        int invalid;
        long allowTime;
        final long createTime;

        Record(long id, String indexKey, String taskId, String acceptUser, AcceptTask task) {
            this.id = id;
            this.indexKey = indexKey;
            this.taskId = taskId == null ? "" : taskId;
            this.acceptUser = acceptUser == null ? "" : acceptUser;
            this.task = task;
            this.createTime = System.currentTimeMillis();
            this.allowTime = task != null && task.putTime != null ? task.putTime.getTime() : 0L;
        }
    }

    private final String platformSn;
    private final String userName;
    private final List<Record> records = new ArrayList<>();
    private long nextId = 1;

    AcceptRecordFilter(String platformSn, String userName) {
        this.platformSn = platformSn == null ? "" : platformSn;
        this.userName = userName == null ? "" : userName;
    }

    /** 对应 TaskInfoManagerLog.createIndexKeyName */
    String indexKeyOf(AcceptTask task, AcceptUserEntity user) {
        String buyer = (user == null || user.id.length() == 0) ? "0" : user.id;
        String taskId = task == null ? "" : task.id;
        return platformSn + "_" + userName + "_" + buyer + "_" + taskId;
    }

    private Record findFirst(String indexKey) {
        for (Record record : records) {
            if (record.indexKey.equals(indexKey)) {
                return record;
            }
        }
        return null;
    }

    /** 对应 c(task)：无记录返回 2 */
    int stateOf(AcceptTask task) {
        if (task == null || task.id.length() == 0) {
            return 2;
        }
        Record record = findFirst(indexKeyOf(task, null));
        return record == null ? 2 : record.invalid;
    }

    /** 对应 d(String)：indexKey 存在且 invalid==1 */
    boolean existsKey(String key) {
        if (key == null) {
            return false;
        }
        for (Record record : records) {
            if (record.indexKey.equals(key) && record.invalid == 1) {
                return true;
            }
        }
        return false;
    }

    /** 对应 e(task) = f(task, null) */
    boolean isInvalid(AcceptTask task) {
        return isInvalid(task, null);
    }

    /** 对应 f(task, user)：注意原版会顺手把 task.m() 设成 user */
    boolean isInvalid(AcceptTask task, AcceptUserEntity user) {
        if (task == null) {
            return false;
        }
        if (user != null) {
            task.bindUser(user);
        }
        Record record = findFirst(indexKeyOf(task, user));
        return record != null && record.invalid == 1;
    }

    /**
     * 对应 b(log, users)：只要「该任务+该买号」已存在记录（不管 invalid 是几），就把买号过滤掉。
     * 原版边遍历边把 task.m() 设成当前买号，这里保持同样的副作用。
     */
    List<AcceptUserEntity> filterUsers(Record log, List<AcceptUserEntity> users) {
        List<AcceptUserEntity> out = new ArrayList<>();
        if (users == null || users.isEmpty()) {
            return out;
        }
        if (log == null || log.task == null) {
            out.addAll(users);
            return out;
        }
        for (AcceptUserEntity user : users) {
            log.task.bindUser(user);
            if (findFirst(indexKeyOf(log.task, user)) == null) {
                out.add(user);
            }
        }
        return out;
    }

    /**
     * 对应 i() = j(true)：invalid=0 且 allowTime<=now，id 倒序；
     * 取到之后把这些记录从库里删掉（原版 deleteAll），但返回的仍是读出来的对象。
     */
    List<Record> takePending() {
        return pending(true);
    }

    /** 对应 j(false)：只把 invalid 置 1，不删除 */
    void markPendingInvalid() {
        pending(false);
    }

    private List<Record> pending(boolean delete) {
        long now = System.currentTimeMillis();
        List<Record> hit = new ArrayList<>();
        for (Record record : records) {
            if (record.invalid == 0 && record.allowTime <= now) {
                hit.add(record);
            }
        }
        // 原版 order("id desc")
        for (int i = 1; i < hit.size(); i++) {
            Record cur = hit.get(i);
            int j = i - 1;
            while (j >= 0 && hit.get(j).id < cur.id) {
                hit.set(j + 1, hit.get(j));
                j--;
            }
            hit.set(j + 1, cur);
        }
        for (Record record : hit) {
            if (delete) {
                records.remove(record);
            } else {
                record.invalid = 1;
            }
        }
        return hit;
    }

    /** 对应 k(String)：造一条 taskId = "key_" + 当前毫秒 + str 的失效记录 */
    boolean markKey(String str) {
        AcceptTask task = new AcceptTask();
        task.id = "key_" + System.currentTimeMillis() + (str == null ? "" : str);
        return add(task, null, 1);
    }

    /** 对应 l(task) = m(task, null) */
    boolean markInvalid(AcceptTask task) {
        return markInvalid(task, null);
    }

    /** 对应 m(task, user)：invalid=1 */
    boolean markInvalid(AcceptTask task, AcceptUserEntity user) {
        if (task == null) {
            return false;
        }
        if (user != null) {
            task.bindUser(user);
        }
        return add(task, user, 1);
    }

    /** 对应 n(String, user)：taskId + putTime=now 后落一条 invalid=1 */
    boolean markInvalidNow(String taskId, AcceptUserEntity user) {
        AcceptTask task = new AcceptTask();
        task.id = taskId == null ? "" : taskId;
        task.putTime = new java.util.Date();
        return markInvalid(task, user);
    }

    /** 对应 o(task)：仅当 c(task)==2 时落一条 invalid=0 */
    boolean save(AcceptTask task) {
        if (task == null || stateOf(task) != 2) {
            return false;
        }
        return add(task, task.user(), 0);
    }

    private boolean add(AcceptTask task, AcceptUserEntity user, int invalid) {
        String acceptUser = user == null ? "/" : user.id;
        Record record = new Record(nextId++,
                indexKeyOf(task, user), task.id, acceptUser, task);
        record.invalid = invalid;
        record.allowTime = task.putTime == null ? 0L : task.putTime.getTime();
        records.add(record);
        return true;
    }

    /** 任务删除 / 重新开始时清掉它的记录 */
    void clear() {
        records.clear();
        nextId = 1;
    }
}
