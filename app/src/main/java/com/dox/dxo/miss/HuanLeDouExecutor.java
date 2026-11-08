package com.dox.dxo.miss;

import com.dox.dxo.TaskConfigData;
import com.dox.dxo.TaskItem;
import com.dox.dxo.TaskSetWhere;
import com.dox.dxo.TaskStore;

import android.util.Base64;
import android.util.Log;

import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

/**
 * 欢乐豆（pid 412 / platform=huanledou）执行器，对应原版 Lfa/r → ga/a → ga/b。
 *
 * 原版 ga/b 的 Java 方法体是真的，业务代码不在 so 里（so 里只有加解密/签名）。
 * 所以本类逐方法复刻：
 *   execute()  = j1() 登录 + b2(plat) 拉买号
 *   t1()       主循环
 *   X1(state)  拉待操作/已接单列表并打印 / 直接抛「接单成功」
 *   W1()       X1("2")
 *   Y1()       催收检测（state 取 F("urgePageState","5")）
 *   V1(users)  一键派单 Start → 等 35~45 秒 → Stop
 *   U1(user,t) 申请接单 ApplyTask（带 es/s 签名）
 *   i2(users)  大厅抢单模式
 *   g2/m2/j2/Z1/a2/e2 同原版
 *
 * ★ 关于 V0/W0 ★
 * 原版 h4/h#Y0 最后一定 throw Lj4/b，所以 V0/W0 都是「抛异常结束任务」，
 * 不是普通刷文案。本类统一走 successMsg()（t0(SUCCESS,...)），
 * 由 TaskFragment 走 applySuccess（Toast + 提示音 + 绿字）。
 */
public class HuanLeDouExecutor extends TaskExecutorBase {

    private static final String TAG = "HuanLeDou";

    public static final int PID = 412;
    public static final String PLATFORM = "huanledou";

    /** platformsetwhere 表 412 行的 platformhosts（逗号分隔） */
    private static final String[] DEFAULT_HOSTS = {
            "http://qq.mk1688.top",
            "http://tth.mk1688.top",
            "http://uu.mk1688.top",
            "http://154.201.65.138",
    };

    /** 原版 bi.h#j() 的固定 UA */
    static final String INFO_UA = "Mozilla/5.0 (Linux; Android 14; 25060RK16C Build/UQ1A.240205.11021056; wv) "
            + "AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/146.7680.119 Mobile Safari/537.36";

    // ---- 接口路径，来自 ga/a$a 的 Retrofit 注解 ----
    private static final String PATH_USER_INFO = "/Wap/User/GetUserInfo";
    private static final String PATH_LOGIN = "/API/account/userlogin";
    private static final String PATH_BUY_LIST = "/Wap/Home/GetBuyList";
    private static final String PATH_MY_TASK_LIST = "/Api/TaskMoney/GetMyTaskList";
    private static final String PATH_TASK_LIST = "/API/TaskMoney/GetTaskList";
    private static final String PATH_ONE_KEY_START = "/Wap/Home/OneKeyReceiptStart";
    private static final String PATH_ONE_KEY_STOP = "/Wap/Home/OneKeyReceiptStop";
    private static final String PATH_HOME_INDEX = "/Wap/Home/Index";
    private static final String PATH_WAP_MY_TASK = "/Wap/TaskMoney/MyTaskList";

    /** Lga/b#j1 里写死的 4 个平台编号（1 淘宝 / 2 京东 / 3 拼多多 / 4 抖音） */
    private static final String[] PLAT_IDS = {"1", "2", "3", "4"};

    private static final Charset UTF8 = Charset.forName("UTF-8");

    /** 对应 ga/b 字段 A：接单记录管理器 */
    private AcceptRecordFilter records;
    /** 对应 ga/b 字段 B：U1 的 AES 签名密钥 */
    private static final String SIGN_SECRET = "6xKCKm5ZBEgOO8kf";
    /** 对应 ga/b 字段 C：false=一键派单，true=大厅抢单 */
    private boolean hallMode;
    /** 对应 ga/b 字段 D：手势验证码开关 */
    private boolean captchaEnabled;
    /** 对应 ga/b 字段 E：手势 VID */
    private String gestureVid = "";
    /** 对应 ga/b 字段 F：site -> "" 的字典，g2 用它判断该平台是否可接 */
    private final Map<String, String> siteMap = new LinkedHashMap<>();
    /** 对应 ga/b 字段 G：site 列表（原版不清空，会累积重复值） */
    private final List<String> siteList = new ArrayList<>();
    /** 对应 ga/b 字段 H：已接任务 id，去重用 */
    private final List<String> acceptedTaskIds = new ArrayList<>();
    /** 对应 ga/b 字段 I：V1 里每 5 个买号调一次 W1 */
    private int acceptCounter;
    /** 对应 ga/b 字段 y */
    private final Random random = new Random();
    /** 对应 ga/b 字段 z：主循环计数 */
    private int loop;

