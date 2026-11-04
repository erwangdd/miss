package com.dox.dxo;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

/**
 * 启动页（对应原版 com.xiao.jun.ui.splash.SplashActivity）。
 *
 * 原版 q0(Bundle) 做的事：
 *   1. setContentView(activity_splash) + 隐藏状态栏；
 *   2. 如果常驻服务已经在跑 → 直接进主界面并 finish；
 *      否则走 X0()（申请权限 → d1() → 拿到服务回调 B0() → c1()）；
 *   3. c1() 是 RxJava 链，按顺序走：
 *        a1  拉 update.json 比版本，有新版本就抛「发现新版本更新」
 *        Z0  写一个 native 标记（本项目没有对应实现，略过）
 *        Y0  ForegroundService#t()（同上，略过）
 *        然后 SystemClock.sleep(1000) 保证启动图至少显示 1 秒
 *      整条链跑在 io 线程，结果回到主线程：
 *        onComplete  → 进登录页（服务在跑就进主界面）
 *        onError     → 新版本异常则弹更新框，其它异常弹提示
 *
 * 本项目不搬权限申请和「使用须知」那一套，只保留「检测版本 → 进登录页」这个主流程。
 */
public class SplashActivity extends AppCompatActivity {

    private static final String TAG = "Splash";

    /** 原版 SplashActivity$a#a 里的固定延时：SystemClock.sleep(1000)。 */
    private static final long SPLASH_DELAY = 1000L;

    private final Handler handler = new Handler(Looper.getMainLooper());

    /** 检测失败/无新版本时用来往主线程发结果。 */
    private UpdateVersionBean newVersion;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // 原版 q0 里第一件事：服务已经在跑就直接进主界面，不再走检测。
        if (ForegroundService.isRunning()) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        // 原版 c1()：整条链在 io 线程，最后回到主线程。
        new Thread(this::checkVersionOnIo).start();
    }

    /**
     * 等价于原版 c1() 里的 just → map(a1) → map(Z0) → map(Y0) → map(sleep) 这一段，
     * 全部在子线程跑；结果用 handler 回主线程。
     */
    private void checkVersionOnIo() {
        try {
            // a1：拉更新信息并比较版本号
            UpdateVersionBean bean = UpdateChecker.fetch();
            if (UpdateChecker.hasNewVersion(this, bean)) {
                // 原版在这里 throw new k4/c("发现新版本更新", bean)，
                // 一抛出去后面的 sleep 就不会执行了，弹窗立刻出现。
                newVersion = bean;
                handler.post(this::onNewVersionFound);
                return;
            }

            // 原版这里有 Z0（写 native 标记）和 Y0（ForegroundService#t()）两步，
            // 都是 native 实现、对界面没有可见影响，本项目直接略过。

            // 原版最后的 map(SystemClock.sleep(1000))：保证启动图不会被一闪而过
            SystemClock.sleep(SPLASH_DELAY);
            handler.post(this::onCheckComplete);
        } catch (Exception e) {
            e.printStackTrace();
            final String msg = e.getMessage();
            handler.post(() -> onCheckError(msg, e));
        }
    }

    /**
     * 原版 SplashActivity$a#onError 里的 k4/c 分支：
     * Toast「发现新版本，开始更新」+ 弹更新框（弹窗自己处理「忽略」和「立即更新」）。
     */
    private void onNewVersionFound() {
        Toast.makeText(this, "发现新版本，开始更新", Toast.LENGTH_SHORT).show();
        UpdateDialogHelper.show(this, newVersion);
    }

    /**
     * 原版 SplashActivity$a#onComplete：
     * 服务里已经登录过就直接进主界面，否则提示后进登录页（e1()）。
     */
    private void onCheckComplete() {
        // 原版判断的是 ForegroundService#y()（服务内部是否已登录）。
        // 本项目启动阶段服务一定没在跑，永远走下面的登录页分支，
        // 这里保留同样的两句提示，行为和原版一致。
        Toast.makeText(this, "移到前台---->", Toast.LENGTH_SHORT).show();
        Toast.makeText(this, "未找到后台运行，启动登录页---->", Toast.LENGTH_SHORT).show();
        gotoNext();
    }

    /**
     * 原版 SplashActivity$a#onError 的 else 分支：
     * Toast 里是 String.format("出现错误了，不继续执行了！是否需要一个提示？(%s)", e.getMessage())，
     * 同时打两条日志。
     */
    private void onCheckError(String msg, Exception e) {
        Toast.makeText(this,
                String.format("出现错误了，不继续执行了！是否需要一个提示？(%s)", msg),
                Toast.LENGTH_SHORT).show();
        Log.e(TAG, String.format("异常错误：%s", msg), e);
        Log.e(TAG, "启动页流程异常", e);
    }

    /** 原版 e1()：服务在跑进主界面，否则进登录页，两者都 finish 掉启动页。 */
    private void gotoNext() {
        if (ForegroundService.isRunning()) {
            startActivity(new Intent(this, MainActivity.class));
        } else {
            startActivity(new Intent(this, LoginActivity.class));
        }
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
