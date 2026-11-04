package com.dox.dxo;

/**
 * 平台余额列表的一行。
 *
 * 原版这一页没有独立的数据模型：列表就是 ForegroundService 里的任务列表，
 * 每一行直接读 TaskConfig 的 getTitle()/getUsername()/getBalance()/getState()/isQuerySelection()，
 * 所以余额、状态、勾选都是「存在任务对象上」的，退出再进来还在。
 *
 * 这里用 BalanceItem 包一层 TaskItem：
 *   · platform / username 是 TaskItem 的快照
 *   · balance / state / checked 直接代理到 TaskItem，和任务页共享同一份数据
 *     （checked 代理的是 querySelection，不是任务页的 checked，两者在原版是两个字段）
 */
public class BalanceItem {

    /** 原版 getBalance() 未查询时的值，正好是 -1 */
    public static final double BALANCE_UNKNOWN = -1;

    /** 对应的任务对象；为空时退化成纯内存行 */
    private final TaskItem task;

    /** 平台名（原版 TaskConfig#getTitle()） */
    public final String platform;
    /** 登录过的账号（原版 TaskConfig#getUsername()） */
    public final String username;

    /** 兜底用的本地值，只有 task 为空时才会用到 */
    private double localBalance = BALANCE_UNKNOWN;
    private int localState = TaskItem.STATE_STOP;
    private boolean localChecked;

    public BalanceItem(TaskItem task) {
        this.task = task;
        this.platform = task == null ? "" : task.title;
        this.username = task == null ? "" : task.account;
    }

    public BalanceItem(String platform, String username) {
        this.task = null;
        this.platform = platform;
        this.username = username;
    }

    /** 原版 TaskConfig#getBalance() */
    public double getBalance() {
        return task != null ? task.balance : localBalance;
    }

    public void setBalance(double balance) {
        if (task != null) {
            task.balance = balance;
        } else {
            localBalance = balance;
        }
    }

    /** 原版 BaseTaskConfig#getState() */
    public int getState() {
        return task != null ? task.state : localState;
    }

    public void setState(int state) {
        if (task != null) {
            task.state = state;
        } else {
            localState = state;
        }
    }

    /** 原版 BaseTaskConfig#isQuerySelection() */
    public boolean isChecked() {
        return task != null ? task.querySelection : localChecked;
    }

    public void setChecked(boolean checked) {
        if (task != null) {
            task.querySelection = checked;
        } else {
            localChecked = checked;
        }
    }

    /** 原版用「平台名|账号」当唯一键，批量时用来去重 */
    public String key() {
        return platform + "|" + username;
    }

    /** 原版 mh/b#r() 里判断「已查询」用的就是 balance != -1 */
    public boolean hasBalance() {
        return getBalance() != BALANCE_UNKNOWN;
    }

    /** 原版 mh/b#q()：余额小于 0（未查询）时按 0 显示 */
    public double displayBalance() {
        double balance = getBalance();
        return balance < 0 ? 0 : balance;
    }
}
