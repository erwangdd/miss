package com.dox.dxo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 一个任务的配置数据，对应原版的三件套：
 *   TaskConfig（用户名/密码/状态）、TaskSettingBean（佣金/垫付/频率/买号/custom_views）、
 *   PlatformSetWhere（平台要求显示哪几段，见 TaskSetWhere）。
 *
 * 原版分三个 LitePal 表存，本项目合成一个内存对象挂在 TaskItem 上。
 *
 * custom_views 段里每个控件的值分两类：
 *   customChecks —— CheckBox 的勾选态（key 见 TaskSetWhere 的常量）
 *   customValues —— 输入框 / 单选组 / 下拉框的值，统一按字符串存
 */
public class TaskConfigData {

    /**
     * 一个可接单的买号，对应原版 Lzh/g / Lcom/xiao/jun/bean/task/AcceptUserEntity。
     *
     * 原版字段全部来自 /Wap/Home/GetBuyList 的每一项：
     *   Id / Account / AccountLevel / GoodsProvince / Sex / Ages
     * 另外本地塞一个 site（= 接口里的 PlatformId），配置页就是靠它拼出「(淘宝)」前缀。
     */
    public static class AcceptUser {
        /** 平台标签：淘宝 / 京东 / 快手 …，空则按 site 推导 */
        public final String tag;
        public final String name;
        /** 买号 id（接口 Id），主循环申请接单时要用 */
        public String id = "";
        /** 平台 id：1 淘宝 / 2 京东 / 3 拼多多 / 4 抖音，对应 ga/b#j1 的 a("site", platformId) */
        public String site = "";
        public String accountLevel = "";
        public String goodsProvince = "";
        public String sex = "";
        public String ages = "";
        public boolean checked;

        public AcceptUser(String tag, String name) {
            this.tag = tag == null ? "" : tag;
            this.name = name == null ? "" : name;
        }

        /**
         * 执行器拉到买号后用的构造：id + 昵称 + site。
         * 对应原版 Lga/b#j1 的 new AcceptUserEntity(Id, Account, true)。
         */
        public AcceptUser(String id, String name, String site, boolean checked) {
            this("", name);
            this.id = id == null ? "" : id;
            this.site = site == null ? "" : site;
            this.checked = checked;
        }

        /** 平台 id → 中文标签，对应原版买号列表里的「(淘宝)」前缀 */
        public static String tagOfSite(String site) {
            String value = site == null ? "" : site.trim();
            if ("1".equals(value)) {
                return "淘宝";
            }
            if ("2".equals(value)) {
                return "京东";
            }
            if ("3".equals(value)) {
                return "拼多多";
            }
            if ("4".equals(value)) {
                return "抖音";
            }
            return "";
        }

        public String siteTag() {
            return tag.length() > 0 ? tag : tagOfSite(site);
        }

        /**
         * 对应原版 Lzh/g#r()：有平台标签就拼成「(淘宝)昵称」，其它平台原样显示昵称。
         */
        public String display() {
            String t = siteTag();
            return t.length() == 0 ? name : "(" + t + ")" + name;
        }

        public String key() {
            return id.length() > 0 ? id : display();
        }

        public AcceptUser copy() {
            AcceptUser u = new AcceptUser(tag, name);
            u.id = id;
            u.site = site;
            u.accountLevel = accountLevel;
            u.goodsProvince = goodsProvince;
            u.sex = sex;
            u.ages = ages;
            u.checked = checked;
            return u;
        }
    }

    // ---- 对应 TaskConfig ----
    public String username = "";
    public String password = "";

    // ---- 对应 TaskSettingBean ----
    public String captcha = "";
    public String imei = "";
    public String deviceId = "";
    public String token = "";

    /** 佣金范围（原版 minGain / maxGain，都是字符串，保存时才 parse） */
    public String minGain = "";
    public String maxGain = "";
    /** 垫付范围（原版 minMoney / maxMoney） */
    public String minMoney = "";
    public String maxMoney = "";

