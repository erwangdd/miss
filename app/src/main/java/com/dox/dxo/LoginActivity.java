package com.dox.dxo;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

/**
 * 登录页，对应原版 LodinActivity（r/z/aa.xml 里的 LoginFragment + ViewModel a）。
 *
 * 原版的完整流程（逐行读过字节码）：
 *
 *   1. 点「登陆」→ a#E(View)
 *        m("正在登陆...")             ← 弹不可取消的加载框
 *        n4.h1#U1(userName, passWord, callback)
 *      U1 是 native，内部就是「POST /api/user/loginUser」+ 加解密 + sign。
 *
 *   2. 回调 a#B(HttpDataResult)
 *        成功 → 把 data（bean k）交给 ForegroundService#W
 *             → I()
 *        失败 → p(result.getMessage())  Toast 原文
 *             → g()                  ← 收起加载框（不跳转、不保存）
 *
 *   3. I()
 *        SysConfig#updateValues(userId, token)
 *        → C()                        （这一步包在 try/catch 里，异常也照样走 C）
 *
 *   4. C()  平台初始化
 *        onSubscribe → m("正在初始化数据...")
 *        y() 平台列表初始化（bi.v）
 *        onNext      → g()            收起「初始化」框
 *        onComplete  → 写 username / password
 *                    → g()
 *                    → o(MainActivity.class, true)
 *        onError     → g() → Toast「初始化数据时出现异常%s」
 *
 * 本项目把 RxJava 那段换成了普通线程 + Handler，步骤和顺序完全一样。
 */
public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "Login";

    /** 原版 a#E 里的加载文案（解密得到的明文）。 */
    private static final String TIP_LOGIN = "正在登陆...";
    /** 原版 a$a#onSubscribe 里的加载文案。 */
    private static final String TIP_INIT = "正在初始化数据...";

    /** 服务器/网络失败时原版的文案（本项目没有本地兜底，失败就按原版提示）。 */
    private static final String NET_ERROR = "服务器连接失败";
    private static final String EXCEPTION_ERROR = "出现异常错误，请检查网络是否通畅";

    private TextInputEditText userInput;
    private TextInputEditText pwdInput;

    /** 对应原版 h4/j#d：一个复用的、不可取消的 ProgressDialog。 */
    private ProgressDialog progressDialog;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        userInput = findViewById(R.id.login_user);
        pwdInput = findViewById(R.id.login_pwd);

        // 原版启动后账号密码已经自动填好（存在 com.xiao.jun_private 里）
        LoginStore.fillAccount(this, userInput, pwdInput);

        findViewById(R.id.btn_login).setOnClickListener(v -> login());
        // 原版「快速注册」→ 打开 RegisterActivity
        findViewById(R.id.txt_register).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void login() {
        String user = userInput.getText() == null ? "" : userInput.getText().toString().trim();
        String pwd = pwdInput.getText() == null ? "" : pwdInput.getText().toString().trim();

        // 原版 LoginFragment 的 native 校验：空了直接提示，不发请求
        if (TextUtils.isEmpty(user)) {
            userInput.requestFocus();
            Toast.makeText(this, "请输入账号", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(pwd)) {
            pwdInput.requestFocus();
            Toast.makeText(this, "请输入密码", Toast.LENGTH_SHORT).show();
            return;
        }

        showProgress(TIP_LOGIN);
        new Thread(() -> requestLogin(user, pwd)).start();
    }

    /** 对应原版 Ln4/h1#U1：在子线程跑，结果回主线程交给 onLoginResult。 */
    private void requestLogin(String user, String pwd) {
        LoginApi.LoginResult result;
        try {
            result = LoginApi.login(user, pwd);
        } catch (Throwable t) {
            Log.e(TAG, "login crashed", t);
            result = new LoginApi.LoginResult();
            result.message = EXCEPTION_ERROR;
        }
        final LoginApi.LoginResult finalResult = result;
        handler.post(() -> onLoginResult(user, pwd, finalResult));
    }

    /** 对应原版 a#B(HttpDataResult)。 */
    private void onLoginResult(String user, String pwd, LoginApi.LoginResult result) {
        if (isFinishing()) {
            return;
        }
        if (!result.success) {
            String msg = TextUtils.isEmpty(result.message) ? NET_ERROR : result.message;
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            dismissProgress();
            return;
        }

        // 成功：先保存用户信息（等价 ForegroundService#W(bean) + I() 里的 userId/token）
        LoginStore.saveLogin(this, user, pwd, result);

        // 然后进入平台初始化阶段（原版 I() → C()）
        initDataAndEnter(user, pwd);
    }

    /**
     * 对应原版 a#C()：平台初始化。
     *
     * 原版这里调 ForegroundService#p() 去 GET /config/platforms.json，
     * 解密后写进 LitePal 的 platformconfig 表，首页再读表展示。
     * 本项目用 PlatformLoader 做同一件事（写内存表），拉取失败就保持内置表。
     */
    private void initDataAndEnter(String user, String pwd) {
        showProgress(TIP_INIT);
        final long startAt = System.currentTimeMillis();
        new Thread(() -> {
            final int count = PlatformLoader.load();
            handler.post(() -> {
                if (isFinishing()) {
                    return;
                }
                if (count <= 0) {
                    Log.w(TAG, "平台表拉取失败，使用内置表");
                }
                // onComplete：写 username / password（前面 saveLogin 已写）+ 收起加载框 + 进主界面
                // 原版 onComplete 后还会停一小会儿加载框，这里保证至少显示 300ms，避免一闪而过
                long wait = 300L - (System.currentTimeMillis() - startAt);
                handler.postDelayed(() -> {
                    if (isFinishing()) {
                        return;
                    }
                    dismissProgress();
                    startActivity(new Intent(this, MainActivity.class));
                    finish();
                }, Math.max(0L, wait));
            });
        }).start();
    }

    /** 对应原版 h4/j#m(String)：首次创建 ProgressDialog，之后只弹不重建。 */
    private void showProgress(String message) {
        if (progressDialog == null) {
            progressDialog = new ProgressDialog(this);
            progressDialog.setCancelable(false);
        }
        progressDialog.setMessage(message);
        if (!progressDialog.isShowing() && !isFinishing()) {
            progressDialog.show();
        }
    }

    /** 对应原版 h4/j#g()：收起加载框。 */
    private void dismissProgress() {
        if (progressDialog != null && progressDialog.isShowing()) {
            progressDialog.dismiss();
        }
    }

    @Override
    protected void onDestroy() {
        dismissProgress();
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
