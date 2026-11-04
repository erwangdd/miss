package com.dox.dxo;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

/**
 * 问题反馈页：对应原版
 * com.xiao.jun.ui.main.tasks.feedback.FeedbackActivity + r/z/a8.xml。
 *
 * 原版提交时会带三个参数（TreeMap）请求服务器：
 *   contact      联系方式
 *   content      反馈内容
 *   actionType   反馈描述
 * 本复刻项目没有服务器，所以校验通过后直接提示成功并关闭页面。
 */
public class FeedbackActivity extends AppCompatActivity {

    private EditText etDesc;
    private EditText etContact;
    private EditText etContent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_feedback);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        // 原版 Toolbar 只有居中标题，不要系统自动加的页面名
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        ImageView back = findViewById(R.id.btn_back);
        back.setOnClickListener(v -> finish());

        etDesc = findViewById(R.id.et_desc);
        etContact = findViewById(R.id.et_contact);
        etContent = findViewById(R.id.et_content);

        findViewById(R.id.btn_submit).setOnClickListener(v -> submit());
    }

    /**
     * 对应原版 FeedbackActivity#C(描述, 联系方式, 内容)。
     *
     * 注意：原版第 3 个判断里仍然判断的是「联系方式」这个变量（反编译代码如此），
     * 所以「反馈内容不能为空！」实际不会出现，反馈内容为空也能提交。
     * 这里保持与原版一致。
     */
    private void submit() {
        String desc = text(etDesc);
        String contact = text(etContact);
        String content = text(etContent);

        // 1. 反馈描述
        if (TextUtils.isEmpty(desc)) {
            toast("反馈描述不能为空！");
            return;
        }
        // 2. 联系方式
        if (TextUtils.isEmpty(contact)) {
            toast("联系人信息不能为空！");
            return;
        }
        // 3. 原版这里重复判断了联系方式（代码 bug），保持一致
        if (TextUtils.isEmpty(contact)) {
            toast("反馈内容不能为空！");
            return;
        }

        // 原版：组装参数请求服务器，成功后提示并关闭
        toast("反馈成功，请等待处理！");
        finish();
    }

    private String text(EditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    private void toast(String msg) {
        Toast.makeText(getApplicationContext(), msg, Toast.LENGTH_SHORT).show();
    }
}
