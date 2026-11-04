package com.dox.dxo;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 今日接单 → 接单记录页（对应原版 ActivityTodaySuccessRecord + todayrecord/a + TodaySuccessRecordInfo）。
 *
 * 原版数据存在手机本地数据库（LitePal 的 TodaySuccessRecordInfo 表），卸载会清空，
 * 所以标题才写「接单记录（卸载会清空）」。本项目没有数据库，用 RECORDS 这个静态列表代替，
 * 任务接单成功时会往里加一条（Lm4/b#onError 的 Lj4/b 分支）。
 *
 * 与原版逐项对应：
 *   todayrecord/a#s(Context)      → loadToday()
 *   todayrecord/a#r()             → countText()
 *   todayrecord/a#v(start, end)   → queryByRange()
 *   todayrecord/a#t(View)         → finish()（返回）
 *   todayrecord/a#u(View)         → showDatePicker()
 *   ActivityTodaySuccessRecord#B()→ showDatePicker()
 *   ActivityTodaySuccessRecord$a  → DatePickerDialog 的 OnDateSetListener
 */
public class TodayRecordActivity extends AppCompatActivity implements TodayRecordAdapter.Listener {

    private static final String TAG = "TodayRecordActivity";
    /** 原版 Lbi/g#a，即 Lbi/g 的默认日期格式 */
    private static final String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    private TodayRecordAdapter adapter;
    private TextView countView;
    /** 当前查询的日期，对应 todayrecord/a#j，初值 "" */
    private String currentDate = "";
    /** 页面数据源，对应 todayrecord/a#i，adapter 与它共用同一个引用 */
    private final List<TodayRecord> records = new ArrayList<>();

    /**
     * 对应 ActivityTodaySuccessRecord#x：构造时取一次 Calendar.getInstance()，
     * 之后全程不 set / 不 clear，所以日期选择器每次都停在第 0 次进页面那天。
     */
    private final Calendar pickerCalendar = Calendar.getInstance();

    /** 接单记录的内存仓库，替代原版 TodaySuccessRecordInfo 表（按 id 倒序，最新在前） */
    private static final List<TodayRecord> RECORDS = new ArrayList<>();
    private static long nextId = 1;

    /**
     * 任务接单成功时写一条记录，对应 Lm4/b#onError 里
     * new TodaySuccessRecordInfo(taskConfig) + setRemarks(surpriseInfo) + save()。
     */
    static void addRecord(String platformName, String username, String remarks) {
        long id = nextId++;
        RECORDS.add(0, new TodayRecord(id, platformName, username, new Date(), remarks));
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_today_record);

        countView = findViewById(R.id.tv_count);

        // 对应 todayrecord/a#s(Context)：当前日期 + 查「今天 00:00 之后」的记录
        loadToday();

        RecyclerView list = findViewById(R.id.record_list);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        // 对应 Lph/a#s0()：G2(true) = setSmoothScrollbarEnabled(true)
        layoutManager.setSmoothScrollbarEnabled(true);
        list.setLayoutManager(layoutManager);
        adapter = new TodayRecordAdapter(records, this);
        list.setAdapter(adapter);

        // binding_1 → todayrecord/a#t(View) → ActivityTodaySuccessRecord#n() → finish()
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        // binding_3 → todayrecord/a#u(View) → ActivityTodaySuccessRecord#B()
        findViewById(R.id.btn_query_by_date).setOnClickListener(v -> showDatePicker());

