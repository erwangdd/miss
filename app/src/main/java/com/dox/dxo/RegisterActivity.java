package com.dox.dxo;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

/**
 * 注册页：对应原版 com.xiao.jun.ui.register.RegisterActivity（布局 r/z/ae.xml）。
 *
 * 原版是 DataBinding + ViewModel（Lcom/xiao/jun/ui/register/a），点击链路是：
 *   返回     → a#t(View) → a$a#a()        → RegisterActivity#a() = finish()
 *   获取验证码 → a#v(View) → a$a#M(a,bean) → RegisterActivity#M(...)
 *   确认注册  → a#u(View)（本地校验）→ a$a#e(bean) → RegisterActivity#e(bean)
 *
 * 原版 ViewModel 的字段对应关系（本项目直接用成员变量替代）：
 *   h = RegisterUserBean（用户名/验证码/密码/邀请码，输入框 onChange 回写）
 *   k = 确认密码（只来自确认密码输入框，不回写 bean）
 *   i = 「获取验证码」按钮是否已置灰
 *   j = 发送验证码成功后的提示文案
 *
 * 本项目没有服务器，也没有 VAPTCHA 与短信通道：
 *   1. 「获取验证码」保留全部前置校验（WIFI 弹窗 → 手机号 11 位校验 → 加载验证组件），
 *      最后一步「加载验证组件失败！」就是原版 token 为空时的真实文案；
 *   2. 「确认注册」保留原版三级校验链，校验通过后按原版「发送成功 → 注册成功」两步走完，
 *      因为原版注册回调成功时的动作只有 Toast「注册成功」+ finish()。
 */
public class RegisterActivity extends AppCompatActivity {

    /** 手机号 */
    private EditText etPhone;
    /** 短信验证码 */
    private EditText etCode;
    /** 密码 */
    private EditText etPwd;
    /** 确认密码：原版只单向显示 viewModel.k，不回写 bean */
    private EditText etPwd2;
    /** 邀请码 */
    private EditText etInvite;
    /** 「获取验证码」，原版 setEnabled(!viewModel.s()) */
    private Button btnSmsCode;
    /** 确认密码的独立副本，对应 viewModel.k */
    private String confirmPwd = "";
    /** 对应 viewModel.i：验证码是否已发送（发送后按钮置灰） */
    private boolean smsSent;
    /** 对应 viewModel.j：发送成功后的提示文案 */
    private String smsTip = "";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etPhone = findViewById(R.id.et_phone);
        etCode = findViewById(R.id.et_code);
        etPwd = findViewById(R.id.et_pwd);
        etPwd2 = findViewById(R.id.et_pwd2);
        etInvite = findViewById(R.id.et_invite);
        btnSmsCode = findViewById(R.id.btn_sms_code);

        // 原版 Toolbar 只有居中标题，不要系统自动加的页面名
        androidx.appcompat.widget.Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        // 返回：原版 ImageView → a#t(View) → a$a#a() → finish()
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        // 获取验证码：原版 → a#v(View) → M(a, bean)
        btnSmsCode.setOnClickListener(v -> sendSmsCode());

        // 确认注册：原版 → a#u(View)，先本地校验再交回 Activity
        findViewById(R.id.btn_register).setOnClickListener(v -> register());

        // 确认密码输入框：原版 onChange → viewModel#w(String) 只写 k，不 notify
        etPwd2.addTextChangedListener(new SimpleWatcher(s -> confirmPwd = s));

