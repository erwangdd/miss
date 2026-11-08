package com.dox.dxo;

import java.util.ArrayList;
import java.util.List;

/**
 * 平台对「任务配置页」的要求，对应原版 Lcom/xiao/jun/bean/task/PlatformSetWhere。
 *
 * 原版这个对象是服务器下发的、存在 LitePal 数据库里；本项目没有服务器，
 * 就按平台名在本地写死一份。默认值和原版 <init> 完全一致：
 *   uploadPic=false、optimumFrequency=true、limitBrokerage=true、
 *   captcha/showImei/showDeviceId/showToken=false、sleepHome="10"、sleepEnd="15"、
 *   acceptSelectMode=NORMAL、view="user,frequency,brokerage"、
 *   browse/audit/give/type/channel=false。
 *
 * view 决定配置页显示哪几段，逗号分隔，取值见 Li4/g：
 *   user / accept_user / frequency / content / channel / brokerage / custom_views
 */
public class TaskSetWhere {

    /**
     * custom_views 段的控件 key，对应原版 Lzh/d 里那 20 个字符串常量（解密后）。
     * 原版靠这些 key 把服务器下发的控件和布局里的 binding 对上号。
     */
    public static final String KEY_TEST = "test";
    public static final String KEY_CAPTURE_PACKETS = "capture_packets";
    public static final String KEY_APP_VERSION = "app_version";
    public static final String KEY_WITHDRAWAL_PWD = "withdrawal_pwd";
    public static final String KEY_ALIBA_NO_ACCEPT = "aliba_no_accept";
    public static final String KEY_CONTINUOUS_ACCEPT = "continuous_accept";
    public static final String KEY_RECEIVE_CANCEL = "receive_cancel";
    public static final String KEY_API_SERVICE_HOST = "api_service_host";
    public static final String KEY_GIFT_TYPE = "gift_type";
    public static final String KEY_MULTIPLE_CHECKED_VIEW = "multiple_checked_view";
    public static final String KEY_SINGLETON_CHECKED_VIEW = "singleton_checked_view";
    public static final String KEY_EXAMINE_TYPE = "examine_type";
    public static final String KEY_REFUND_TYPE = "refund_type";
    public static final String KEY_REFUND_BUSINESS_TYPE = "refund_business_type";
    public static final String KEY_PHYSICAL_GIFTS = "physical_gifts";
    public static final String KEY_ACCEPT_MODE = "accept_mode";
    public static final String KEY_REMIND_ABNORMAL_ORDER = "remind_abnormal_order";
    public static final String KEY_REMINDER_TIMER = "reminder_timer";
    public static final String KEY_TASK_TYPE_KAIFU = "task_type_kaifu";
    public static final String KEY_LINK_OPEN_URL = "link_open_url";

    /** 4 个买号开关，对应原版 Li4/a 的三个值（NORMAL 不用） */
    public static final int MODE_NORMAL = 0;
    public static final int MODE_MULTIPLE = 1;
    public static final int MODE_SINGLE = 2;

    public boolean uploadPic = false;
    public boolean optimumFrequency = true;
    public boolean limitBrokerage = true;

    public boolean captcha = false;
    public boolean showImei = false;
    public boolean showDeviceId = false;
    public boolean showToken = false;

    public String sleepHome = "10";
    public String sleepEnd = "15";

    /** 原版 getAcceptSelectMode()：MULTIPLE 显示两列复选框，SINGLE 显示下拉框 */
    public int acceptSelectMode = MODE_NORMAL;

    /** 原版 getView()：逗号分隔，split 后逐段建 Fragment */
    public String view = "user,frequency,brokerage";

    public boolean browse = false;
    public boolean audit = false;
    public boolean give = false;
    public boolean type = false;
    public boolean channel = false;

    /** custom_views 段里要显示的控件 key，见 Lzh/d 的 20 个常量 */
    public final List<String> customKeys = new ArrayList<>();

    /**
     * 原版 PlatformSetWhere#platformhosts：逗号分隔的接单网址池。
     * 「接单网址选择」（api_service_host）下拉框的选项就是它，见 Lzh/d#M()。
     * 改这里等于改原版数据库 platformsetwhere.platformhosts 列。
     */
    public String platformHosts = "";

    /**
     * 每个控件下发的提示文案（原版 PlatformSetWhere.customViewsData 里每个控件的 tip）。
     * 原版把 tip 当作控件标题或输入框 hint，所以同一个控件在不同平台文字可能不同：
     *   capture_packets 在「惠盟星选」是「请输入礼品关键词…」，在「小天鹅」是「每分钟第几秒接单…」
     */
    private final List<String[]> customTips = new ArrayList<>();

