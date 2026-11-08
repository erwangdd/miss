package com.dox.dxo.miss;

import com.dox.dxo.TaskConfigData;
import com.dox.dxo.TaskItem;
import com.dox.dxo.TaskSetWhere;

import android.util.Log;

import java.util.LinkedList;
import java.util.List;
import java.util.Locale;

/**
 * 执行器基类，对应原版 Lh4/h（再往上 h4/i → h4/b → ga/b → ga/a → 具体平台）。
 *
 * 原版这条继承链上真正在 Java 层能跑的逻辑只有「宿主 / 重试 / 文案 / 日志 / 倒计时」，
 * 业务接口顺序在 libfyprotect.so 的 QVM 里。本项目把这些宿主能力在这里一次性实现，
 * 各平台执行器（目前只有欢乐豆）继承它、按 PROGRESS.md 20.5 的协议串行发请求。
 *
 * 逐方法对应：
 *   T()        → task()      取当前任务
 *   F(k, def)  → where(k,def) 取 platformsetwhere 里的配置
 *   X()        → rotateHost() 换 host（原版 LinkedList getFirst + pop）
 *   z(builder) → 由 TaskHttpClient 注入 UA
 *   s(Call)    → doRequest() 发一次请求并判定状态码
 *   v(Call,n,ms)→ retry()    失败重试
 *   t0(state,msg,args) → 三种落点：写 message / 抛 ExecError / 什么都不做
 *   u0(msg,args)→ message()  等价 t0(RUN, ...)
 *   V0(msg)    → successMsg()等价 t0(SUCCESS, ...)
 *   Q0(n,msg)  → countdown()  倒计时，每秒刷新一次 message
 *   x0(bool)   → addFailureNumber() 记失败次数
 */
public abstract class TaskExecutorBase {

    private static final String TAG = "TaskExecutor";

    /** 对应 i4/h 的 5 个状态（与原版枚举序数一致） */
    public static final int STATE_STOP = 0;
    public static final int STATE_RUN = 1;
    public static final int STATE_CLOSING = 2;
    public static final int STATE_ERROR = 3;
    public static final int STATE_SUCCESS = 4;

    /** 任务回写通道，由 TaskFragment 实现 */
    public interface Listener {
        /** 对应 TaskConfig#setMessage：RUN 状态下列表第二行文字 */
        void onMessage(String message);

        /** 对应 Lj4/a 被捕获：置 ERROR，message 变红字 */
        void onError(String message);

        /** 对应 Lj4/b 被捕获：Toast + 提示音 + 今日接单记录，置 SUCCESS */
        void onSuccess(String message);

        /** 对应 progress 日志（runlog=open 才真正落行） */
        void onLog(String line);
    }

    protected final TaskItem task;
    protected final TaskConfigData config;
    protected final TaskHttpClient http;
    protected final Listener listener;

    /** 对应 h4/h 的 host 池队列：X() 取第一个再 pop，用完自动轮换 */
    private final LinkedList<String> hosts = new LinkedList<>();
    /** 对应 h4/h#b：当前 host */
    private String currentHost = "";

    /** 对应 h4/h 的失败计数，x0(false) 加一、x0(true) 清零（原版 addFailureNumber） */
    private int failureNumber;
    /** 用户点了「停止」：对应原版 disposable.dispose() 之后线程被中断的那一路 */
    private volatile boolean stopped;
    /** 对应 h4/h#F(<key>, "3") 的重试次数 */
    protected int retryNumber = 3;
    /** 对应 h4/h#F(<key>, "close") */
    protected String runLog = "close";

    public TaskExecutorBase(TaskItem task, Listener listener) {
        this.task = task;
        this.config = task == null ? new TaskConfigData() : task.config;
        this.listener = listener;
        TaskSetWhere where = TaskSetWhere.forTitle(task == null ? "" : task.title);
        this.runLog = where.runLog;
        this.http = new TaskHttpClient(null, tagOf(task), firstHost());
    }

    /** 日志前缀，多任务同时跑时能区分 */
    private static String tagOf(TaskItem task) {
        if (task == null) {
            return "";
        }
        return "[" + task.title + "/" + task.account + "] ";
    }

    // ------------------------------------------------------------------
    // 模板方法
    // ------------------------------------------------------------------