    /** 任务执行频率上限/下限（原版 sleepHome / sleepEnd） */
    public String sleepHome = "10";
    public String sleepEnd = "15";

    /** content 段三个开关：是否接受浏览 / 审核 / 货返任务 */
    public boolean browse = true;
    public boolean audit = true;
    public boolean give = true;
    /** content 段的「选择任务类型」4 个勾选框 */
    public boolean typeTaobao = true;
    public boolean typeJd = true;
    public boolean typeDouyin = true;
    public boolean typePdd = true;

    /** channel 段：true = 其他通道，false = 默认通道 */
    public boolean otherChannel = false;

    /** 接单买号列表（原版 getAcceptUsers()） */
    public final List<AcceptUser> acceptUsers = new ArrayList<>();
    /** custom_views 段里 CheckBox 的值 */
    public final Map<String, Boolean> customChecks = new HashMap<>();
    /** custom_views 段里输入框 / 单选 / 下拉的值 */
    public final Map<String, String> customValues = new HashMap<>();

    public boolean isUserChecked(String key) {
        for (AcceptUser user : acceptUsers) {
            if (user.key().equals(key)) {
                return user.checked;
            }
        }
        return false;
    }

    public void setUserChecked(String key, boolean checked) {
        for (AcceptUser user : acceptUsers) {
            if (user.key().equals(key)) {
                user.checked = checked;
                return;
            }
        }
    }

    /** 已勾选的买号个数，对应原版 getAcceptUsers() 里过滤 checked 后的 size */
    public int checkedUserCount() {
        int count = 0;
        for (AcceptUser user : acceptUsers) {
            if (user.checked) {
                count++;
            }
        }
        return count;
    }

    /**
     * 执行器拉到买号后回写配置，对应原版 Lga/b#j1 把结果塞回
     * TaskSettingBean#setAcceptUsers(...) 之后配置页能直接看到列表。
     *
     * 已保存过的买号按 id（没有 id 就按昵称）沿用原来的勾选态：
     * 原版买号列表是库里存的，重新登录只是刷新内容，用户勾过的不会掉。
     */
    public void mergeAcceptUsers(List<AcceptUser> fetched) {
        if (fetched == null || fetched.isEmpty()) {
            return;
        }
        Map<String, Boolean> checkedMap = new HashMap<>();
        for (AcceptUser old : acceptUsers) {
            checkedMap.put(old.key(), old.checked);
        }
        acceptUsers.clear();
        for (AcceptUser user : fetched) {
            Boolean old = checkedMap.get(user.key());
            if (old != null) {
                user.checked = old;
            }
            acceptUsers.add(user);
        }
    }

    public boolean check(String key) {
        Boolean value = customChecks.get(key);
        return value != null && value;
    }

    public void setCheck(String key, boolean value) {
        customChecks.put(key, value);
    }

    public String value(String key) {
        String value = customValues.get(key);
        return value == null ? "" : value;
    }

    public void setValue(String key, String value) {
        customValues.put(key, value == null ? "" : value);
    }

    public TaskConfigData copy() {
        TaskConfigData data = new TaskConfigData();
        data.username = username;
        data.password = password;
        data.captcha = captcha;
        data.imei = imei;
        data.deviceId = deviceId;
        data.token = token;
        data.minGain = minGain;
        data.maxGain = maxGain;
        data.minMoney = minMoney;
        data.maxMoney = maxMoney;
        data.sleepHome = sleepHome;
        data.sleepEnd = sleepEnd;
        data.browse = browse;
        data.audit = audit;
        data.give = give;
        data.typeTaobao = typeTaobao;
        data.typeJd = typeJd;
        data.typeDouyin = typeDouyin;
        data.typePdd = typePdd;
        data.otherChannel = otherChannel;
        for (AcceptUser user : acceptUsers) {
            data.acceptUsers.add(user.copy());
        }
        data.customChecks.putAll(customChecks);
        data.customValues.putAll(customValues);
        return data;
    }