    /**
     * 原版 getTipMessage()：有值时进页面会弹「配置说明（建议）」。
     * 本项目按需求不弹任何提示，字段只保留作取证记录，不参与界面。
     */
    public String tipMessage = "";

    /**
     * 原版 Lh4/h#t0 写日志前会查 F("runlog", "close")，只有等于 "open" 才落日志。
     * 这个值来自 platformsetwhere.dataconfig 里的 "runlog" 键；本地 6 个平台的
     * dataconfig 里都没有这个键（只有 log:"0"），所以原版实机上日志页永远是空的。
     * 这里保留同名字段，默认值取原版 getData 的兜底参数 "close"。
     */
    public String runLog = "close";

    /** 原版 t0：`"open".equalsIgnoreCase(F("runlog", "close"))` */
    public boolean isRunLogOpen() {
        return "open".equalsIgnoreCase(runLog);
    }

    /**
     * 原版 PlatformSetWhere#dataconfig：服务器下发的键值对，h4/h#F(key, def) 就是查它。
     * 本项目按标题写死 6 个平台的原文；表里没有的平台返回 def。
     */
    public final java.util.Map<String, String> dataConfig = new java.util.LinkedHashMap<>();

    /** 对应 F(key, def)：没有该键返回 def */
    public String getData(String key, String def) {
        if (key == null) {
            return def;
        }
        String value = dataConfig.get(key);
        return value == null ? def : value;
    }

    /** 原版 getView() 的实现就是 split(",") */
    public String[] getView() {
        return view.split(",");
    }

    public boolean isUploadPic() {
        return uploadPic;
    }

    public boolean isOptimumFrequency() {
        return optimumFrequency;
    }

    public boolean isLimitBrokerage() {
        return limitBrokerage;
    }

    public boolean isCaptcha() {
        return captcha;
    }

    public boolean isShowImei() {
        return showImei;
    }

    public boolean isShowDeviceId() {
        return showDeviceId;
    }

    public boolean isShowToken() {
        return showToken;
    }

    public String getSleepHome() {
        return sleepHome;
    }

    public String getSleepEnd() {
        return sleepEnd;
    }

    public int getAcceptSelectMode() {
        return acceptSelectMode;
    }

    public boolean isBrowse() {
        return browse;
    }

    public boolean isAudit() {
        return audit;
    }

    public boolean isGive() {
        return give;
    }

    public boolean isType() {
        return type;
    }

    public boolean isChannel() {
        return channel;
    }

    public boolean hasCustomKey(String key) {
        for (String k : customKeys) {
            if (k.equalsIgnoreCase(key)) {
                return true;
            }
        }
        return false;
    }

    /** 该控件下发时给的 tip；没有下发过就返回空串 */
    public String customTip(String key) {
        for (String[] pair : customTips) {
            if (pair[0].equalsIgnoreCase(key)) {
                return pair[1];
            }
        }
        return "";
    }

    /**
     * 原版 Lzh/d#M()：把 platformhosts 按 "," split，逐段 trim，非空才加入列表。
     * 返回的就是「接单网址选择」下拉框的选项。
     */
    public List<String> hostList() {
        List<String> out = new ArrayList<>();
        if (platformHosts == null || platformHosts.length() == 0) {
            return out;
        }
        String[] parts = platformHosts.split(",");
        if (parts == null) {
            return out;
        }
        for (String part : parts) {
            String text = part.trim();
            if (text.length() > 0) {
                out.add(text);
            }
        }
        return out;
    }

    /** 登记一个控件和它的 tip（顺序即 bk.xml 里的布局顺序） */
    private void custom(String key, String tip) {
        customKeys.add(key);
        customTips.add(new String[]{key, tip});
    }