        // 原版进入注册页会调 Lbi/d#e()，那是 native 的「记录一次进入」埋点，
        // 没有可见行为，这里不复刻。
    }

    // ==================== 获取验证码（RegisterActivity#M） ====================

    /**
     * 原版 RegisterActivity#M(a, bean) 顺序：
     *   1. Lbi/d#v(context) 为 false（非 WIFI）→ 弹「温馨提示」并要求用流量注册，return
     *   2. 取 deviceId（native，本项目无对应值）
     *   3. 用户名为空 或 长度 != 11 → Toast「手机号码错误，请重新输入！」
     *   4. 否则 Y0(li/c) → Lli/c#a("https://0.vaptcha.com", "test") 拉起 VAPTCHA
     *      → 回调 W0(token, ...)：token 为空 → Toast「加载验证组件失败！」
     *                             否则 C0("正在发送短信...") + 请求服务器
     */
    private void sendSmsCode() {
        // 1. 非 WIFI 才允许继续。本项目无法查询网络类型，按原版「非 WIFI」分支走，
        //    因为原版这个弹窗是注册页最显眼的一步，且不影响后面的校验链。
        if (!isWifiConnected()) {
            new AlertDialog.Builder(this)
                    .setIcon(R.drawable.register_app_icon)
                    .setTitle("温馨提示")
                    .setMessage("请关闭WIFI使用流量进行注册\n当前设备只能注册一次请妥善保管账号！")
                    .setNegativeButton("已阅", (dialog, which) -> {
                    })
                    .show();
            return;
        }

        // 3. 手机号校验
        String userName = text(etPhone);
        if (TextUtils.isEmpty(userName) || userName.length() != 11) {
            Toast.makeText(this, "手机号码错误，请重新输入！", Toast.LENGTH_SHORT).show();
            return;
        }

        // 4. VAPTCHA → 本项目没有验证码服务，走原版 token 为空的分支
        Toast.makeText(this, "加载验证组件失败！", Toast.LENGTH_SHORT).show();
    }

    /** 原版 Lbi/d#v(Context) 是 native，语义是「当前是否 WIFI」。 */
    private boolean isWifiConnected() {
        try {
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager)
                    getSystemService(CONNECTIVITY_SERVICE);
            if (cm == null) {
                return false;
            }
            android.net.NetworkInfo info = cm.getActiveNetworkInfo();
            return info != null && info.isConnected()
                    && info.getType() == android.net.ConnectivityManager.TYPE_WIFI;
        } catch (Exception e) {
            return false;
        }
    }

    // ==================== 确认注册（a#u + RegisterActivity#e） ====================

    /**
     * 原版 a#u(View) 的本地校验链，顺序不能变：
     *   1. bean == null                        → 「注册信息丢失」
     *   2. 密码为空 或 确认密码为空            → 「密码不能为空」
     *   3. 密码 != 确认密码（equalsIgnoreCase）→ 「两次输入的密码不一致，请重新输入」
     *   4. 通过 → a$a#e(bean) → RegisterActivity#e(bean)
     * 整个方法包在 try/catch(Exception) 里，异常只 printStackTrace。
     */
    private void register() {
        try {
            String pwd = text(etPwd);
            if (TextUtils.isEmpty(pwd) || TextUtils.isEmpty(confirmPwd)) {
                Toast.makeText(this, "密码不能为空", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!pwd.equalsIgnoreCase(confirmPwd)) {
                Toast.makeText(this, "两次输入的密码不一致，请重新输入", Toast.LENGTH_SHORT).show();
                return;
            }
            doRegister();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 原版 RegisterActivity#e(RegisterUserBean)：
     *   1. C0("正在注册，请稍后...")  ← 加载框
     *   2. bean.setDeviceId(Lbi/d#h())  ← native，无可见行为
     *   3. 用户名空 或 长度 != 11 → Toast「手机号码不正确」，结束
     *   4. 否则 Ln4/h1#X1(bean, cb) 请求服务器 → U0 回调
     *
     * 原版 U0 成功分支：bean.setGuid(data) + a#x(true)（按钮置灰） + a#y("发送成功")
     * 本项目没有服务器：校验通过就把「发送成功」和后续「注册成功」两步都走完。
     * 注册成功回调 R0 的动作只有 Toast「注册成功」+ finish()，两种情况行为一致。
     */
    private void doRegister() {
        ProgressDialog dialog = showProgress("正在注册，请稍后...");
        try {
            String userName = text(etPhone);
            if (TextUtils.isEmpty(userName) || userName.length() != 11) {
                Toast.makeText(this, "手机号码不正确", Toast.LENGTH_SHORT).show();
                return;
            }

            // 原版 U0 成功：x(true) 置灰按钮 + y("发送成功")
            smsSent = true;
            btnSmsCode.setEnabled(false);
            smsTip = "发送成功";

            // 原版 R0 成功：Toast「注册成功」+ finish()
            Toast.makeText(this, "注册成功", Toast.LENGTH_SHORT).show();
            finish();
        } finally {
            dismissProgress(dialog);
        }
    }

    // ==================== 工具 ====================

    private static String text(EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString();
    }

    /** 对应原版 Lh4/a#C0(String)：setCancelable(false) 的加载框 */
    private ProgressDialog showProgress(String message) {
        ProgressDialog dialog = new ProgressDialog(this);
        dialog.setCancelable(false);
        dialog.setMessage(message);
        try {
            dialog.show();
        } catch (Exception ignored) {
        }
        return dialog;
    }

    /** 对应原版 Lh4/a#s0()：关闭加载框 */
    private void dismissProgress(ProgressDialog dialog) {
        try {
            if (dialog != null && dialog.isShowing()) {
                dialog.dismiss();
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * 原版 DataBinding 的数值变化回调（androidx.databinding.h#onChange）。
     * 这里只需要一个回调接口，避免为 5 个输入框各写一个 TextWatcher 内部类。
     */
    private interface OnText {
        void onText(String text);
    }

    private static class SimpleWatcher implements android.text.TextWatcher {
        private final OnText callback;

        SimpleWatcher(OnText callback) {
            this.callback = callback;
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }

        @Override
        public void afterTextChanged(android.text.Editable s) {
            callback.onText(s == null ? "" : s.toString());
        }
    }
}
