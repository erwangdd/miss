package com.dox.dxo;

import java.util.ArrayList;
import java.util.List;

/**
 * 任务列表的一条数据：平台名 + 账号。
 * remarks 对应原版 TaskSettingBean 的「备注」，搜索时参与匹配（原版搜的是「账号_备注」）。
 * state / successDate / findLetter 是原版排序比较器 Lf4/g#x0 用到的三个字段。
 * message 对应 BaseTaskConfig#getMessage()，就是列表第二行显示的那句运行日志。
 * logs 对应 TaskConfig#getLogger() 背后的缓存，查看日志页逐行显示。
 *
 * 注意：菜单「打开平台」用的 openLink 属于 PlatformConfig（平台），不属于 TaskConfig，
 * 所以不放在这里，统一由 PlatformData.openLinkOf(title) 查。
 */
public class TaskItem {

    /** 原版 i4/h 状态：0 空闲 STOP、1 运行 RUN、2 关闭 CLOSING、3 出现问题 ERROR、4 接单 SUCCESS */
    public static final int STATE_STOP = 0;
    public static final int STATE_RUN = 1;
    public static final int STATE_CLOSING = 2;
    public static final int STATE_ERROR = 3;
    public static final int STATE_SUCCESS = 4;

    public String title;
    public String account;
    /** 原版 TaskSettingBean#getRemarks()，可为空 */
    public String remarks;
    public boolean checked;

    /** 原版 BaseTaskConfig#getState()，取的是枚举序数，默认空闲 */
    public int state = STATE_STOP;
    /** 原版 BaseTaskConfig#getSuccessDate()，没接单就是 null */
    public Long successDate;
    /** 原版 TaskConfig#getFindLetter()，平台首字母 */
    public String findLetter;
    /** 原版 TaskConfig#getBalance()：平台余额，-1 表示还没查过（余额查询页共用这一份） */
    public double balance = -1;
    /**
     * 原版 BaseTaskConfig#isQuerySelection()：余额页的勾选，
     * 与任务页的 checked（对应 BaseTaskConfig#isChecked）是两个独立字段，都存在任务对象上。
     */
    public boolean querySelection;
    /** 原版 BaseTaskConfig#getMessage()：列表第二行的运行日志，STOP 时不显示这一行 */
    public String message = "";
    /** 原版 TaskConfig#getLogger() 背后缓存的日志行 */
    public final List<String> logs = new ArrayList<>();
    /** 原版 TaskConfig + TaskSettingBean + PlatformSetWhere 三张表，本项目合成一个内存对象 */
    public TaskConfigData config;

    public TaskItem(String title, String account) {
        this(title, account, "");
    }

    public TaskItem(String title, String account, String remarks) {
        this.title = title;
        this.account = account;
        this.remarks = remarks == null ? "" : remarks;
    }

    public TaskItem(String title, String account, String remarks, int state,
                    Long successDate, String findLetter) {
        this(title, account, remarks);
        this.state = state;
        this.successDate = successDate;
        this.findLetter = findLetter;
    }

    /**
     * 原版批量入队时用数据库自增 id 去重（ih/q#l0）。
     * 本项目没有数据库，用「平台名|账号」拼出的字符串当唯一键。
     */
    public String key() {
        return title + "|" + account;
    }

    /** 云端备份/还原需要脱离原对象另存一份，避免还原时改到同一个实例 */
    public TaskItem copy() {
        TaskItem item = new TaskItem(title, account, remarks, state, successDate, findLetter);
        item.checked = checked;
        item.message = message;
        item.balance = balance;
        item.querySelection = querySelection;
        item.logs.addAll(logs);
        item.config = config == null ? null : config.copy();
        return item;
    }

    /**
     * 序列化成 JSON，供 TaskStore 落盘（替代原版 LitePal 的一行记录）。
     * 字段名用可读的英文键，读取时按同名字段还原。
     */
    public org.json.JSONObject toJson() {
        org.json.JSONObject json = new org.json.JSONObject();
        try {
            json.put("title", nullToEmpty(title));
            json.put("account", nullToEmpty(account));
            json.put("remarks", nullToEmpty(remarks));
            json.put("checked", checked);
            json.put("state", state);
            if (successDate == null) {
                json.put("successDate", org.json.JSONObject.NULL);
            } else {
                json.put("successDate", successDate.longValue());
            }
            if (findLetter == null) {
                json.put("findLetter", org.json.JSONObject.NULL);
            } else {
                json.put("findLetter", findLetter);
            }
            json.put("balance", balance);
            json.put("querySelection", querySelection);
            json.put("message", nullToEmpty(message));
            org.json.JSONArray logArray = new org.json.JSONArray();
            for (String line : logs) {
                logArray.put(nullToEmpty(line));
            }
            json.put("logs", logArray);
            json.put("config", config == null ? org.json.JSONObject.NULL : config.toJson());
        } catch (Exception e) {
            e.printStackTrace();
        }
        return json;
    }

    /** 从 JSON 还原；数据坏了返回 null，由 TaskStore 跳过这一条 */
    public static TaskItem fromJson(org.json.JSONObject json) {
        if (json == null) {
            return null;
        }
        try {
            TaskItem item = new TaskItem(
                    json.optString("title", ""),
                    json.optString("account", ""),
                    json.optString("remarks", ""));
            item.checked = json.optBoolean("checked", false);
            item.state = json.optInt("state", STATE_STOP);
            item.successDate = json.isNull("successDate") ? null : json.optLong("successDate");
            item.findLetter = json.isNull("findLetter") ? null : json.optString("findLetter", null);
            item.balance = json.optDouble("balance", -1);
            item.querySelection = json.optBoolean("querySelection", false);
            item.message = json.optString("message", "");
            org.json.JSONArray logArray = json.optJSONArray("logs");
            if (logArray != null) {
                for (int i = 0; i < logArray.length(); i++) {
                    item.logs.add(logArray.optString(i, ""));
                }
            }
            org.json.JSONObject configJson = json.optJSONObject("config");
            item.config = configJson == null ? null : TaskConfigData.fromJson(configJson);
            return item;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