    /** 子类实现：一次完整的执行流程（登录 → 拉买号 → 申请接单） */
    public abstract void execute() throws ExecError, ExecSuccess, InterruptedException;

    // ------------------------------------------------------------------
    // 任务 / 配置
    // ------------------------------------------------------------------

    protected TaskItem task() {
        return task;
    }

    /** 对应 h4/h#F(String, String)：先查 platformsetwhere 的 dataconfig，没有就回退 def */
    protected String where(String key, String def) {
        if (task == null) {
            return def;
        }
        TaskSetWhere w = TaskSetWhere.forTitle(task.title);
        if ("runlog".equals(key)) {
            return w.runLog;
        }
        return w.getData(key, def);
    }

    // ------------------------------------------------------------------
    // host 轮换
    // ------------------------------------------------------------------

    /** 子类给出 host 池（欢乐豆是 platformsetwhere.platformhosts 的 4 个地址） */
    protected abstract List<String> hostPool();

    private String firstHost() {
        List<String> pool = hostPool();
        if (pool == null || pool.isEmpty()) {
            return "";
        }
        hosts.clear();
        hosts.addAll(pool);
        return hosts.isEmpty() ? "" : hosts.getFirst();
    }

    /**
     * 对应 h4/h#X()：把 host 池全量塞回 LinkedList，取第一个、再 pop，
     * 赋给当前 host 并同步给 http client。
     */
    protected String rotateHost() {
        List<String> pool = hostPool();
        hosts.clear();
        if (pool != null) {
            hosts.addAll(pool);
        }
        if (hosts.isEmpty()) {
            currentHost = "";
        } else {
            currentHost = hosts.getFirst();
            hosts.pop();
        }
        http.setBaseHost(currentHost);
        Log.i(TAG, tagOf(task) + "host => " + currentHost);
        return currentHost;
    }

    protected String currentHost() {
        return currentHost == null ? "" : currentHost;
    }

    // ------------------------------------------------------------------
    // 请求 + 重试
    // ------------------------------------------------------------------

    /**
     * 对应 h4/h#s(Call)：判据有三层
     *   1. 线程是否被中断（对应 Thread.interrupted()）
     *   2. 任务状态是否还是 RUN
     *   3. 状态码分支：-1 / 502 / 503 / 504 / 404 → 记一次失败；其余 → 记一次成功
     */
    protected ExecResponse doRequest(String path, java.util.Map<String, String> query) {
        checkAlive();
        ExecResponse response = http.get(path, query);
        judge(response);
        return response;
    }

    protected ExecResponse doPost(String path, java.util.Map<String, String> fields) {
        checkAlive();
        ExecResponse response = http.postForm(path, fields);
        judge(response);
        return response;
    }

    private void judge(ExecResponse response) {
        int code = response == null ? -1 : response.code();
        boolean ok = code != -1 && code != 502 && code != 503 && code != 504 && code != 404;
        failureNumber = ok ? 0 : failureNumber + 1;
        if (!ok) {
            Log.w(TAG, tagOf(task) + "http " + code + " fail#" + failureNumber);
        }
    }