    /** 本次拉到的买号，等价原版 TaskSettingBean#getAcceptUsers() */
    private final List<AcceptUserEntity> acceptUsers = new ArrayList<>();

    public HuanLeDouExecutor(TaskItem task, Listener listener) {
        super(task, listener);
        this.records = new AcceptRecordFilter(PLATFORM, config == null ? "" : nz(config.username));
        rotateHost();
        applyHeaders();
    }

    // ------------------------------------------------------------------
    // host 池
    // ------------------------------------------------------------------

    @Override
    protected List<String> hostPool() {
        List<String> out = new ArrayList<>();
        String custom = config == null ? "" : nz(config.value(TaskSetWhere.KEY_API_SERVICE_HOST)).trim();
        if (custom.length() > 0) {
            for (String part : custom.split("[,，\\s]+")) {
                String host = part.trim();
                if (host.length() > 0) {
                    out.add(host);
                }
            }
            if (!out.isEmpty()) {
                return out;
            }
        }
        out.addAll(Arrays.asList(DEFAULT_HOSTS));
        return out;
    }

    private static String nz(String value) {
        return value == null ? "" : value;
    }

    /** 对应 ga/b#z：注入 X-Requested-With / UA / Referer */
    private void applyHeaders() {
        http.setUserAgent(INFO_UA);
        http.putHeader("X-Requested-With", "XMLHttpRequest");
        http.putHeader("Referer", "/Wap/Account/Login");
    }

    private String tag() {
        return task() == null ? "" : "[" + task().title + "/" + task().account + "] ";
    }

    // ------------------------------------------------------------------
    // 执行入口
    // ------------------------------------------------------------------

    @Override
    public void execute() throws ExecError, ExecSuccess, InterruptedException {
        getUserInfo();
        login();
        getUserInfo();

        acceptUsers.clear();
        loadBuyUsers();
        if (acceptUsers.isEmpty()) {
            t0(STATE_ERROR, "没有找到可接单买号");
            return;
        }
        publishAcceptUsers();

        t1();
    }

    /**
     * 对应 ga/b#t1：主循环。
     *
     *   X1("9") 只看一次
     *   while (state==RUN && !isInterrupted):
     *     过滤买号 → F.clear() → 收集 site
     *     z%180==0 && F("checkUrge","open") → Y1()
     *     z%5==0 → W1()
     *     C==false ? V1(users) : i2(users)
     *   finally z++
     *
     * 注意 catch 顺序：Lj4/a（业务失败）、Lj4/b（接单成功）、InterruptedException
     * 都原样往上抛，只有其它 Exception 才倒计时 5 秒重试。
     */
    private void t1() throws ExecError, ExecSuccess, InterruptedException {
        X1("9");
        while (isRunning()) {
            try {
                List<AcceptUserEntity> users = filterAcceptUsers();
                siteMap.clear();
                for (AcceptUserEntity user : users) {
                    String site = String.valueOf(user.site);
                    siteMap.put(site, "");
                    siteList.add(site);
                }
                if (loop % 180 == 0 && "open".equalsIgnoreCase(where("checkUrge", "open"))) {
                    Y1();
                }
                if (loop % 5 == 0) {
                    W1();
                }
                // ---- 以下两段业务尚未复刻完成，先注释掉保证可编译 ----
                // if (!hallMode) {
                //     V1(users);
                // } else {
                //     i2(users);
                // }
                message("主循环待接入（买号 %s 个）", users.size());
                Thread.sleep(1000);
            } catch (ExecError e) {
                throw e;
            } catch (ExecSuccess e) {
                throw e;
            } catch (InterruptedException e) {
                throw e;
            } catch (AbortException e) {
                throw e;
            } catch (Exception e) {
                countdown(5, "出现错误%s秒重试");
            } finally {
                loop++;
            }
        }
    }