    /**
     * 序列化成 JSON，供 TaskStore 落盘。
     * acceptUsers / customChecks / customValues 这三个集合都要完整保留，
     * 否则重启后任务配置页的买号列表和 custom_views 段会变空。
     */
    public org.json.JSONObject toJson() {
        org.json.JSONObject json = new org.json.JSONObject();
        try {
            json.put("username", n(username));
            json.put("password", n(password));
            json.put("captcha", n(captcha));
            json.put("imei", n(imei));
            json.put("deviceId", n(deviceId));
            json.put("token", n(token));
            json.put("minGain", n(minGain));
            json.put("maxGain", n(maxGain));
            json.put("minMoney", n(minMoney));
            json.put("maxMoney", n(maxMoney));
            json.put("sleepHome", n(sleepHome));
            json.put("sleepEnd", n(sleepEnd));
            json.put("browse", browse);
            json.put("audit", audit);
            json.put("give", give);
            json.put("typeTaobao", typeTaobao);
            json.put("typeJd", typeJd);
            json.put("typeDouyin", typeDouyin);
            json.put("typePdd", typePdd);
            json.put("otherChannel", otherChannel);

            org.json.JSONArray users = new org.json.JSONArray();
            for (AcceptUser user : acceptUsers) {
                org.json.JSONObject one = new org.json.JSONObject();
                one.put("tag", n(user.tag));
                one.put("name", n(user.name));
                one.put("id", n(user.id));
                one.put("site", n(user.site));
                one.put("accountLevel", n(user.accountLevel));
                one.put("goodsProvince", n(user.goodsProvince));
                one.put("sex", n(user.sex));
                one.put("ages", n(user.ages));
                one.put("checked", user.checked);
                users.put(one);
            }
            json.put("acceptUsers", users);

            org.json.JSONObject checks = new org.json.JSONObject();
            for (Map.Entry<String, Boolean> entry : customChecks.entrySet()) {
                checks.put(entry.getKey(), entry.getValue() != null && entry.getValue());
            }
            json.put("customChecks", checks);

            org.json.JSONObject values = new org.json.JSONObject();
            for (Map.Entry<String, String> entry : customValues.entrySet()) {
                values.put(entry.getKey(), n(entry.getValue()));
            }
            json.put("customValues", values);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return json;
    }

    /** 从 JSON 还原，缺字段一律回落到类里的字段默认值 */
    public static TaskConfigData fromJson(org.json.JSONObject json) {
        TaskConfigData data = new TaskConfigData();
        if (json == null) {
            return data;
        }
        try {
            data.username = json.optString("username", "");
            data.password = json.optString("password", "");
            data.captcha = json.optString("captcha", "");
            data.imei = json.optString("imei", "");
            data.deviceId = json.optString("deviceId", "");
            data.token = json.optString("token", "");
            data.minGain = json.optString("minGain", "");
            data.maxGain = json.optString("maxGain", "");
            data.minMoney = json.optString("minMoney", "");
            data.maxMoney = json.optString("maxMoney", "");
            data.sleepHome = json.optString("sleepHome", "10");
            data.sleepEnd = json.optString("sleepEnd", "15");
            data.browse = json.optBoolean("browse", true);
            data.audit = json.optBoolean("audit", true);
            data.give = json.optBoolean("give", true);
            data.typeTaobao = json.optBoolean("typeTaobao", true);
            data.typeJd = json.optBoolean("typeJd", true);
            data.typeDouyin = json.optBoolean("typeDouyin", true);
            data.typePdd = json.optBoolean("typePdd", true);
            data.otherChannel = json.optBoolean("otherChannel", false);

            org.json.JSONArray users = json.optJSONArray("acceptUsers");
            if (users != null) {
                for (int i = 0; i < users.length(); i++) {
                    org.json.JSONObject one = users.optJSONObject(i);
                    if (one == null) {
                        continue;
                    }
                    AcceptUser user = new AcceptUser(
                            one.optString("tag", ""), one.optString("name", ""));
                    user.id = one.optString("id", "");
                    user.site = one.optString("site", "");
                    user.accountLevel = one.optString("accountLevel", "");
                    user.goodsProvince = one.optString("goodsProvince", "");
                    user.sex = one.optString("sex", "");
                    user.ages = one.optString("ages", "");
                    user.checked = one.optBoolean("checked", false);
                    data.acceptUsers.add(user);
                }
            }

            org.json.JSONObject checks = json.optJSONObject("customChecks");
            if (checks != null) {
                java.util.Iterator<String> it = checks.keys();
                while (it.hasNext()) {
                    String key = it.next();
                    data.customChecks.put(key, checks.optBoolean(key, false));
                }
            }

            org.json.JSONObject values = json.optJSONObject("customValues");
            if (values != null) {
                java.util.Iterator<String> it = values.keys();
                while (it.hasNext()) {
                    String key = it.next();
                    data.customValues.put(key, values.optString(key, ""));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return data;
    }

    private static String n(String value) {
        return value == null ? "" : value;
    }

    /**
     * 新建任务的初始值，逐项照抄原版 TaskSettingBean 的 <init>（字符串已解密）：
     *   minGain=0 / maxGain=9999 / minMoney=0 / maxMoney=99999
     *   sleepHome=10 / sleepEnd=15
     *   browse=false / audit=true / give=true / channel=true（channel=true 表示「默认通道」）
     * 原版新建任务时 setId 为空 → ViewModel 新建一个 TaskSettingBean，
     * 所以界面上进来就是这几个数，只有账号密码要自己填。
     */
    public static TaskConfigData defaults() {
        TaskConfigData data = new TaskConfigData();
        data.minGain = "0";
        data.maxGain = "9999";
        data.minMoney = "0";
        data.maxMoney = "99999";
        data.sleepHome = "10";
        data.sleepEnd = "15";
        data.browse = false;
        data.audit = true;
        data.give = true;
        data.otherChannel = false;
        return data;
    }

    /**
     * 没有服务器，按平台名造一份初始配置。
     * 「轻享购」的买号列表、佣金/垫付区间、提现密码这些默认值，都是从原版配置页
     * 实测截图（q2x.png / q3x.png）和 uiautomator 层级里抄下来的。
     */
    public static TaskConfigData demoFor(String title, String account) {
        // 原版编辑已有任务时直接用数据库里的 TaskSettingBean，字段都是齐的；
        // 本项目没有库，就用新建任务的默认值打底，保证回填后能直接确认保存。
        TaskConfigData data = defaults();
        data.username = account == null ? "" : account;
        data.password = "abc123";
        if ("轻享购".equals(title)) {
            data.acceptUsers.add(new AcceptUser("淘宝", "嗜烟如命只为想你"));
            data.acceptUsers.add(new AcceptUser("淘宝", "拾金不昧999"));
            data.acceptUsers.add(new AcceptUser("淘宝", "lixiang113949112"));
            data.acceptUsers.add(new AcceptUser("淘宝", "吴静12918"));
            data.acceptUsers.add(new AcceptUser("淘宝", "tb919872108"));
            data.acceptUsers.add(new AcceptUser("京东", "jd_79f24eb889f8a"));
            data.acceptUsers.add(new AcceptUser("快手", "1475829038"));
            data.acceptUsers.add(new AcceptUser("小红书", "179816491"));
            // 原版实测截图（q2x.png）里 8 个买号全是勾上的，说明这是已保存任务的状态
            for (AcceptUser user : data.acceptUsers) {
                user.checked = true;
            }
            data.setValue(TaskSetWhere.KEY_WITHDRAWAL_PWD, "");
            data.customChecks.put(TaskSetWhere.KEY_ALIBA_NO_ACCEPT, false);
        }
        return data;
    }
}