        // binding_2 的绑定值来自 todayrecord/a#r()
        updateCount();
    }

    /** 对应 todayrecord/a#s(Context)：默认查「今天」 */
    private void loadToday() {
        seedIfEmpty();
        currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(new Date());
        // 原版：where("datetime > ?", 今天 00:00:00).order("id desc")
        Date start = parseDateTime(currentDate + " 00:00:00");
        records.clear();
        for (TodayRecord r : RECORDS) {
            if (r.datetime.getTime() > start.getTime()) {
                records.add(r);
            }
        }
        // 原版 order("id desc")
        records.sort((a, b) -> Long.compare(b.id, a.id));
    }

    /**
     * 对应 todayrecord/a#v(String, String)。
     *
     * 原版逻辑：
     *   1. j = 第一个参数（未补零的 "年-月-日"），直接当顶部日期文字
     *   2. 两串各自补上 " 00:00:00" 后按 Lbi/g#a 解析成 Date
     *      ——第二个参数原版传的就是「日+1」，所以结束时间是次日零点
     *   3. where("datetime BETWEEN ? AND ?").order("id desc")
     *   4. 结果非空时清空 i、addAll、adapter.notifyDataSetChanged()
     *      再 k(0x63) 刷新条数文字、k(5) 刷新 adapter 绑定
     */
    private void queryByRange(String startText, String endText) {
        currentDate = startText;
        Date start = parseDateTime(startText + " 00:00:00");
        Date end = parseDateTime(endText + " 00:00:00");
        // 原版查询前先 Lbi/g#Q(startMillis) 打了一条日志，不影响界面
        android.util.Log.i(TAG, new SimpleDateFormat(DATE_TIME_PATTERN, Locale.CHINA)
                .format(start));

        List<TodayRecord> result = new ArrayList<>();
        for (TodayRecord r : RECORDS) {
            long t = r.datetime.getTime();
            if (t >= start.getTime() && t <= end.getTime()) {
                result.add(r);
            }
        }
        // 原版 order("id desc")：id 大的在前
        result.sort((a, b) -> Long.compare(b.id, a.id));

        if (result != null) {
            records.clear();
            records.addAll(result);
            adapter.notifyDataSetChanged();
            updateCount();
        }
    }

    /** 对应 todayrecord/a#r()：j + " 当日接单：" + i.size() */
    private String countText() {
        return currentDate + " 当日接单：" + records.size();
    }

    private void updateCount() {
        countView.setText(countText());
    }

    /**
     * 对应 ActivityTodaySuccessRecord#B()：
     * 从字段 x 里取 YEAR / MONTH / DAY_OF_MONTH 作为初值，
     * 再 new DatePickerDialog(this, listener, y, m, d).show()。
     */
    private void showDatePicker() {
        int year = pickerCalendar.get(Calendar.YEAR);
        int month = pickerCalendar.get(Calendar.MONTH);
        int day = pickerCalendar.get(Calendar.DAY_OF_MONTH);
        new DatePickerDialog(this, (view, y, m, d) -> {
            // 对应 ActivityTodaySuccessRecord$a#onDateSet：
            // 第一串用 d，第二串原版就是 d + 1，都未补零
            String start = y + "-" + (m + 1) + "-" + d;
            String end = y + "-" + (m + 1) + "-" + (d + 1);
            // 原版 ActivityTodaySuccessRecord#K0 → Lh4/a#y0，只打日志
            android.util.Log.i(TAG, String.format(Locale.CHINA,
                    "选择的开始日期：%s，结束日期：%s", start, end));
            queryByRange(start, end);
        }, year, month, day).show();
    }

    /** 对应 Lbi/g#N(String) → O(String, "yyyy-MM-dd HH:mm:ss")，解析失败返回当前时间 */
    private static Date parseDateTime(String text) {
        try {
            return new SimpleDateFormat(DATE_TIME_PATTERN, Locale.CHINA).parse(text);
        } catch (Exception e) {
            e.printStackTrace();
            return new Date();
        }
    }

    /**
     * 本项目没有数据库，首次进入时补几条演示记录。
     * 特意掺了两条「昨天」的，用来验证按日期查询确实只按日期过滤。
     */
    private static void seedIfEmpty() {
        if (!RECORDS.isEmpty()) {
            return;
        }
        Calendar today = Calendar.getInstance();
        Calendar yesterday = (Calendar) today.clone();
        yesterday.add(Calendar.DAY_OF_MONTH, -1);

        seed(yesterday, 8, 3, 55, "小青柠", "17710238841", "");
        seed(yesterday, 20, 41, 9, "轻享购", "15377114559", "自动接单成功");
        seed(today, 9, 12, 18, "轻享购", "15377114559", "自动接单成功");
        seed(today, 10, 35, 47, "仙女座/秒度", "13982440973", "自动接单成功");
        seed(today, 11, 8, 32, "小青柠", "17710238841", "手动接单");
        seed(today, 13, 20, 5, "淘会选", "15058890312", "自动接单成功");
    }

    /** 往仓库里补一条指定时刻的记录（时间从早到晚追加，天然就是 id 递增） */
    private static void seed(Calendar day, int hour, int minute, int second,
                             String platformName, String username, String remarks) {
        Calendar c = (Calendar) day.clone();
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, second);
        c.set(Calendar.MILLISECOND, 0);
        RECORDS.add(new TodayRecord(nextId++, platformName, username, c.getTime(), remarks));
    }

    /**
     * 对应 TodaySuccessRecordInfo#onDetailClick(View)：
     *   remarks 为空 → 什么都不做（按钮本来也是 GONE）
     *   remarks 以 "http" 开头 → Lbi/d#B，ACTION_VIEW 打开
     *   其余 → Lbi/d#d 复制到剪贴板，再 Toast「已复制详细信息」
     */
    @Override
    public void onDetail(TodayRecord item) {
        if (TextUtils.isEmpty(item.remarks)) {
            return;
        }
        if (item.remarks.startsWith("http")) {
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(item.remarks));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
            } catch (Exception e) {
                e.printStackTrace();
            }
            return;
        }
        ClipboardManager cm = (ClipboardManager) getApplicationContext()
                .getSystemService(CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("fuyun", item.remarks));
        }
        Toast.makeText(getApplicationContext(), "已复制详细信息", Toast.LENGTH_SHORT).show();
    }

    /**
     * 对应 TodaySuccessRecordInfo#onClick(View)：
     *   AlertDialog，标题「确定要删除数据吗？」，按钮「确定」/「取消」，
     *   setCancelable(false) + setCanceledOnTouchOutside(false)。
     * 点确定：id > 0 时 delete()，删成功再从 adapter 里移除并 notifyDataSetChanged。
     * 注意原版删完不刷新顶部条数文字。
     */
    @Override
    public void onDelete(TodayRecord item) {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("确定要删除数据吗？")
                .setPositiveButton("确定", (d, which) -> {
                    try {
                        if (item.id > 0) {
                            RECORDS.remove(item);
                            adapter.remove(item);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                })
                .setNegativeButton("取消", (d, which) -> {
                })
                .create();
        // 原版：setCancelable(false) + setCanceledOnTouchOutside(false)，然后 show()
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);
        dialog.show();
    }
}
