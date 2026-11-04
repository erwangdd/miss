package com.dox.dxo;

import android.Manifest;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 记账簿（对应原版 com.xiao.jun.ui.book.BookActivity）。
 *
 * 原版逻辑要点：
 * 1. 两个页签「日常记账」「提现记账」，切换时只显示对应那一块。
 * 2. 日常记账按「状态」筛选，下拉框内容来自状态枚举（原版就叫 记账簿1~4）。
 * 3. 今日 / 本周 / 本月 / 上月 是日期范围筛选，范围是「起点 0 点 ~ 今天 0 点」。
 * 4. 汇总全部按当前筛选结果实时算：本金/佣金各自的 总额、未返、已返。
 * 5. 点「本:」「佣:」可以切换已返/未返；点删除有确认弹窗。
 * 6. 点列表第一列（平台名称）进入编辑页；点「添加」进入新增页，返回后重新查库刷新。
 * 7. 点右上角分享图标，把全部记录导成 记账簿.csv（GBK）并发起系统分享。
 * 8. 点顶部日期文字弹日期选择器，按「那一天」筛选。
 *
 * 数据放在 BookStore（对应原版 LitePal 数据库），添加页保存后回到这里重新读取。
 */
public class BookActivity extends AppCompatActivity implements
        BookRecordAdapter.Listener, BookWithdrawAdapter.Listener {

    private static final String TAG = "BookActivity";

    /** 打开添加页的请求码 */
    private static final int REQUEST_ADD = 1;
    /** 申请写外置存储（Android 9 及以下导出 CSV 要写 /sdcard/Documents） */
    private static final int REQUEST_WRITE_STORAGE = 2;

    /** 下拉框里的状态，对应原版 i4/c 的 stateStr（原版文案就是 记账簿1~4） */
    private static final String[] STATE_NAMES = {"记账簿1", "记账簿2", "记账簿3", "记账簿4"};
    private static final int[] STATE_VALUES = {
            BookRecord.STATE_UNRETURNED,
            BookRecord.STATE_COMPLETED,
            BookRecord.STATE_NOT_WITHDRAWN,
            BookRecord.STATE_WITHDRAWN
    };

    /** 顶部日期文字的格式，对应原版 Ltg/b#B() 里的 "yyyy年MM月dd日" */
    private static final String DATE_TITLE_PATTERN = "yyyy年MM月dd日";

    /** CSV 文件名 / 编码，对应原版 Ltg/b#P(View) 里解出来的两个字符串 */
    private static final String EXPORT_FILE_NAME = "记账簿.csv";
    private static final String EXPORT_CHARSET = "GBK";

    private final SimpleDateFormat dayFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);
    private final SimpleDateFormat titleFormat = new SimpleDateFormat(DATE_TITLE_PATTERN, Locale.CHINA);

    private BookRecordAdapter dailyAdapter;
    private BookWithdrawAdapter withdrawAdapter;

    private Spinner spinnerState;
    private View pageDaily;
    private View pageWithdraw;
    private TextView tvDateDaily;
    private TextView tvDateWithdraw;

    /** 当前选中的页签是否是「提现记账」 */
    private boolean withdrawTab;
    /** 日常记账当前筛选的状态 */
    private int currentState = BookRecord.STATE_UNRETURNED;

    /**
     * 筛选区间。对应原版 Ltg/b 的字段 k（只存起点）+ 查询时临时传的终点：
     * 点「今日/本周/本月/上月」→ 起点按文字算，终点是 new Date()；
     * 用日期选择器选某天 → 起点和终点都是那一天。
     */
    private Date rangeBegin = new Date();
    private Date rangeEnd = new Date();

    /**
     * 原版 BookActivity 的字段 `w`：`Calendar.getInstance()`，在 Activity 构造时就建好，
     * 之后全程只被 `t(Ltg/b)` 读年月日给 DatePickerDialog 当初始值，从不 `set()`。
     * 也就是说：即便页面跨了零点，日期选择器也还是停在页面创建那天。
     */
    private final Calendar pickerCalendar = Calendar.getInstance();

    /** 初始化下拉框时会触发 onItemSelected，用它挡掉第一次 */
    private boolean initializingSpinner;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_book);

        // 右上角分享：原版 binding_2 → Ltg/b#P(View) 导出 CSV 并分享
        findViewById(R.id.btn_share).setOnClickListener(v -> onClickExport());

        // 原版返回走 Toolbar 的 navigationIcon
        androidx.appcompat.widget.Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        pageDaily = findViewById(R.id.page_daily);
        pageWithdraw = findViewById(R.id.page_withdraw);
        tvDateDaily = findViewById(R.id.tv_date_daily);
        tvDateWithdraw = findViewById(R.id.tv_date_withdraw);

        // ---- 日常记账列表 ----
        RecyclerView dailyList = findViewById(R.id.list_daily);
        dailyList.setLayoutManager(new LinearLayoutManager(this));
        dailyAdapter = new BookRecordAdapter(this);
        dailyList.setAdapter(dailyAdapter);

        // ---- 提现记账列表 ----
        RecyclerView withdrawList = findViewById(R.id.list_withdraw);
        withdrawList.setLayoutManager(new LinearLayoutManager(this));
        withdrawAdapter = new BookWithdrawAdapter(this);
        withdrawList.setAdapter(withdrawAdapter);

        // ---- 状态下拉框 ----
        spinnerState = findViewById(R.id.spinner_state);
        ArrayAdapter<String> stateAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, STATE_NAMES);
        stateAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerState.setAdapter(stateAdapter);
        spinnerState.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                if (initializingSpinner) {
                    return;
                }
                currentState = STATE_VALUES[position];
                refresh();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });

        // ---- 页签 ----
        TabLayout tabLayout = findViewById(R.id.tab_layout);
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                // 原版就是按文字判断的：等于「提现记账」切到提现，否则回到日常
                withdrawTab = "提现记账".contentEquals(tab.getText() == null ? "" : tab.getText());
                pageWithdraw.setVisibility(withdrawTab ? View.VISIBLE : View.GONE);
                pageDaily.setVisibility(withdrawTab ? View.GONE : View.VISIBLE);
                refresh();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        // ---- 日期范围按钮：原版四个按钮 + 提现三个按钮共用同一个 M(View)，按按钮文字判断 ----
        View.OnClickListener rangeClick = this::onClickRange;
        findViewById(R.id.btn_today).setOnClickListener(rangeClick);
        findViewById(R.id.btn_week).setOnClickListener(rangeClick);
        findViewById(R.id.btn_month).setOnClickListener(rangeClick);
        findViewById(R.id.btn_last_month).setOnClickListener(rangeClick);
        findViewById(R.id.btn_w_today).setOnClickListener(rangeClick);
        findViewById(R.id.btn_w_week).setOnClickListener(rangeClick);
        findViewById(R.id.btn_w_month).setOnClickListener(rangeClick);

        // 原版点「当前时间」那块文字会弹日期选择器（另一个监听器 O(View)）
        View.OnClickListener picker = v -> showDatePicker();
        tvDateDaily.setOnClickListener(picker);
        tvDateWithdraw.setOnClickListener(picker);

        // ---- 添加按钮：原版 tg.b#Q 带上当前状态打开 BookAddActivity ----
        findViewById(R.id.btn_add_record).setOnClickListener(v -> openAdd(currentState));
        findViewById(R.id.btn_add_withdraw).setOnClickListener(v -> openAdd(BookRecord.STATE_WITHDRAWAL));

        initializingSpinner = true;
        spinnerState.setSelection(0);
        initializingSpinner = false;

        // 首次进入：区间是「今天 ~ 今天」，顶部日期显示今天
        rangeBegin = new Date();
        rangeEnd = new Date();
        updateDateText();
        refresh();
    }

    /** 原版 BookActivity#D(Li4/c)：带 state 打开添加页 */
    private void openAdd(int state) {
        Intent intent = new Intent(this, BookAddActivity.class);
        intent.putExtra(BookAddActivity.EXTRA_STATE, state);
        startActivityForResult(intent, REQUEST_ADD);
    }

    /** 原版 BookKeeping#updateRecord(View)：带 id + state 打开添加页（修改模式） */
    @Override
    public void onEdit(BookRecord item) {
        Intent intent = new Intent(this, BookAddActivity.class);
        intent.putExtra(BookAddActivity.EXTRA_STATE, item.status);
        intent.putExtra(BookAddActivity.EXTRA_ID, item.id);
        startActivityForResult(intent, REQUEST_ADD);
    }

    /** 添加页保存成功返回后，重新读库刷新（原版是重新查 LitePal） */
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_ADD) {
            // 不管有没有保存成功都刷新一次，省得漏掉
            refresh();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    // ==================== 日期范围 ====================

    /**
     * 原版 Ltg/b#M(View)：按按钮文字决定起点，终点统一是 new Date()。
     * 原文三个 equalsIgnoreCase 分别命中「本周」「本月」「上月」，都不命中（即「今日」）就走 new Date()。
     *
     * 注意：原版这里只改了字段 k 然后直接查询，**没有**触发 B()（顶部日期文字）的重新绑定，
     * 所以点这几个按钮时顶部的日期文字不会变，只有用日期选择器选日期才会变。此处照原版复刻。
     */
    private void onClickRange(View view) {
        if (!(view instanceof TextView)) {
            return;
        }
        String text = ((TextView) view).getText().toString();
        Calendar calendar;
        if (text.equalsIgnoreCase("本周")) {
            calendar = Calendar.getInstance();
            calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        } else if (text.equalsIgnoreCase("本月")) {
            calendar = Calendar.getInstance();
            calendar.set(Calendar.DAY_OF_MONTH, 1);
        } else if (text.equalsIgnoreCase("上月")) {
            calendar = Calendar.getInstance();
            calendar.set(Calendar.MONTH, calendar.get(Calendar.MONTH) - 1);
            calendar.set(Calendar.DAY_OF_MONTH, 1);
        } else {
            // 「今日」以及其它任何文字
            calendar = Calendar.getInstance();
        }
        rangeBegin = calendar.getTime();
        rangeEnd = new Date();

        // 原版：i("当前时间：%s", bi/g#d(k))，只写日志
        Log.i(TAG, String.format("当前时间：%s", dateTimeOf(rangeBegin)));
        refresh();
    }

    /**
     * 原版点顶部日期文字弹出的日期选择框（`BookActivity#t(Ltg/b)`）。
     * 初始年月日取自 Activity 字段 `w` —— 那就是 Activity 创建时的一次 `Calendar.getInstance()`，
     * 之后从没被 `set()` 过，所以调用前不需要 `clear()`，也不用每次重新取当天。
     */
    private void showDatePicker() {
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> onDateSet(year, month, dayOfMonth),
                pickerCalendar.get(Calendar.YEAR), pickerCalendar.get(Calendar.MONTH),
                pickerCalendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    /**
     * 原版 BookActivity$a#onDateSet：
     * 先 Calendar.getInstance()，再只 set 年 / 月 / 日（**不清零时分秒**），
     * 然后 i("选择的日期：%s", ...) + N(time) + A(time, time)。
     * 因为原版写库时 addTime 已经被 bi/g#i 归零到 00:00，所以「同一天 0 点 ~ 同一天 0 点」
     * 正好能命中那一天的所有记录。本项目 date 本身就是 yyyy-MM-dd，等价。
     */
    private void onDateSet(int year, int month, int dayOfMonth) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.YEAR, year);
        calendar.set(Calendar.MONTH, month);
        calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
        Date time = calendar.getTime();

        // 原版 N(Date)：改 k 并触发 B() 重新绑定（这就是顶部日期文字唯一会变的地方）
        rangeBegin = time;
        rangeEnd = time;
        updateDateText();

        // 原版：i("选择的日期：%s", bi/g#d(time))
        Log.i(TAG, String.format("选择的日期：%s", dateTimeOf(time)));
        refresh();
    }

    /**
     * 顶部日期文字。原版 Ltg/b#B() 用 bi/g#e(k, "yyyy年MM月dd日")，
     * 显示的是**筛选起点**，且只有 N(Date)（选日期）会触发它刷新。
     */
    private void updateDateText() {
        String text = titleFormat.format(rangeBegin);
        tvDateDaily.setText(text);
        tvDateWithdraw.setText(text);
    }

    /** 原版 bi/g#d(Date) → 默认格式 bi/g.a = "yyyy-MM-dd HH:mm:ss"，只用于日志 */
    private String dateTimeOf(Date date) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(date);
    }

    // ==================== 刷新 ====================

    /** 刷新列表 + 顶部汇总 */
    private void refresh() {
        if (withdrawTab) {
            List<BookRecord> data = filterWithdraw();
            withdrawAdapter.submit(data);
            updateWithdrawSummary(data);
        } else {
            List<BookRecord> data = filterDaily();
            dailyAdapter.submit(data);
            updateDailySummary(data);
        }
    }

    private List<BookRecord> filterDaily() {
        List<BookRecord> result = new ArrayList<>();
        for (BookRecord item : BookStore.get().daily()) {
            if (item.status != currentState) {
                continue;
            }
            if (!inRange(item)) {
                continue;
            }
            result.add(item);
        }
        return result;
    }

    private List<BookRecord> filterWithdraw() {
        List<BookRecord> result = new ArrayList<>();
        for (BookRecord item : BookStore.get().withdraw()) {
            if (!inRange(item)) {
                continue;
            }
            result.add(item);
        }
        return result;
    }

    /**
     * 记录日期是否落在 [rangeBegin, rangeEnd] 里（含首尾，按天比较）。
     * 注意：不能直接比 "yyyy-MM-dd" 字符串，"2026-09-16" 字典序比 "2026-10-01" 大，
     * 会把上个月的记录算进本月。这里转成 20260916 这样的整数再比。
     * 原版 addTime 存的是时间戳（数字），比较时不存在这个问题。
     */
    private boolean inRange(BookRecord item) {
        int day = dayKey(item.date);
        return day >= dayKey(dayFormat.format(rangeBegin)) && day <= dayKey(dayFormat.format(rangeEnd));
    }

    private int dayKey(String date) {
        return Integer.parseInt(date.replace("-", ""));
    }

    // ==================== 导出分享 ====================

    /**
     * 原版 Ltg/b#P(View)：把 LitePal 里**全部** BookKeeping 记录（不分页签、不分状态筛选）
     * 按 status 的枚举序升序排好，拼成 CSV 写到 Documents/记账簿.csv（GBK），然后发起系统分享。
     */
    private void onClickExport() {
        // Android 9 及以下写公共目录要运行时权限；没有就先申请，授权后在回调里继续
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P
                && ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQUEST_WRITE_STORAGE);
            return;
        }
        exportCsv();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_WRITE_STORAGE) {
            // 给不给都继续：不给就退回 App 私有目录
            exportCsv();
        }
    }

    /** 拼 CSV 并写文件，成功后弹「分享到」 */
    private void exportCsv() {
        StringBuilder sb = new StringBuilder();
        // 表头（原版逐个 append，末尾带 \n）
        sb.append("类型,");
        sb.append("平台名称,");
        sb.append("记录时间,");
        sb.append("本金,");
        sb.append("本返,");
        sb.append("佣金,");
        sb.append("佣返,");
        sb.append("平台,");
        sb.append("买号,");
        sb.append("店铺,");
        sb.append("备注\n");

        List<BookRecord> all = new ArrayList<>();
        all.addAll(BookStore.get().daily());
        all.addAll(BookStore.get().withdraw());
        // 原版 LitePal.findAll 默认按 id 升序返回，再被 Collections.sort 稳定排序，所以同一状态内保持 id 升序。
        // 本项目的 list 是 id 降序（新的在最上面），这里先还原成 id 升序。
        Collections.sort(all, (a, b) -> Long.compare(a.id, b.id));
        // 原版 Collections.sort(list, b$b) → status.compareTo(other.status)，即枚举声明序：
        // UnreturnedFunds → Completed → NotWithdrawn → Withdrawn → Withdrawal
        Collections.sort(all, (a, b) -> statusOrder(a.status) - statusOrder(b.status));

        for (BookRecord item : all) {
            List<String> columns = new ArrayList<>();
            columns.add(item.getStateStr());                       // 类型
            columns.add(safe(item.platformName));                   // 平台名称（原版 data1）
            columns.add(item.date);                                 // 记录时间（yyyy-MM-dd）
            columns.add("" + item.price);                           // 本金

            if (item.isWithdrawal()) {
                columns.add(item.benFan ? "已提现" : "未提现");      // 本返
            } else {
                columns.add(item.benFan ? "已返" : "未返");
            }

            if (item.isWithdrawal()) {
                // 提现记录三列为空：佣金 / 佣返 / 平台
                columns.add("");
                columns.add("");
                columns.add("");
            } else {
                columns.add("" + item.commission);                  // 佣金
                columns.add(item.yongFan ? "已返" : "未返");         // 佣返
                columns.add(safe(item.platformType));                // 平台
            }
            columns.add(safe(item.name));                            // 买号（原版 userName）
            columns.add(safe(item.shopName));                        // 店铺
            columns.add(safe(item.remarks));                         // 备注

            sb.append(TextUtils.join(",", columns)).append("\n");
        }

        String csv = sb.toString();
        Charset gbk = Charset.forName(EXPORT_CHARSET);
        // 原版 Lbi/j#a：Environment.getExternalStoragePublicDirectory(DIRECTORY_DOCUMENTS) + 文件名
        File file = new File(Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOCUMENTS), EXPORT_FILE_NAME);
        if (!writeText(file, csv, gbk)) {
            // 公共目录写不进去（没权限 / Android 10+ 分区存储）就退回 App 私有目录，
            // 保证分享功能仍然可用；原版有 MANAGE_EXTERNAL_STORAGE 才敢直接写公共目录。
            File fallback = new File(getExternalFilesDir(null), EXPORT_FILE_NAME);
            if (!writeText(fallback, csv, gbk)) {
                Toast.makeText(this, "导出失败", Toast.LENGTH_SHORT).show();
                return;
            }
            file = fallback;
        }
        shareCsv(file);
    }

    /** 写文本文件，父目录不存在就建 */
    private boolean writeText(File file, String content, Charset charset) {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            return false;
        }
        OutputStream out = null;
        try {
            out = new FileOutputStream(file);
            out.write(content.getBytes(charset));
            out.flush();
            return true;
        } catch (IOException e) {
            Log.e(TAG, "写文件失败: " + file, e);
            return false;
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    /** 原版 BookActivity#P(File)：ACTION_SEND + EXTRA_STREAM + 授权读 + createChooser("分享到") */
    private void shareCsv(File file) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/*");
        Uri uri = FileProvider.getUriForFile(this, getPackageName(), file);
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(intent, "分享到"));
    }

    /** 原版 status 字段是枚举，导出排序按枚举声明序；这里把数值映射成同一顺序 */
    private int statusOrder(int status) {
        switch (status) {
            case BookRecord.STATE_UNRETURNED:
                return 0;
            case BookRecord.STATE_COMPLETED:
                return 1;
            case BookRecord.STATE_NOT_WITHDRAWN:
                return 2;
            case BookRecord.STATE_WITHDRAWN:
                return 3;
            case BookRecord.STATE_WITHDRAWAL:
            default:
                return 4;
        }
    }

    /** 导出用：null 当空串（原版 LitePal 里空字段就是 ""，不会出现 null） */
    private String safe(String value) {
        return value == null ? "" : value;
    }

    // ==================== 汇总 ====================

    /** 原版 tg.b#t(List)：本金总额 / 未返 / 已返 + 佣金总额 / 未返 / 已返 */
    private void updateDailySummary(List<BookRecord> data) {
        double benTotal = 0, benReturned = 0, benUnreturned = 0;
        double yongTotal = 0, yongReturned = 0, yongUnreturned = 0;
        for (BookRecord item : data) {
            benTotal += item.price;
            if (item.benFan) {
                benReturned += item.price;
            } else {
                benUnreturned += item.price;
            }
            yongTotal += item.commission;
            if (item.yongFan) {
                yongReturned += item.commission;
            } else {
                yongUnreturned += item.commission;
            }
        }
        ((TextView) findViewById(R.id.tv_ben_total)).setText(String.valueOf(round(benTotal)));
        ((TextView) findViewById(R.id.tv_ben_unreturned)).setText(String.valueOf(round(benUnreturned)));
        ((TextView) findViewById(R.id.tv_ben_returned)).setText(String.valueOf(round(benReturned)));
        ((TextView) findViewById(R.id.tv_yong_total)).setText(String.valueOf(round(yongTotal)));
        ((TextView) findViewById(R.id.tv_yong_unreturned)).setText(String.valueOf(round(yongUnreturned)));
        ((TextView) findViewById(R.id.tv_yong_returned)).setText(String.valueOf(round(yongReturned)));
    }

    /** 原版 tg.b#u(List)：提现总额 / 未到账 / 已到账 */
    private void updateWithdrawSummary(List<BookRecord> data) {
        double total = 0, wait = 0, done = 0;
        for (BookRecord item : data) {
            total += item.price;
            if (item.benFan) {
                done += item.price;
            } else {
                wait += item.price;
            }
        }
        ((TextView) findViewById(R.id.tv_w_total)).setText(String.valueOf(round(total)));
        ((TextView) findViewById(R.id.tv_w_wait)).setText(String.valueOf(round(wait)));
        ((TextView) findViewById(R.id.tv_w_done)).setText(String.valueOf(round(done)));
    }

    /** 消除浮点累加误差：100.30000000000001 这种显示成 100.3 */
    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    // ==================== 列表交互 ====================

    @Override
    public void onToggleBen(BookRecord item) {
        item.benFan = !item.benFan;
        dailyAdapter.notifyDataSetChanged();
        updateDailySummary(dailyAdapter.getItems());
    }

    @Override
    public void onToggleYong(BookRecord item) {
        item.yongFan = !item.yongFan;
        dailyAdapter.notifyDataSetChanged();
        updateDailySummary(dailyAdapter.getItems());
    }

    @Override
    public void onToggle(BookRecord item) {
        item.benFan = !item.benFan;
        withdrawAdapter.notifyDataSetChanged();
        updateWithdrawSummary(withdrawAdapter.getItems());
    }

    /** 原版删除前的确认框：标题「确定要删除记录吗？」 按钮「确定」/「取消」 */
    @Override
    public void onDelete(final BookRecord item) {
        new AlertDialog.Builder(this)
                .setTitle("确定要删除记录吗？")
                .setPositiveButton("确定", (dialog, which) -> {
                    BookStore.get().listByStatus(item.status).remove(item);
                    if (item.isWithdrawal()) {
                        withdrawAdapter.submit(filterWithdraw());
                        updateWithdrawSummary(withdrawAdapter.getItems());
                    } else {
                        dailyAdapter.submit(filterDaily());
                        updateDailySummary(dailyAdapter.getItems());
                    }
                })
                .setNegativeButton("取消", null)
                .setCancelable(false)
                .show();
    }
}
