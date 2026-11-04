package com.dox.dxo;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

/**
 * 新增平台页：对应原版 com.xiao.jun.ui.main.home.platform.ActivityAddPlatform（布局 r/z/a2.xml）。
 * <p>
 * 原版流程（ActivityAddPlatform#K）：
 * 点击「提  交」→ 依次校验 bean 是否为空、名称、账号、密码、网址、下载地址，
 * 任一不通过就弹 Toast，不关闭页面；全部通过后提交到服务器，
 * 成功回调弹「添加成功，请耐心等待上架！」并 finish()。
 * <p>
 * 本项目没有服务器：校验链文案与顺序照抄原版，成功后就地把平台加进本机内存仓库，
 * 弹同样的成功文案再 finish()。
 */
public class AddPlatformActivity extends AppCompatActivity {

    private TextInputEditText etName;
    private TextInputEditText etAccount;
    private TextInputEditText etPwd;
    private TextInputEditText etUrl;
    private TextInputEditText etDownload;
    private TextInputEditText etContact;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_platform);

        // binding_1：Toolbar 左侧返回箭头 → 原版回调 ActivityAddPlatform#a() → finish()
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        etName = findViewById(R.id.et_platform_name);
        etAccount = findViewById(R.id.et_platform_account);
        etPwd = findViewById(R.id.et_platform_pwd);
        etUrl = findViewById(R.id.et_platform_url);
        etDownload = findViewById(R.id.et_app_download);
        etContact = findViewById(R.id.et_contact);

        MaterialButton submit = findViewById(R.id.btn_submit);
        submit.setOnClickListener(v -> submit(q()));
    }

    /**
     * 对应原版 ViewModel 的 a#q()：把 6 个输入框读成提交实体
     */
    private SubmitPlatformBean q() {
        SubmitPlatformBean bean = new SubmitPlatformBean();
        bean.setTitle(text(etName));
        bean.setUserName(text(etAccount));
        bean.setPassWord(text(etPwd));
        bean.setUrl(text(etUrl));
        bean.setDownload(text(etDownload));
        bean.setContact(text(etContact));
        return bean;
    }

    private static String text(TextInputEditText et) {
        return et.getText() == null ? null : et.getText().toString();
    }

    /**
     * 对应原版 ActivityAddPlatform#K：校验链顺序与文案逐字一致
     */
    private void submit(SubmitPlatformBean bean) {
        if (bean == null) {
            toast("数据错误，请检查输入的内容！");
            return;
        }
        if (TextUtils.isEmpty(bean.getTitle())) {
            toast("平台名称不能为空");
            return;
        }
        if (TextUtils.isEmpty(bean.getUserName())) {
            toast("平台账号不能为空");
            return;
        }
        if (TextUtils.isEmpty(bean.getPassWord())) {
            toast("平台密码不能为空");
            return;
        }
        if (TextUtils.isEmpty(bean.getUrl())) {
            toast("平台网址不能为空(如果只有APP下载地址，请在这里输入App下载地址)");
            return;
        }
        if (TextUtils.isEmpty(bean.getDownload())) {
            toast("APP下载地址不能为空(如果只有网址，请在这里输入网址)");
            return;
        }

        // 原版此处调用 Ln4/h1;->i0(bean, callback) 提交服务器，成功后弹下面这句再 finish()。
        // 本项目无服务器：先落地到内存仓库，再走同样的成功流程。
        PlatformData.addCustom(new PlatformData(bean.getTitle(), ""));
        toast("添加成功，请耐心等待上架！");
        finish();
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
