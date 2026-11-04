package com.dox.dxo.miss;

import com.dox.dxo.TaskConfigData;
import com.dox.dxo.TaskItem;
import com.dox.dxo.TaskSetWhere;
import com.dox.dxo.TaskStore;

import android.util.Log;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 欢乐豆（pid 412 / platform=huanledou）执行器，对应原版 Lfa/r。
 *
 * 原版 Lfa/r 只有一个空构造，真正的执行逻辑在 libfyprotect.so 的 QVM 里
 * （h4.i.u1(TaskConfig) 等 PUBLIC NATIVE）。所以这里按 PROGRESS.md 第二十节
 * 实测到的协议顺序复刻，而不是照抄 ga.b 的 Java 方法体。
 *
 * ★ 多任务隔离 ★
 * 每个任务 new 一个 HuanLeDouExecutor，父类 TaskExecutorBase 里 new 一个
 * TaskHttpClient。client 自带连接池 + Cookie 表 + 头表，因此两个「欢乐豆」
 * 同时跑时 A 的登录态不会串到 B。原版对应 h4.h#V(boolean) 懒建 new fi.f(...)。
 *
 * 本类当前实现第一段（对应 20.5 的四步）：
 *   1. GET  /Wap/User/GetUserInfo          登录态预检
 *   2. POST /API/account/userlogin         登录（7 个 Field）
 *   3. GET  /Wap/User/GetUserInfo          登录后复检
 *   4. GET  /Wap/Home/GetBuyList?plat=1..4 拉 4 组可接单买号
 * 四个 plat 全空 → 红字「没有找到可接单买号」（Lga/b#j1 结尾的 t0(ERROR, ...)）。
 *
 * 下一段接入的是 Lga/b#t1 的主循环：X1("9") → j2() → V1(list) 一键派单 →
 * U1 申请接单 → 关键字分流。那部分字段语义还在逐个核对，先不写死。
 */
public class HuanLeDouExecutor extends TaskExecutorBase {

    private static final String TAG = "HuanLeDou";

    /** Lfa/r 所属平台，也是 platformsetwhere.platformhosts 的 pid */
    public static final int PID = 412;
    public static final String PLATFORM = "huanledou";

    /**
     * platformsetwhere 表 412 行的 platformhosts 原文（4 个地址，逗号分隔）：
     *   http://qq.mk1688.top,http://tth.mk1688.top,
     *   http://uu.mk1688.top,http://154.201.65.138
     * 实测链路走的是第一个 qq.mk1688.top。
     */
    private static final String[] DEFAULT_HOSTS = {
            "http://qq.mk1688.top",
            "http://tth.mk1688.top",
            "http://uu.mk1688.top",
            "http://154.201.65.138",
    };

    /**
     * 原版 bi.h#j() 取的固定 UA（真机 SharedPreferences 里的 INFO_UA）。
     * 原版只有在取常量失败时才退化成 new WebView(ctx).getSettings().getUserAgentString()，
     * 本项目直接写死，不建 WebView。
     */
    static final String INFO_UA = "Mozilla/5.0 (Linux; Android 14; 25060RK16C Build/UQ1A.240205.11021056; wv) "
            + "AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/146.7680.119 Mobile Safari/537.36";

    // ---- 接口路径，来自 ga/a$a 的 Retrofit 注解 ----
    private static final String PATH_USER_INFO = "/Wap/User/GetUserInfo";
    private static final String PATH_LOGIN = "/API/account/userlogin";
    private static final String PATH_BUY_LIST = "/Wap/Home/GetBuyList";

    /** Lga/b#j1 里写死的 4 个平台编号（1 淘宝 / 2 京东 / 3 拼多多 / 4 抖音） */
    private static final String[] PLAT_IDS = {"1", "2", "3", "4"};

    /** 本次拉到的可接单买号，下一段的主循环会用到 */
    private final List<AcceptUserEntity> buyUsers = new ArrayList<>();

    public HuanLeDouExecutor(TaskItem task, Listener listener) {
        super(task, listener);
        // 父类构造里 firstHost() 已经给 client 设过 baseHost，但 currentHost 还是空，
        // 这里走一次完整的轮换，把「当前 host」也落到本实例上。
        rotateHost();
        applyHeaders();
    }

    // ------------------------------------------------------------------
    // host 池
    // ------------------------------------------------------------------

