package com.dox.dxo;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * 添加 / 修改记账（对应原版 com.xiao.jun.ui.book.BookAddActivity + ViewModel tg.a）。
 *
 * 原版运行顺序：
 * 1. BookActivity 点「添加」→ 带 state 打开本页；点列表第一列（平台名称）→ 带 id + state 打开本页。
 * 2. 标题 = 「新增」/「修改」 + 空格 + 状态名，例如「新增 记账簿1」「修改 提现记录」。
 * 3. 任务时间默认今天，点一下弹日期选择框，选完显示成 yyyy年MM月dd日。
 * 4. 点保存 → 依次校验：平台名称 → 下单平台 → 下单买号，空了就 Toast 并 return。
 * 5. 全部通过 → 保存 → Toast「保存成功」→ finish() 返回列表。
 * 6. 状态是「提现记录」时，任务佣金 / 下单平台 / 店铺信息 三行隐藏。
 */
public class BookAddActivity extends AppCompatActivity {

    /** 原版 Intent 的 key："id" */
    public static final String EXTRA_ID = "id";
    /** 原版 Intent 的 key："state" */
    public static final String EXTRA_STATE = "state";

    private final SimpleDateFormat storeFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);
    private final SimpleDateFormat showFormat = new SimpleDateFormat("yyyy年MM月dd日", Locale.CHINA);

    /** 原版 tg.a#j：日期选择器用，默认今天 */
    private final Calendar calendar = Calendar.getInstance();
    /** 原版 tg.a#i：正在编辑的记录 */
    private BookRecord record;
    /** 原版 BookAddActivity#v：当前状态 */
    private int state = BookRecord.STATE_UNRETURNED;

    private EditText etPlatformName;
    private EditText etPrice;
    private EditText etCommission;
    private EditText etPlatformType;
    private EditText etUserName;
    private EditText etShopName;
    private EditText etRemarks;
    private SwitchCompat swBen;
    private SwitchCompat swYong;
    private TextView tvDate;

    /** 防止初始化时回填内容触发开关的监听把数据改乱 */
    private boolean binding;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_book_add);

        // 原版：getIntExtra("state", 1) → i4/c.indexOf(state)
        state = getIntent().getIntExtra(EXTRA_STATE, BookRecord.STATE_UNRETURNED);
        long id = getIntent().getLongExtra(EXTRA_ID, 0);

        // 原版：id > 0 从库里查出来改，否则 new 一条并设置状态
        if (id > 0) {
            BookRecord found = BookStore.get().findById(id);
            if (found != null) {
                state = found.status;
                record = BookStore.get().copyOf(found);
            }
        }
        if (record == null) {
            record = BookStore.get().createEmpty(state);
        }

        // 原版 tg.a#j 用记录的 addTime 初始化，保证点日期时先是记录当前日期
        setCalendarFromDate(record.date);

        // 原版标题：「%s %s」格式化成「新增 记账簿1」/「修改 提现记录」
        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        ((TextView) findViewById(R.id.tv_title)).setText(
                (id > 0 ? "修改" : "新增") + " " + record.getStateStr());

        bindViews();
        fillViews();

        // 原版 tg.a#B(View)：点「任务时间」弹 DatePickerDialog
        tvDate.setOnClickListener(v -> showDatePicker());

        // 原版 checkbox tag 判定：ben → setBenFan，yong → setYongFan
        swBen.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!binding) {
                record.benFan = isChecked;
            }
        });
        swYong.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!binding) {
                record.yongFan = isChecked;
            }
        });

        findViewById(R.id.btn_save).setOnClickListener(v -> save());

        // 原版 ActivityBookAddBindingImpl：Withdrawal 状态下把这三块 setVisibility(8)
        boolean withdrawal = state == BookRecord.STATE_WITHDRAWAL;
        findViewById(R.id.row_commission).setVisibility(withdrawal ? android.view.View.GONE : android.view.View.VISIBLE);
        findViewById(R.id.row_platform_type).setVisibility(withdrawal ? android.view.View.GONE : android.view.View.VISIBLE);
        findViewById(R.id.row_shop).setVisibility(withdrawal ? android.view.View.GONE : android.view.View.VISIBLE);
    }

    private void bindViews() {
        etPlatformName = findViewById(R.id.et_platform_name);
        etPrice = findViewById(R.id.et_price);
        etCommission = findViewById(R.id.et_commission);
        etPlatformType = findViewById(R.id.et_platform_type);
        etUserName = findViewById(R.id.et_user_name);
        etShopName = findViewById(R.id.et_shop_name);
        etRemarks = findViewById(R.id.et_remarks);
        swBen = findViewById(R.id.sw_ben);
        swYong = findViewById(R.id.sw_yong);
        tvDate = findViewById(R.id.tv_date);
    }

    /** 原版 executeBindings 把记录里的值回填到控件上 */
    private void fillViews() {
        binding = true;
        tvDate.setText(showFormat.format(record.date == null ? new Date() : toDate(record.date)));
        etPlatformName.setText(record.platformName);
        // 原版 tg.a#x() / #v() 是 String.valueOf(double)，0.0 也会显示出来
        etPrice.setText(String.valueOf(record.price));
        etCommission.setText(String.valueOf(record.commission));
        etPlatformType.setText(record.platformType);
        etUserName.setText(record.name);
        etShopName.setText(record.shopName);
        etRemarks.setText(record.remarks);
        swBen.setChecked(record.benFan);
        swYong.setChecked(record.yongFan);
        binding = false;
    }

    /** 原版 tg.a#B(View)：用记录里的年月日作为初始值弹日期框 */
    private void showDatePicker() {
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            // 原版 Ltg/a$a#onDateSet：Calendar.set 年月日，回填日期与 addTime
            calendar.set(Calendar.YEAR, year);
            calendar.set(Calendar.MONTH, month);
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
            Date chosen = calendar.getTime();
            tvDate.setText(showFormat.format(chosen));
            record.date = storeFormat.format(chosen);
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    /**
     * 原版 tg.a#A(View)：校验顺序固定，
     * 平台名称(data1) → 下单平台(platformType) → 下单买号(userName)。
     */
    private void save() {
        // 先把控件上的值收回记录里（相当于原版 DataBinding 的双向绑定）
        record.platformName = text(etPlatformName);
        record.price = parseDouble(text(etPrice));
        record.commission = parseDouble(text(etCommission));
        record.platformType = text(etPlatformType);
        record.name = text(etUserName);
        record.shopName = text(etShopName);
        record.remarks = text(etRemarks);

        if (TextUtils.isEmpty(record.platformName)) {
            Toast.makeText(this, "平台名称不能为空", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(record.platformType)) {
            Toast.makeText(this, "下单平台不能为空", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(record.name)) {
            Toast.makeText(this, "下单买号不能为空", Toast.LENGTH_SHORT).show();
            return;
        }

        // 原版 id > 0 走 saveOrUpdate，否则 save；成功后统一 Toast「保存成功」并 finish
        BookStore.get().save(record);
        Toast.makeText(this, "保存成功", Toast.LENGTH_SHORT).show();
        setResult(RESULT_OK);
        finish();
    }

    /** 原版 tg.a#D(String)：空串当 0，非法数字忽略（保留原值） */
    private double parseDouble(String value) {
        if (TextUtils.isEmpty(value)) {
            return 0;
        }
        try {
            return Double.parseDouble(value);
        } catch (Exception e) {
            return 0;
        }
    }

    private String text(EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private Date toDate(String date) {
        try {
            return storeFormat.parse(date);
        } catch (Exception e) {
            return new Date();
        }
    }

    private void setCalendarFromDate(String date) {
        Date d = date == null ? new Date() : toDate(date);
        calendar.setTime(d);
    }
}