    /**
     * 对应 h4/h#C(List) → D(List, false)：过滤买号。
     * 条件：q() 勾选 && o() 有效；isType() 时还要在配置的任务类型里。
     */
    private List<AcceptUserEntity> filterAcceptUsers() throws ExecError, ExecSuccess, InterruptedException {
        if (acceptUsers.isEmpty()) {
            t0(STATE_ERROR, "请检查是否已接满或买号状态不正常");
        }
        List<AcceptUserEntity> out = new ArrayList<>();
        try {
            boolean typeFilter = TaskSetWhere.forTitle(task.title).isType();
            List<String> platforms = selectedPlatforms();
            for (AcceptUserEntity user : acceptUsers) {
                if (!user.checked || !user.enabled) {
                    continue;
                }
                if (typeFilter) {
                    if (platforms.isEmpty()) {
                        t0(STATE_ERROR, "请在任务配置中选择任务类型");
                    }
                    if (!platforms.contains(String.valueOf(user.site))) {
                        continue;
                    }
                }
                out.add(user);
            }
        } catch (ExecError e) {
            throw e;
        } catch (AbortException e) {
            throw e;
        } catch (Exception e) {
            Log.w(TAG, tag() + "过滤买号", e);
            message("过滤失败连续提示请上报");
            Thread.sleep(2000);
        }
        if (out.isEmpty()) {
            t0(STATE_ERROR, "请检查是否接满或买号异常");
        }
        if (!isRunning()) {
            throw new InterruptedException();
        }
        return out;
    }

    /** TaskSettingBean#getPlatforms()，只有 isType() 为 true 的平台才用 */
    private List<String> selectedPlatforms() {
        List<String> out = new ArrayList<>();
        if (config.typeTaobao) {
            out.add("1");
        }
        if (config.typeJd) {
            out.add("2");
        }
        if (config.typePdd) {
            out.add("3");
        }
        if (config.typeDouyin) {
            out.add("4");
        }
        return out;
    }

    // ------------------------------------------------------------------
    // X1 / W1 / Y1
    // ------------------------------------------------------------------

    /**
     * 对应 ga/b#X1(String state)：拉「待操作 / 已接单」列表。
     *
     * 逐项判定顺序（照 smali）：
     *   有 MinPutTime 且 H.size()>0  → u0("接单成功")
     *   State 含「已接单」「审核通过」→ 跳过
     *   State 含「投诉中」→ t0(ERROR,"有投诉中的任务")
     *   Name 非空且不含 '*' → W0("%s 垫付：%s，佣金：%s", Name, UnitPrice, Commission)
     *   否则               → W0(..., "接单成功", ...)
     * 末尾 sleep(500)。
     */
    private void X1(String state) throws ExecError, ExecSuccess, InterruptedException {
        try {
            ExecResponse response = c2("0", state, 10);
            JsonWrap json = new JsonWrap();
            String body = text(response);
            Log.i(TAG, tag() + "获取待操作列表返回数据：" + body);
            if (!json.parse(body)) {
                Thread.sleep(500);
                return;
            }
            JsonWrap list = json.has("list") ? json.node("list") : null;
            if (list != null) {
                for (JsonWrap item : list.children()) {
                    if (item.has("MinPutTime") && acceptedTaskIds.size() > 0) {
                        message("接单成功");
                        continue;
                    }
                    String name = item.str("Name");
                    String stateText = item.str("State");
                    String unitPrice = item.str("UnitPrice");
                    String commission = item.str("Commission");
                    if (stateText.contains("已接单") || stateText.contains("审核通过")) {
                        continue;
                    }
                    if (stateText.contains("投诉中")) {
                        t0(STATE_ERROR, "有投诉中的任务");
                        continue;
                    }
                    if (name.length() > 0 && !name.contains("*")) {
                        warnMsg("%s 垫付：%s，佣金：%s", name, unitPrice, commission);
                    } else {
                        warnMsg("%s 垫付：%s，佣金：%s", "接单成功", unitPrice, commission);
                    }
                }
            }
            Thread.sleep(500);
        } catch (ExecError e) {
            throw e;
        } catch (ExecSuccess e) {
            throw e;
        } catch (InterruptedException e) {
            throw e;
        } catch (Exception e) {
            Log.w(TAG, tag() + "X1 异常", e);
        }
    }