    /**
     * 4 个默认地址，允许被配置页「接单网址选择」（custom_views.api_service_host）覆盖。
     * 原版 h4/h#F("api_service_host", "") 就是读这个自定义控件，
     * 用户填了就只用填的那个地址，没填才用 platformhosts。
     */
    @Override
    protected List<String> hostPool() {
        List<String> out = new ArrayList<>();
        String custom = config == null ? "" : nz(config.value(TaskSetWhere.KEY_API_SERVICE_HOST)).trim();
        if (custom.length() > 0) {
            // 兼容用户填多个地址（逗号 / 换行 / 空格分隔）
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

    // ------------------------------------------------------------------
    // 请求头（对应 ga/b#z）
    // ------------------------------------------------------------------

    /**
     * 对应 Lga/b#z(Request.Builder) 注入的三个头：
     *   X-Requested-With: XMLHttpRequest
     *   User-Agent:       bi.h#j()（本类用 INFO_UA 常量）
     *   Referer:          String.format("/Wap/Account/Login", <当前 host>)
     *
     * 注意 Referer 的格式串里其实没有 %s（反编译确认原文就是 "/Wap/Account/Login"），
     * 传进去的 host 会被 String.format 忽略，所以值恒定。这里照抄，不擅自补占位符。
     */
    private void applyHeaders() {
        http.setUserAgent(INFO_UA);
        http.putHeader("X-Requested-With", "XMLHttpRequest");
        http.putHeader("Referer", refererOf(currentHost()));
    }

    private static String refererOf(String host) {
        return String.format(Locale.CHINA, "/Wap/Account/Login", host);
    }

    // ------------------------------------------------------------------
    // 模板方法
    // ------------------------------------------------------------------

    @Override
    public void execute() throws ExecError, ExecSuccess, InterruptedException {
        // ---------- 1~3. 预检 + 登录 + 复检 ----------
        getUserInfo();
        login();
        getUserInfo();

        // ---------- 4. 拉 4 组可接单买号 ----------
        buyUsers.clear();
        loadBuyUsers();

        if (buyUsers.isEmpty()) {
            // Lga/b#j1 结尾：p0() + t0(ERROR, "没有找到可接单买号")
            t0(STATE_ERROR, "没有找到可接单买号");
            return;
        }

        // 有买号才继续。主循环（Lga/b#t1 → V1 → U1）是下一段的内容，
        // 这里先把结果回写配置（配置页「更改任务」能直接看到并勾选），
        // 再把数量落到列表第二行，任务保持 RUN，用户可以正常点停止。
        publishAcceptUsers();

        int selected = 0;
        for (AcceptUserEntity user : buyUsers) {
            if (isSelected(user)) {
                selected++;
            }
            Log.i(TAG, tag() + "buyer " + user.account + " site=" + user.site
                    + " level=" + user.accountLevel);
        }
        Log.i(TAG, tag() + "已勾选买号 " + selected + "/" + buyUsers.size());
        message("可接单买号 %s 个", buyUsers.size());
    }

    /**
     * 用户在配置页勾掉的买号不再参与接单。
     * 对应原版 Lga/b#t1 里 `getAcceptUsers()` 经 h4.h#C(List) 过滤那一步：
     * 配置里查不到（第一次跑、还没保存过）时按「默认勾选」处理。
     */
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
     * 把拉到的买号回写进任务配置，对应原版 Lga/b#j1 之后
     * TaskSettingBean#setAcceptUsers(...) + saveAndUpdate()：
     * 登录成功后买号立刻写进任务，「更改任务」进来就能看到、能勾选。
     *
     * 新拉到的买号默认勾选（原版 new AcceptUserEntity(Id, Account, true)），
     * 已经存在且用户取消过勾选的，按 key 沿用原勾选态。
     */
    private void publishAcceptUsers() {
        if (task() == null || task().config == null) {
            return;
        }
        List<TaskConfigData.AcceptUser> users = new ArrayList<>();
        for (AcceptUserEntity user : buyUsers) {
            String site = String.valueOf(user.site);
            TaskConfigData.AcceptUser item =
                    new TaskConfigData.AcceptUser(user.id, user.account, site, true);
            item.accountLevel = user.accountLevel;
            item.goodsProvince = user.goodsProvince;
            item.sex = user.sex;
            item.ages = user.ages;
            users.add(item);
        }
        task().config.mergeAcceptUsers(users);
        // 原版这里 saveAndUpdate()，本项目同步落盘，重启后买号列表还在
        TaskStore.save();
    }

    private String tag() {
        return task() == null ? "" : "[" + task().title + "/" + task().account + "] ";
    }

    // ------------------------------------------------------------------
    // 四步协议
    // ------------------------------------------------------------------

    /** 第 1 / 3 步：GET /Wap/User/GetUserInfo。未登录时返回一段跳转 script，这里不判内容。 */
    private void getUserInfo() {
        ExecResponse response = request(PATH_USER_INFO, null, null);
        Log.i(TAG, tag() + "GetUserInfo " + (response == null ? -1 : response.code()));
    }

    /**
     * 第 2 步：POST /API/account/userlogin，7 个 Field 顺序照 ga/a$a#A 的参数注解：
     *   userName / passWord / mobile / picCode / smsCode / loginType / roleType
     * 后四个原版传的都是明文常量：mobile=""、picCode=""、smsCode=""、loginType="1"、roleType="1"。
     *
     * 判定照 Lga/b#q1：
     *   parse 失败 → Q0(3, "正在登陆%s秒") 后重试一次，仍失败落「登陆失败！」
     *   code == 0  → u0("登陆成功") + sleep(1000)
     *   code != 0  → t0(ERROR, msg 兜底「登陆失败！」)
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

        // 原版给两次机会：第一次解析不出来先倒计时 3 秒，然后由 C1() 再走一遍
        for (int attempt = 0; attempt < 2; attempt++) {
            ExecResponse response = request(PATH_LOGIN, null, fields);
            JsonWrap json = new JsonWrap();
            if (json.parse(response == null ? "" : response.text())) {
                int code = json.intValue("code");
                String msg = json.get("msg", "登陆失败！");
                Log.i(TAG, tag() + "userlogin code=" + code + " msg=" + msg);
                if (code == 0) {
                    message("登陆成功");
                    // 原版紧接着 Thread.sleep(1000)，等 cookie 落盘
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
     * 第 4 步：Lga/b#j1 的 Java 版逐字复刻。
     *
     *   u0("正在读取接单信息")
     *   plat 数组 ["1","2","3","4"] 逐个 b2(plat) → GET /Wap/Home/GetBuyList?plat=<n>
     *   bi/n#G 解析失败 → Q0(2, "正在读取可接单账号...")
     *   每一项取 PlatformId / Id / Account / AccountLevel / GoodsProvince / Sex / Ages
     *   构造 AcceptUserEntity(Id, Account, true)，extras 塞四个字段 + site
     *   全空 → p0() + t0(ERROR, "没有找到可接单买号")
     */
    private void loadBuyUsers() throws ExecError, ExecSuccess, InterruptedException {
        message("正在读取接单信息");

        for (String plat : PLAT_IDS) {
            Map<String, String> query = new LinkedHashMap<>();
            query.put("plat", plat);
            ExecResponse response = request(PATH_BUY_LIST, query, null);

            JsonWrap json = new JsonWrap();
            if (!json.parse(response == null ? "" : response.text())) {
                // 原版这里不中断，倒计时 2 秒后继续拉下一个 plat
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
                buyUsers.add(user);
            }
        }

        // minSdk 21 不支持 Collection#removeIf（API 24），手工剔掉两头都空的占位项
        for (int i = buyUsers.size() - 1; i >= 0; i--) {
            AcceptUserEntity user = buyUsers.get(i);
            if (user.id.length() == 0 && user.account.length() == 0) {
                buyUsers.remove(i);
            }
        }
        Log.i(TAG, tag() + "GetBuyList 共 " + buyUsers.size() + " 个买号");
    }

    // ------------------------------------------------------------------
    // 请求封装：失败按 requestRetryNumber 重试
    // ------------------------------------------------------------------

    /**
     * 对应 h4/h#v(Call, int, int)：失败重试。次数取 where("requestRetryNumber", "3")。
     * AbortException（用户停止）不吞，直接往上抛给 TaskFragment。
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

    /** 对应 F("requestRetryNumber", "3")，解析失败就退回 3 */
    private int retryCount() {
        try {
            int value = Integer.parseInt(where("requestRetryNumber", "3"));
            return value < 0 ? 0 : value;
        } catch (Exception e) {
            return 3;
        }
    }
}
