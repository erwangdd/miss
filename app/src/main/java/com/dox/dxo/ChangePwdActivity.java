package com.dox.dxo;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

/**
 * 修改密码页，对应原版
 * com.xiao.jun.ui.main.my.systemsettings.ChangePwdActivity（布局 r/z/a7.xml）。
 *
 * 原版结构与本项目等价物：
 *   ChangePwdActivity（Activity）  → 本类
 *   Lhh/a（ViewModel，字段 h=新密码、i=确认密码、g=回调）
 *                                  → 本类的 newPwd / confirmPwd 两个字段
 *   ActivityChangePwdBindingImpl   → setContentView + findViewById + 两个 TextWatcher
 *     · binding_2（第一个框）双向绑 h：输入 → v(String) → h；h 变 → 写回框
 *     · binding_3（第二个框）单向绑 i：输入 → u(String) → i
 *     · batchRun 点击 → Lhh/a#t(View) → 回调 s(h, i)
 *     · binding_1（返回图标）点击 → Lhh/a#s(View) → 回调 d() → finish()
 *
 * 原版校验顺序（ChangePwdActivity#s(String 新密码, String 确认密码)）：
 *   1. 两次输入不一样 → Toast「两次输入密码不一致！」
 *   2. 为空 或 长度 < 6  → Toast「密码不能为空且不能小于6位数！」
 *   3. 通过 → 加载框「正在加载，请稍后...」→ 请求服务器
 *        成功 → Toast「修改成功!」→ ForegroundService#M() → finish()
 *        失败 → Toast 服务器返回的 message
 *        无论成败 finally 都关加载框
 *   整个过程包在 try/catch(Exception) 里，异常 → printStackTrace + Toast
 *        「修改失败，请退出软件重新进入修改！」
 *
 * 本项目没有服务器：第 3 步用一次延时回调模拟「请求 → 成功」，
 * 回调结构与原版 Lgh/a → M0 → R0（isSuccess 分支 + finally 关框）一致。
 */
public class ChangePwdActivity extends AppCompatActivity {

    /** 对应原版 Lhh/a#h：新密码（第一个框，双向绑定）。 */
    private String newPwd = "";
    /** 对应原版 Lhh/a#i：确认密码（第二个框）。 */
    private String confirmPwd = "";

    private EditText etNewPwd;
    private EditText etNewPwd2;

    /** 对应原版 Lh4/a#s：加载框。 */
    private ProgressDialog progress;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 对应原版 q0()：inflate → setContentView → new Lhh/a(application, this) → setViewModel → r0()
        setContentView(R.layout.activity_change_pwd);

        // 对应 binding_1 点击 → Lhh/a#s(View) → 回调 d()
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        etNewPwd = findViewById(R.id.et_new_pwd);
        etNewPwd2 = findViewById(R.id.et_new_pwd2);

        // 对应 ActivityChangePwdBindingImpl$1#onChange → Lhh/a#v(String)：写 h
        etNewPwd.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                newPwd = s == null ? "" : s.toString();
            }
        });

        // 对应 ActivityChangePwdBindingImpl$2#onChange → Lhh/a#u(String)：写 i
        etNewPwd2.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                confirmPwd = s == null ? "" : s.toString();
            }
        });

        // 对应 batchRun 点击 → Lhh/a#t(View) → 回调 s(h, i)
        findViewById(R.id.btn_submit).setOnClickListener(v -> submit(newPwd, confirmPwd));
    }

    /**
     * 对应原版 ChangePwdActivity#s(String p1, String p2)。
     * 注意原版把**第二个参数**（确认密码）发给服务器，这里照抄。
     */
    private void submit(String pwd, String pwd2) {
        try {
            if (!pwd.equals(pwd2)) {
                toast("两次输入密码不一致！");
                return;
            }
            if (TextUtils.isEmpty(pwd) || pwd.length() < 6) {
                toast("密码不能为空且不能小于6位数！");
                return;
            }

            // 对应 Lh4/a#C0("正在加载，请稍后...")：setCancelable(false) 的 ProgressDialog
            showProgress("正在加载，请稍后...");

            // 对应 Ln4/h1#c2(p2, new Lgh/a(this))：把确认密码发给服务器，
            // 回调 Lgh/a#a → M0 → R0（isSuccess 分支 + finally 关加载框）。
            requestChangePwd(pwd2);
        } catch (Exception e) {
            // 原版 catch 分支：printStackTrace + I0("修改失败，请退出软件重新进入修改！")
            e.printStackTrace();
            toast("修改失败，请退出软件重新进入修改！");
        }
    }

    /**
     * 模拟原版那次网络请求：异步回主线程，再走 R0 的分支结构。
     * 本项目没有服务器，恒为成功。
     */
    private void requestChangePwd(final String pwd) {
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            try {
                // R0：isSuccess() 为真 → runOnUiThread(Lgh/b → L0 → O0())
                onRequestSuccess();
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                // R0 的 finally：runOnUiThread(Lgh/d → N0 → Q0 → s0())
                dismissProgress();
            }
        }, 800);
    }

    /** 对应 Lgh/b → L0 → ChangePwdActivity#O0()。 */
    private void onRequestSuccess() {
        toast("修改成功!");

        // 对应 ForegroundService#M()：原版是 native，语义为「使当前登录失效 / 停掉常驻服务」。
        // 本项目没有登录态，只做等价的「停掉常驻通知」。
        stopService(new Intent(this, ForegroundService.class));

        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 对应原版 onDestroy 里的 Lh4/a#J0()
        dismissProgress();
    }

    /** 对应 Lh4/a#C0(String)。 */
    private void showProgress(String message) {
        dismissProgress();
        ProgressDialog dialog = new ProgressDialog(this);
        dialog.setCancelable(false);
        dialog.setMessage(message);
        try {
            dialog.show();
        } catch (Exception ignored) {
        }
        progress = dialog;
    }

    /** 对应 Lh4/a#s0()。 */
    private void dismissProgress() {
        try {
            if (progress != null && progress.isShowing()) {
                progress.dismiss();
            }
        } catch (Exception ignored) {
        }
        progress = null;
    }

    /** 对应 Lh4/a#I0(String, Object...)：原版就是 Toast。 */
    private void toast(String msg) {
        Toast.makeText(getApplicationContext(), msg, Toast.LENGTH_SHORT).show();
    }
}
