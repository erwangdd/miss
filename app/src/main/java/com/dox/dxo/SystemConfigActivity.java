package com.dox.dxo;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;

/**
 * 系统设置页：对应原版 SystemConfigActivity（布局 r/z/ah.xml）。
 *
 * 原版逻辑（Lhh/b 这个 ViewModel 里的方法）：
 *   A(Z)  批量极速启动  → 往 SysConfig 写键 fastBatchStartup，值为 "open" / ""
 *   B(Z)  左右滑动切换  → 只在「还没被强制关掉」时才允许改（见下面 forceDisableSwipe 注释）
 *   C(Z)  左右滑动切换  → 写键 userInputEnabled
 *   z(Z)  任务状态排序  → 写键 autoSortStateEnabled
 *   p()   修改密码      → 打开 ChangePwdActivity
 *   x()   清理缓存      → 弹「温馨提示」浮窗，确定后清库并退出 App
 *   a()/y() 退出登陆    → 直接 finish 当前页
 *
 * 原版 B(Z) 的细节：进入页面时若会员已过期（ForegroundService 里取到的到期时间 < 0），
 * 会把「左右滑动切换页面」强制置为关，并且之后这个开关就再也点不动
 * （因为 B(Z) 只有在 forceDisableSwipe == false 时才写值）。
 * 本项目没有会员体系，正常情况不会触发，保留字段方便以后接。
 */
public class SystemConfigActivity extends AppCompatActivity {

    private SwitchCompat switchSwipe;
    private SwitchCompat switchAutoSort;
    private SwitchCompat switchFastStart;