    /**
     * 各平台的配置要求，逐字段照抄原版数据库 platformsetwhere 表的 6 行数据
     * （/data/data/com.xiao.jun/databases/fybox_db_setting.db）。
     *
     * 这 6 行的公共部分：
     *   channel / type / give / browse / audit / showToken / showImei /
     *   showDeviceId / uploadPic / captcha 全部为 0，limitBrokerage 全部为 1，
     *   也就是「内容段」四小块一个都不显示、「通道段」不显示、佣金必须限制区间。
     *   所以 6 个平台都只有：账号 → 内容(空) → 买号 → [自定义控件] → 频率 → 佣金垫付。
     *
     * 表里没有的平台（新增平台、演示数据）用原版 <init> 的默认值兜底：
     *   view=user,frequency,brokerage、NORMAL、内置频率、10~15。
     */
    public static TaskSetWhere forTitle(String title) {
        TaskSetWhere where = new TaskSetWhere();
        if ("轻享购".equals(title)) {
            // pid 397
            where.view = "user,content,accept_user,custom_views,frequency,brokerage";
            where.acceptSelectMode = MODE_MULTIPLE;
            where.optimumFrequency = true;
            where.limitBrokerage = true;
            where.sleepHome = "31";
            where.sleepEnd = "31";
            where.custom(KEY_ALIBA_NO_ACCEPT, "不接1688、咸鱼任务（接到自动取消任务）");
            where.custom(KEY_WITHDRAWAL_PWD, "提现密码（可忽略不输入）");
        } else if ("仙女座/秒度".equals(title)) {
            // pid 426
            where.view = "user,content,accept_user,frequency,brokerage";
            where.acceptSelectMode = MODE_MULTIPLE;
            where.optimumFrequency = true;
            where.limitBrokerage = true;
            where.sleepHome = "20";
            where.sleepEnd = "25";
        } else if ("蜘蛛侠".equals(title)) {
            // pid 422：唯一一个 NORMAL（既不显示多选买号，也不显示下拉买号）
            where.view = "user,content,accept_user,frequency,brokerage";
            where.acceptSelectMode = MODE_NORMAL;
            where.optimumFrequency = false;
            where.limitBrokerage = true;
            where.sleepHome = "10";
            where.sleepEnd = "15";
        } else if ("新惠拾代".equals(title)) {
            // pid 416
            where.view = "user,content,accept_user,custom_views,frequency,brokerage";
            where.acceptSelectMode = MODE_MULTIPLE;
            where.optimumFrequency = false;
            where.limitBrokerage = true;
            where.sleepHome = "8";
            where.sleepEnd = "10";
            where.custom(KEY_CONTINUOUS_ACCEPT, "是否连续接单");
            where.custom(KEY_CAPTURE_PACKETS, "请输入礼品关键词，多个词用竖线分割");
            where.tipMessage = "佣金设置就是实际支付金额，可以自己卡一下";
        } else if ("惠盟星选".equals(title)) {
            // pid 353，和 416 完全一样
            where.view = "user,content,accept_user,custom_views,frequency,brokerage";
            where.acceptSelectMode = MODE_MULTIPLE;
            where.optimumFrequency = false;
            where.limitBrokerage = true;
            where.sleepHome = "8";
            where.sleepEnd = "10";
            where.custom(KEY_CONTINUOUS_ACCEPT, "是否连续接单");
            where.custom(KEY_CAPTURE_PACKETS, "请输入礼品关键词，多个词用竖线分割");
            where.tipMessage = "佣金设置就是实际支付金额，可以自己卡一下";
        } else if ("欢乐豆".equals(title)) {
            // pid 412：platformsetwhere 第 2 行，唯一一个带 api_service_host 自定义控件的
            // 原文：view=user,content,accept_user,custom_views,frequency,brokerage
            //       dataconfig={"dnsType":"call"}、sleepHome=5、sleepEnd=8
            //       customViewsData=[{"type":1,"control":"api_service_host",
            //                         "defaultValue":"","tip":"接单网址选择","visibility":true}]
            where.view = "user,content,accept_user,custom_views,frequency,brokerage";
            where.acceptSelectMode = MODE_MULTIPLE;
            where.optimumFrequency = false;
            where.limitBrokerage = true;
            where.sleepHome = "5";
            where.sleepEnd = "8";
            where.custom(KEY_API_SERVICE_HOST, "接单网址选择");
            where.platformHosts =
                    "http://qq.mk1688.top,http://tth.mk1688.top,http://uu.mk1688.top,http://154.201.65.138";
            // 原版 platformsetwhere.dataconfig 原文只有 dnsType，其余键都走 F() 的默认值
            where.dataConfig.put("dnsType", "call");
        } else if ("小天鹅/小蜗牛".equals(title)) {
            // pid 94：三个自定义控件，顺序按 bk.xml 布局顺序 → 提现密码、返款方式、接单秒数
            where.view = "user,content,accept_user,custom_views,frequency,brokerage";
            where.acceptSelectMode = MODE_MULTIPLE;
            where.optimumFrequency = false;
            where.limitBrokerage = true;
            where.sleepHome = "10";
            where.sleepEnd = "15";
            where.custom(KEY_WITHDRAWAL_PWD, "提现密码（可忽略不输入）");
            where.custom(KEY_REFUND_TYPE, "返款方式");
            where.custom(KEY_CAPTURE_PACKETS, "每分钟第几秒接单，不输入为自动");
        }
        return where;
    }
}
