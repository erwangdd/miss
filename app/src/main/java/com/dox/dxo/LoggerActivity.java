package com.dox.dxo;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatEditText;

import java.util.ArrayList;
import java.util.List;

/**
 * 查看日志页，对应原版 Lcom/xiao/jun/ui/popup/activity/LoggerActivity。
 *
 * 原版 onActivityCreated（q0）做的事：
 *   1. setContentView(R.layout.activity_logger)
 *   2. 返回图标 Lg8 点击 → finish()
 *   3. intent.getStringExtra("title") → 标题 TextView
 *   4. intent.getCharSequenceArrayListExtra("list") 逐条 append + "\n"
 *      空字符串的行（TextUtils.isEmpty）跳过
 * 异常只打栈，页面照样显示。
 */
public class LoggerActivity extends AppCompatActivity {

    /** 对应原版字符串常量 "title" */
    private static final String EXTRA_TITLE = "title";
    /** 对应原版字符串常量 "list" */
    private static final String EXTRA_LIST = "list";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_logger);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        try {
            String title = getIntent().getStringExtra(EXTRA_TITLE);
            TextView titleView = findViewById(R.id.logger_title);
            titleView.setText(title);

            List<CharSequence> lines = getIntent().getCharSequenceArrayListExtra(EXTRA_LIST);
            if (lines != null) {
                AppCompatEditText content = findViewById(R.id.logger_content);
                for (CharSequence line : lines) {
                    if (TextUtils.isEmpty(line)) {
                        continue;
                    }
                    content.append(line.toString() + "\n");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** 对应原版 yg/r#F：拼好标题和日志行后启动本页 */
    static void start(android.content.Context context, String title, List<String> lines) {
        android.content.Intent intent =
                new android.content.Intent(context, LoggerActivity.class);
        intent.putExtra(EXTRA_TITLE, title);
        ArrayList<CharSequence> list = new ArrayList<>();
        if (lines != null) {
            list.addAll(lines);
        }
        intent.putCharSequenceArrayListExtra(EXTRA_LIST, list);
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }
}