    /** 对应原版 Lhh/b#i：被强制关掉后不再允许修改「左右滑动切换」。 */
    private boolean forceDisableSwipe;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_system_config);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        // 原版 Toolbar 只有居中标题，不要系统自动加的页面名
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        ImageView back = findViewById(R.id.btn_back);
        back.setOnClickListener(v -> finish());

        switchSwipe = findViewById(R.id.switch_swipe);
        switchAutoSort = findViewById(R.id.switch_auto_sort);
        switchFastStart = findViewById(R.id.switch_fast_start);

        bindSwitchValues();

        findViewById(R.id.row_change_pwd).setOnClickListener(v -> openChangePwd());
        findViewById(R.id.row_clear_cache).setOnClickListener(v -> showClearCacheDialog());
        findViewById(R.id.row_logout).setOnClickListener(v -> closePage());

        // 整行都能点，点一下等于切换开关
        findViewById(R.id.row_swipe).setOnClickListener(v -> switchSwipe.toggle());
        findViewById(R.id.row_auto_sort).setOnClickListener(v -> switchAutoSort.toggle());
        findViewById(R.id.row_fast_start).setOnClickListener(v -> switchFastStart.toggle());
    }

    /**
     * 对应原版 ActivitySystemConfigBindingImpl 里 executeBindings() 的那三个
     * mboundView6 / 7 / 8 → setChecked：先把数据库里的值读出来填到开关上。
     */
    private void bindSwitchValues() {
        switchSwipe.setChecked(SysConfigStore.isUserInputEnabled(this));
        switchAutoSort.setChecked(SysConfigStore.isAutoSortStateEnabled(this));
        switchFastStart.setChecked(SysConfigStore.isFastBatchStartup(this));

        // 对应原版 Lhh/b#B(Z)：进页面时代理检查到「已过期」就把开关强制关掉
        if (forceDisableSwipe) {
            switchSwipe.setChecked(false);
            switchSwipe.setEnabled(false);
        }

        // 对应原版 Lhh/b#C(Z)：写了 userInputEnabled 就刷新一次绑定
        switchSwipe.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (forceDisableSwipe) {
                return;
            }
            SysConfigStore.setUserInputEnabled(this, isChecked);
        });

        // 对应原版 Lhh/b#z(Z)：写 autoSortStateEnabled
        switchAutoSort.setOnCheckedChangeListener((buttonView, isChecked) ->
                SysConfigStore.setAutoSortStateEnabled(this, isChecked));

        // 对应原版 Lhh/b#A(Z)：写 fastBatchStartup（"open" / ""）
        switchFastStart.setOnCheckedChangeListener((buttonView, isChecked) ->
                SysConfigStore.setFastBatchStartup(this, isChecked));
    }

    /** 对应原版 Lhh/b#p() → Lh4/a#E0(ChangePwdActivity.class)。 */
    private void openChangePwd() {
        startActivity(new Intent(this, ChangePwdActivity.class));
    }

    /** 对应原版 Lhh/b#y() → SystemConfigActivity#c()：请求服务器退出登陆后回调 Lgh/e。 */
    private void closePage() {
        // 原版 c() 调 n4.h1#z0()（native 发退出请求），回调 O0(HttpDataResult)：
        //   isSuccess() → Toast「成功退出！」
        //   然后无论成功失败都是：ForegroundService#M() 停前台服务 → finish()
        // 本项目没有服务器，直接按「成功」那条走，另外把登录态清掉并回登录页。
        Toast.makeText(this, "成功退出！", Toast.LENGTH_SHORT).show();
        LoginStore.clearToken(this);
        stopService(new Intent(this, ForegroundService.class));
        startActivity(new Intent(this, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }

    /**
     * 对应原版 Lhh/b#x() → Lrh/a#c(activity, "是否确定要清理缓存，清理后会关闭APP", callback)。
     *
     * 原版点「确定」后：清 LitePal 里 6 张表 + 清 SharedPreferences 里的 username，
     * 停掉前台服务、关掉当前页、再 System.exit(0) 直接把进程杀掉。
     * 这里没有那些表，只把本地配置清掉然后退出 App。
     */
    private void showClearCacheDialog() {
        // 原版 Lrh/a#c(...)：PopupWindow(content, -2, -2) + setAnimationStyle + focusable
        // + outsideTouchable，再 showAtLocation(root, Gravity.CENTER, 0, 0)，
        // 同时把背景视图 dim 到 0.4f。这里逐条照做，宽高才能和原版对上。
        android.view.View root = findViewById(android.R.id.content);
        android.view.View content = android.view.LayoutInflater.from(this)
                .inflate(R.layout.dialog_confirm, null);

        final android.widget.PopupWindow popup = new android.widget.PopupWindow(
                content,
                // 原版实测：弹窗 x 133..946，共 814px（1080 屏）；正文 x 165..914（749px），
                // 左右各留 32px ≈ 10dp padding + 居中余量。宽度差几像素就会让正文提前换行，
                // 所以这里直接用原版比例 814/1080 = 0.7537。
                (int) (getResources().getDisplayMetrics().widthPixels * 0.7537f),
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        popup.setFocusable(true);
        popup.setOutsideTouchable(true);
        popup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(
                android.graphics.Color.TRANSPARENT));

        ((android.widget.TextView) content.findViewById(R.id.tv_message))
                .setText("是否确定要清理缓存，清理后会关闭APP");

        content.findViewById(R.id.btn_cancel).setOnClickListener(v -> popup.dismiss());
        content.findViewById(R.id.btn_confirm).setOnClickListener(v -> {
            popup.dismiss();
            clearCacheAndExit();
        });

        popup.showAtLocation(root, android.view.Gravity.CENTER, 0, 0);
        // 对应原版 Lrh/a#b(activity, 0.4f)：把背景压暗
        dimBehind(root, 0.4f);
        popup.setOnDismissListener(() -> dimBehind(root, 1f));
    }

    /** 对应原版 Lrh/a#b(Activity, float)：给 Activity 根布局下面那层盖个半透明黑。 */
    private void dimBehind(android.view.View root, float alpha) {
        if (!(root instanceof android.view.ViewGroup)) {
            return;
        }
        android.view.ViewGroup group = (android.view.ViewGroup) root;
        android.view.View dim = group.findViewWithTag("popup_dim");
        if (dim == null) {
            dim = new android.view.View(this);
            dim.setTag("popup_dim");
            dim.setBackgroundColor(android.graphics.Color.BLACK);
            group.addView(dim, new android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT));
        }
        dim.setAlpha(alpha);
        dim.setVisibility(alpha >= 1f ? android.view.View.GONE : android.view.View.VISIBLE);
    }

    /**
     * 对应原版 SystemConfigActivity#N0(PopupWindow) 里那段清理逻辑（smali 已逐条核对）：
     *   1. Toast「清理缓存！」
     *   2. LitePal 删 6 张表：TaskInfoManagerLog / UserAcceptTaskManagerLog /
     *      TaskConfig / TaskSettingBean / PlatformSetWhere / PlatformConfig
     *   3. 清 SharedPreferences 里的 username
     *   4. ForegroundService#M() 停前台服务 → J0() 关页 → 再 stopService
     *   5. System.exit(0) 直接杀进程（原版没有「成功退出」提示）
     * 本项目没有 LitePal 那 6 张表，对应清记账数据 + 本地设置。
     */
    private void clearCacheAndExit() {
        Toast.makeText(this, "清理缓存！", Toast.LENGTH_SHORT).show();

        // 2+3：清本地数据（记账记录、系统设置里的三个开关）
        BookStore.get().clearAll();
        getSharedPreferences("sys_config", MODE_PRIVATE).edit().clear().commit();

        // 4：关掉当前页（原版 J0()），并清空整个任务栈，避免系统又把 MainActivity 拉回来
        finishAffinity();
        // 5：原版 System.exit(0)，进程整个退出
        System.exit(0);
    }
}