    /** 对应 h4/h#v(Call, int retry, int delay)：失败按次数重试，每次间隔 delay 毫秒 */
    protected ExecResponse retry(java.util.concurrent.Callable<ExecResponse> call, int times, long delayMs) {
        ExecResponse response = null;
        int count = 0;
        while (true) {
            count++;
            try {
                response = call.call();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            if (times > 0 && (response == null || response.code() < 1)) {
                sleep(delayMs);
            }
            if ((response != null && response.code() >= 1) || count > times) {
                return response;
            }
        }
    }

    // ------------------------------------------------------------------
    // 状态落点
    // ------------------------------------------------------------------

    /**
     * 对应 h4/h#t0(i4/h state, String msg, Object... args)：
     *   args 非空 → 先 replaceAll("%(?!s)", "") 再 String.format
     *   runlog == "open" 才写日志
     *   state == ERROR  → 抛 ExecError（原版 Lj4/a）
     *   state == SUCCESS→ 什么都不做（本次实现里改抛 ExecSuccess，见下）
     *   其它            → setMessage(msg)
     */
    protected void t0(int state, String msg, Object... args) throws ExecError, ExecSuccess {
        String text = msg;
        try {
            if (args != null && args.length > 0) {
                text = msg.replaceAll("%(?!s)", "");
                text = String.format(Locale.CHINA, text, args);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        if ("open".equalsIgnoreCase(runLog)) {
            listener.onLog(text);
        }
        if (state == STATE_ERROR) {
            throw new ExecError(text);
        }
        if (state == STATE_SUCCESS) {
            throw new ExecSuccess(text);
        }
        listener.onMessage(text);
    }

    /** 对应 h4/h#u0(String, Object...)：等价 t0(RUN, msg, args) */
    protected void message(String msg, Object... args) throws ExecError, ExecSuccess {
        t0(STATE_RUN, msg, args);
    }

    /** 对应 h4/h#V0(String)：等价 t0(SUCCESS, msg, args) */
    protected void successMsg(String msg, Object... args) throws ExecError, ExecSuccess {
        t0(STATE_SUCCESS, msg, args);
    }

    /**
     * 对应 h4/h#W0(String, Object...)：Y0(true, ...) 的别名。
     * 原版写着「绿字」，但 Y0 最终一定 throw Lj4/b（见 h4h.smali 4144~4148），
     * 所以这里必须抛 ExecSuccess，不能只刷 message —— 否则主循环会继续跑，
     * 与原版「接到单就结束本轮任务」的行为不一致。
     */
    protected void warnMsg(String msg, Object... args) throws ExecError, ExecSuccess {
        successMsg(msg, args);
    }

    /**
     * 对应 h4/h#Q0(long n, String msg)：
     *   n > 0 时循环：判存活 → 刷 message（带剩余秒数）→ sleep(1000) → n--
     * 原版在 o == 3 时还会调 R0()（空实现），本项目没有这一步。
     */
    protected void countdown(long seconds, String msg) throws InterruptedException {
        long n = seconds;
        while (n > 0) {
            checkAliveInterrupt();
            listener.onMessage(String.format(Locale.CHINA, msg, n));
            Thread.sleep(1000);
            n--;
        }
    }

    /**
     * 对应 h4/h#P0(int min, int max, String msg)：在区间内取随机秒数再倒计时。
     * 原版用 bi/n0(min,max) 这个随机数工具。
     */
    protected void countdownRandom(int min, int max, String msg) throws InterruptedException {
        if (max <= min) {
            countdown(min, msg);
            return;
        }
        int seconds = min + (int) (Math.random() * (max - min + 1));
        countdown(seconds, msg);
    }

    /** 对应 h4/h#x0(boolean)：成功清零、失败加一 */
    protected void addFailureNumber(boolean success) {
        failureNumber = success ? 0 : failureNumber + 1;
    }

    protected int failureNumber() {
        return failureNumber;
    }

    // ------------------------------------------------------------------
    // 存活判定
    // ------------------------------------------------------------------

    /** 对应 h4/h 里处处可见的 `state != RUN || isInterrupted()` 判据 */
    protected void checkAlive() {
        if (task == null) {
            throw new IllegalStateException("task == null");
        }
        if (stopped || task.state != STATE_RUN) {
            throw new AbortException();
        }
        if (Thread.currentThread().isInterrupted()) {
            throw new AbortException();
        }
    }

    /** 原版主循环的 while 条件：state==RUN && !isInterrupted() */
    protected boolean isRunning() {
        return !stopped && task != null && task.state == STATE_RUN
                && !Thread.currentThread().isInterrupted();
    }

    /** 对应 bi/g#E(true)：当前毫秒 */
    protected long nowMillis() {
        return System.currentTimeMillis();
    }

    private void checkAliveInterrupt() throws InterruptedException {
        if (stopped || task == null || task.state != STATE_RUN
                || Thread.currentThread().isInterrupted()) {
            throw new InterruptedException();
        }
    }

    protected void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 对应原版 disposable.dispose()：标记停止并中断当前工作。
     * 执行器内部的 checkAlive() 会看到 stopped 抛 AbortException，
     * 卡在 sleep / 网络 IO 的会被 interrupt 唤醒。
     */
    public void stop() {
        stopped = true;
    }

    public boolean isStopped() {
        return stopped;
    }

    /** 内部用：任务已被用户停掉，直接退出执行线程，不落任何文案 */
    public static final class AbortException extends RuntimeException {
        AbortException() {
            super("aborted");
        }
    }
}