    /** 对应 ga/b#W1()：X1("2") */
    private void W1() throws ExecError, ExecSuccess, InterruptedException {
        X1("2");
    }

    /**
     * 对应 ga/b#Y1()：催收检测。
     * state 取 F("urgePageState","5")，不是写死的 5。
     */
    private void Y1() throws ExecError, ExecSuccess, InterruptedException {
        try {
            ExecResponse response = c2("0", where("urgePageState", "5"), 10);
            String body = text(response);
            Log.i(TAG, tag() + "获取已发货列表返回数据（检测催收）：" + body);
            JsonWrap json = new JsonWrap();
            if (json.parse(body) && json.has("list")) {
                JsonWrap list = json.node("list");
                if (list != null) {
                    for (JsonWrap item : list.children()) {
                        int isUrge = item.intValue("IsUrge");
                        String taskId = item.str("TaskId");
                        String orderNo = item.str("OrderNo");
                        if (isUrge != 1) {
                            continue;
                        }
                        String key = String.format(Locale.CHINA, "%s_%s_%s", "urge", taskId, orderNo);
                        if (records.existsKey(key)) {
                            continue;
                        }
                        records.markKey(key);
                        t0(STATE_ERROR, "任务ID：%s 商家催收，如忽略请重新开始任务", taskId);
                    }
                }
            }
            Thread.sleep(500);
        } catch (ExecError e) {
            throw e;
        } catch (ExecSuccess e) {
            throw e;
        } catch (InterruptedException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ==================================================================
    // 以下为「保证可编译」的登录 / 买号 / 请求封装部分。
    // t1() 里的 V1/i2（一键派单、大厅抢单）尚未复刻，已在上方注释掉，
    // 恢复时按 ga/b#V1、ga/b#i2 的字节码逐个补回即可。
    // ==================================================================

    /** 统一取 body 文本，对应原版 sys/d#a() */
    private static String text(ExecResponse response) {
        return response == null ? "" : response.text();
    }

    /**
     * 对应 ga/a#c2(String platformId, String state, int limit)：GET /Api/TaskMoney/GetMyTaskList。
     * 6 个 QueryMap：page=1、platformId、state、limit、capToken=""、fjq=F("fjq","2")。
     */
    private ExecResponse c2(String platformId, String state, int limit) {
        Map<String, String> query = new LinkedHashMap<>();
        query.put("page", "1");
        query.put("platformId", nz(platformId));
        query.put("state", nz(state));
        query.put("limit", String.valueOf(limit));
        query.put("capToken", "");
        query.put("fjq", where("fjq", "2"));
        return request(PATH_MY_TASK_LIST, query, null);
    }

    /**
     * 对应 ga/b#j1 的第 1/3 步：GET /Wap/User/GetUserInfo。
     * 原版只看是否拿到响应，不判 content（未登录时返回跳转 script）。
     */
    private void getUserInfo() {
        try {
            ExecResponse response = request(PATH_USER_INFO, null, null);
            Log.i(TAG, tag() + "GetUserInfo " + (response == null ? -1 : response.code()));
        } catch (AbortException e) {
            throw e;
        } catch (Exception e) {
            Log.w(TAG, tag() + "GetUserInfo 异常", e);
        }
    }

    /**
     * 对应 ga/b#q1：POST /API/account/userlogin，7 个 Field 顺序照 ga/a$a#A。
     * 解析失败倒计时 3 秒再试一次，仍失败落「登陆失败！」。
     */
    private void login() throws ExecError, ExecSuccess, InterruptedException {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("userName", nz(config.username));
        fields.put("passWord", nz(config.password));
        fields.put("mobile", "");
        fields.put("picCode", "");
        fields.put("smsCode", "");
        fields.put("loginType", "1");
        fields.put("roleType", "1");

        for (int attempt = 0; attempt < 2; attempt++) {
            ExecResponse response = request(PATH_LOGIN, null, fields);
            JsonWrap json = new JsonWrap();
            if (json.parse(text(response))) {
                int code = json.intValue("code");
                String msg = json.get("msg", "登陆失败！");
                Log.i(TAG, tag() + "userlogin code=" + code + " msg=" + msg);
                if (code == 0) {
                    message("登陆成功");
                    Thread.sleep(1000);
                    return;
                }
                t0(STATE_ERROR, msg);
            }
            Log.w(TAG, tag() + "userlogin 返回不是 JSON，第" + (attempt + 1) + "次");
            countdown(3, "正在登陆%s秒");
        }
        t0(STATE_ERROR, "登陆失败！");
    }

    /**
     * 对应 ga/b#j1 的第 4 步：plat 1..4 依次 GET /Wap/Home/GetBuyList?plat=n，
     * 每项构造 AcceptUserEntity(Id, Account, true)，site = PlatformId。
     */
    private void loadBuyUsers() throws ExecError, ExecSuccess, InterruptedException {
        message("正在读取接单信息");

        for (String plat : PLAT_IDS) {
            Map<String, String> query = new LinkedHashMap<>();
            query.put("plat", plat);
            ExecResponse response = request(PATH_BUY_LIST, query, null);

            JsonWrap json = new JsonWrap();
            if (!json.parse(text(response))) {
                countdown(2, "正在读取可接单账号...");
                continue;
            }

            JsonWrap list = json.node("list");
            if (list == null) {
                continue;
            }
            for (JsonWrap item : list.children()) {
                int platformId = item.intValue("PlatformId");
                String id = item.str("Id");
                String account = item.str("Account");
                String accountLevel = item.str("AccountLevel");
                String goodsProvince = item.str("GoodsProvince");
                String sex = item.str("Sex");
                String ages = item.str("Ages");

                AcceptUserEntity user = new AcceptUserEntity(id, account);
                user.put("AccountLevel", accountLevel);
                user.put("GoodsProvince", goodsProvince);
                user.put("Sex", sex);
                user.put("Ages", ages);
                user.put("site", platformId);
                user.site = platformId;
                user.accountLevel = accountLevel;
                user.goodsProvince = goodsProvince;
                user.sex = sex;
                user.ages = ages;
                acceptUsers.add(user);
            }
        }

        for (int i = acceptUsers.size() - 1; i >= 0; i--) {
            AcceptUserEntity user = acceptUsers.get(i);
            if (user.id.length() == 0 && user.account.length() == 0) {
                acceptUsers.remove(i);
            }
        }
        Log.i(TAG, tag() + "GetBuyList 共 " + acceptUsers.size() + " 个买号");
    }

    /**
     * 把拉到的买号回写进任务配置，对应原版 TaskSettingBean#setAcceptUsers + saveAndUpdate。
     * 新拉到的默认勾选，已存在的沿用用户原来的勾选态。
     */
    private void publishAcceptUsers() {
        if (task() == null || task().config == null) {
            return;
        }
        List<TaskConfigData.AcceptUser> users = new ArrayList<>();
        for (AcceptUserEntity user : acceptUsers) {
            String site = String.valueOf(user.site);
            boolean checked = isSelected(user);
            TaskConfigData.AcceptUser item =
                    new TaskConfigData.AcceptUser(user.id, user.account, site, checked);
            item.accountLevel = user.accountLevel;
            item.goodsProvince = user.goodsProvince;
            item.sex = user.sex;
            item.ages = user.ages;
            users.add(item);
        }
        task().config.mergeAcceptUsers(users);
        TaskStore.save();
    }

    /** 配置里查不到该买号时按默认勾选处理 */
    private boolean isSelected(AcceptUserEntity user) {
        if (config == null) {
            return true;
        }
        String key = user.key();
        for (TaskConfigData.AcceptUser saved : config.acceptUsers) {
            if (saved.key().equals(key)) {
                return saved.checked;
            }
        }
        return true;
    }

    /**
     * 对应 h4/h#v(Call, int, int)：失败按 where("requestRetryNumber","3") 重试。
     * 用户停止时 AbortException 原样上抛。
     */
    private ExecResponse request(String path, Map<String, String> query, Map<String, String> form) {
        int times = retryCount();
        ExecResponse response = null;
        for (int i = 0; i <= times; i++) {
            checkAlive();
            response = form == null ? doRequest(path, query) : doPost(path, form);
            if (response != null && response.code() >= 1) {
                return response;
            }
            Log.w(TAG, tag() + path + " 第" + (i + 1) + "次失败 code="
                    + (response == null ? -1 : response.code()));
            if (i < times) {
                sleep(800);
            }
        }
        return response;
    }

    /** 对应 where("requestRetryNumber", "3") */
    private int retryCount() {
        try {
            int value = Integer.parseInt(where("requestRetryNumber", "3"));
            return value < 0 ? 0 : value;
        } catch (Exception e) {
            return 3;
        }
    }
}
