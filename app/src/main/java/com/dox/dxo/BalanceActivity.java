package com.dox.dxo;

import android.app.ProgressDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.PriorityQueue;

/**
 * 平台余额页，对应原版 com.xiao.jun.ui.main.tasks.balance.BalanceEnquiryActivity。
 *
 * 原版是 MVVM + databinding：
 *   Llh/a  = RecyclerView 适配器
 *   Lmh/a  = 整页的 ViewModel（汇总、全选、两个批量按钮）
 *   Lmh/b  = 每一行的 ViewModel（按钮文字/是否可点、余额文本）
 * 这里用普通 Adapter + 字段把这三者的行为照搬，不引入 databinding。
 *
 * 与原版一致的几个关键点：
 *   · 顶部汇总只累加「余额 > 0」的账号（原版 Y0）
 *   · 全选框的文字由「上一次是不是全选」决定，为 true 时显示「反选」
 *   · 「批量查询」永远可见；「批量提现」只有 showWithdrawal == "show" 时才显示
 *     （本项目没有这个服务器配置，所以批量提现恒为 GONE，与原版实测截图一致）
 *   · 单行查询完成后按钮变「已查询」并置灰，余额小于 0 一律显示 0.0
 */
public class BalanceActivity extends AppCompatActivity implements BalanceAdapter.Listener {

    private static final String TAG = "BalanceActivity";

    /** 原版 Lmh/a#o / #p */
    private static final String TEXT_CHECK_ALL = "全选";
    private static final String TEXT_INVERT = "反选";

    private BalanceAdapter adapter;
    private RecyclerView list;
    private android.widget.TextView totalView;
    private MaterialCheckBox checkAll;
    private MaterialButton batchWithdraw;
    private MaterialButton batchQuery;

    /** 原版 Lmh/a#n：全选框上一次是不是「全选」状态 */
    private boolean allSelected;
    /** 原版 Lmh/a#k：批量查询按钮是否可点，构造时就是 true */
    private boolean batchEnabled = true;

    /** 原版 C：待处理队列（按入队序号执行） */
    private final PriorityQueue<BatchEntry> queue = new PriorityQueue<>();
    /** 原版 B：已经进过队列的 key，用来去重 */
    private final List<String> processedKeys = new ArrayList<>();
    /** 原版 A：批量执行线程 */
    private Thread batchThread;

    private ProgressDialog progressDialog;
    private final Handler handler = new Handler(Looper.getMainLooper());

    /** 原版 Activity$a：队列元素，按入队序号比较 */
    private static final class BatchEntry implements Comparable<BatchEntry> {
        final int seq;
        final BalanceItem item;
        /** 原版 i4/b：BALANCE 或 WITHDRAWAL */
        final boolean withdraw;

        BatchEntry(int seq, BalanceItem item, boolean withdraw) {
            this.seq = seq;
            this.item = item;
            this.withdraw = withdraw;
        }

        @Override
        public int compareTo(BatchEntry other) {
            return Integer.compare(seq, other.seq);
        }
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_balance_query);

        list = findViewById(R.id.balance_list);
        totalView = findViewById(R.id.tv_total);
        checkAll = findViewById(R.id.check_all);
        batchWithdraw = findViewById(R.id.btn_batch_withdraw);
        batchQuery = findViewById(R.id.btn_batch_query);

        // 原版这一页**不调** setSupportActionBar，返回图标是自己挂点击的
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        // 数据源：原版 service#p() 返回任务列表，每一项就是一个已登录过的账号
        List<BalanceItem> data = new ArrayList<>();
        for (TaskItem task : TaskStore.get()) {
            data.add(new BalanceItem(task));
        }

        adapter = new BalanceAdapter(data, this);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        // 原版 Llh/a#s0()：new LinearLayoutManager + setSmoothScrollbarEnabled(true)
        layoutManager.setSmoothScrollbarEnabled(true);
        list.setLayoutManager(layoutManager);
        list.setAdapter(adapter);

        // 原版 check_all：勾选变化 → ViewModel.B(checked)
        checkAll.setOnCheckedChangeListener((buttonView, isChecked) -> toggleAll(isChecked));

        batchQuery.setEnabled(batchEnabled);
        batchQuery.setOnClickListener(v -> batchRun(false));
        batchWithdraw.setOnClickListener(v -> batchRun(true));

        // 原版 executeBindings：batchQuery 可见性 = !x()，batchStop(提现) 可见性 = x()
        boolean showWithdrawal = isShowWithdrawal();
        batchQuery.setVisibility(showWithdrawal ? View.GONE : View.VISIBLE);
        batchWithdraw.setVisibility(showWithdrawal ? View.VISIBLE : View.GONE);
        batchWithdraw.setEnabled(batchEnabled);

        // 初始状态：全部未勾选，按钮文字「全选」
        allSelected = false;
        checkAll.setText(allSelected ? TEXT_INVERT : TEXT_CHECK_ALL);
        sum();
    }

    /** 原版 Lmh/a#x()：读 SharedPreferences 的 showWithdrawal 是否等于 "show" */
    private boolean isShowWithdrawal() {
        String value = getApplicationContext()
                .getSharedPreferences("app_private", Context.MODE_PRIVATE)
                .getString("showWithdrawal", "");
        return value != null && "show".equalsIgnoreCase(value);
    }

    /** 原版 Y0(List)：清空汇总，只累加余额 > 0 的项，再把结果推给顶部文字 */
    private void sum() {
        double total = 0;
        for (BalanceItem item : adapter.getItems()) {
            if (item.getBalance() > 0) {
                total += item.getBalance();
            }
        }
        totalView.setText(String.format(Locale.CHINA, "当前总余额：%.2f元", total));
    }

    /**
     * 原版 Lmh/a#B(Z)：
     *   n = 传入值
     *   n == true  → 全部勾上
     *   n == false → 逐项取反（真正语义是「反选」）
     * 然后 notifyDataSetChanged()，文字在「全选」「反选」之间切换。
     */
    private void toggleAll(boolean selectAll) {
        try {
            allSelected = selectAll;
            List<BalanceItem> items = adapter.getItems();
            if (!items.isEmpty()) {
                for (BalanceItem item : items) {
                    if (selectAll) {
                        item.setChecked(true);
                    } else {
                        item.setChecked(!item.isChecked());
                    }
                }
                adapter.refreshAll();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        // 原版：勾选框本身的 checked 跟 n 同步，文字由 n 决定
        checkAll.setChecked(allSelected);
        checkAll.setText(allSelected ? TEXT_INVERT : TEXT_CHECK_ALL);
    }

    // ------------------------------------------------------------------
    // 单行查询，对应原版 m1 / e1
    // ------------------------------------------------------------------

    @Override
    public void onQueryRow(final BalanceItem item) {
        // 原版：状态是 RUN 或 SUCCESS 直接返回
        if (item.getState() == TaskItem.STATE_RUN || item.getState() == TaskItem.STATE_SUCCESS) {
            return;
        }
        try {
            item.setState(TaskItem.STATE_RUN);
            notifyRow(item);

            // 原版这里是 TaskConfig#queryBalance 真的去平台查一次，本项目模拟 600ms 后返回
            handler.postDelayed(() -> {
                try {
                    item.setBalance(mockBalance(item));
                    // 原版 e1：id > 0 且 balance > 0 才计入汇总并打日志
                    if (item.getBalance() > 0) {
                        android.util.Log.i(TAG, String.format(Locale.CHINA,
                                "【%s】余额：%s", item.platform, String.valueOf(item.getBalance())));
                        sum();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    // 原版 finally：stop() + setState(STOP) + 刷新这一行
                    item.setState(TaskItem.STATE_STOP);
                    notifyRow(item);
                    batchQuery.setEnabled(batchEnabled);
                    // 余额写回了 TaskItem，原版 update 回 TaskConfig 表，这里同步落盘
                    TaskStore.save();
                }
            }, 600);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onCheckChanged(BalanceItem item, boolean checked) {
        // 原版 mh/b#x(Z) 只是把勾选写回 TaskConfig，不刷新整表
        item.setChecked(checked);
    }

    private void notifyRow(BalanceItem item) {
        int index = adapter.getItems().indexOf(item);
        if (index >= 0) {
            adapter.notifyItemChanged(index);
        }
    }

    /**
     * 本项目没有真实平台接口，用固定的算式造一个余额，保证：
     *   · 同一个账号每次查到的值一样（原版查的是服务器上的真实余额）
     *   · 都是正数，能被计入顶部汇总
     */
    private double mockBalance(BalanceItem item) {
        int index = adapter.getItems().indexOf(item);
        return 8.88 * (index + 1);
    }

    // ------------------------------------------------------------------
    // 批量（查询 / 提现），对应原版 k / J / g1 / o1 / l1 / j1
    // ------------------------------------------------------------------

    /**
     * 原版点「批量查询」走 mh/a#y → a#k(mh/a, list, BALANCE) → n1 起线程 → g1；
     * 点「批量提现」走 mh/a#z → a#J(mh/a, list, WITHDRAWAL)：
     *   先建「执行结果」对话框，再 n1 起线程跑 g1。
     */
    private void batchRun(boolean withdraw) {
        if (withdraw) {
            showResultDialog(withdraw);
        } else {
            startBatch(withdraw, null);
        }
    }

    /**
     * 原版 J(...)：建一个带多行只读输入框的「执行结果」对话框，
     * 「复制」把内容写进剪贴板并提示「已复制」，「关闭」什么都不做。
     * 对话框先不 show，等批量跑完收到「☆执行完毕☆」才显示。
     */
    private void showResultDialog(final boolean withdraw) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("执行结果");

        final AppCompatEditText editText = new AppCompatEditText(this);
        editText.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        editText.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        editText.setEnabled(false);
        editText.setTextAlignment(View.TEXT_ALIGNMENT_TEXT_START);
        builder.setView(editText);

        builder.setNegativeButton("复制", (dialog, which) -> {
            ClipboardManager cm = (ClipboardManager) getApplicationContext()
                    .getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("result", editText.getText().toString()));
            }
            Toast.makeText(getApplicationContext(), "已复制", Toast.LENGTH_SHORT).show();
        });
        builder.setPositiveButton("关闭", (dialog, which) -> {
            // 原版 k1/b1：空实现
        });

        final AlertDialog dialog = builder.create();
        final StringBuilder result = new StringBuilder();
        startBatch(withdraw, new BatchCollector() {
            @Override
            public void onMessage(String msg) {
                if (msg == null) {
                    return;
                }
                if (msg.equalsIgnoreCase("☆执行完毕☆")) {
                    // 原版：runOnUiThread 里把内容塞进输入框再 show
                    runOnUiThread(() -> {
                        if (TextUtils.isEmpty(result)) {
                            result.append("");
                        }
                        editText.setText(result);
                        dialog.setCancelable(false);
                        dialog.setCanceledOnTouchOutside(false);
                        dialog.show();
                    });
                } else {
                    result.append(msg).append("\n");
                }
            }

            @Override
            public void onFinish(String msg) {
                // 原版 l1 里收到的「已取消」后对话框不弹，只记一笔
                android.util.Log.i(TAG, String.valueOf(msg));
            }
        });
    }

    /** 结果回调，对应原版 Ll4/b<String> */
    private interface BatchCollector {
        void onMessage(String msg);

        void onFinish(String msg);
    }

    /**
     * 原版 g1(List, i4/b, Ll4/b)：
     *   1. 先把列表里状态不是 STOP 的任务全部 stop()
     *   2. 收集 isQuerySelection() 为 true 的项，空就直接返回
     *   3. 逐条建执行器、包成 Activity$a、按 id 去重入队
     *   4. 最后 o1() 弹进度框并起线程消费
     */
    private void startBatch(final boolean withdraw, final BatchCollector collector) {
        try {
            List<BalanceItem> selected = new ArrayList<>();
            for (BalanceItem item : adapter.getItems()) {
                if (item.getState() != TaskItem.STATE_STOP) {
                    item.setState(TaskItem.STATE_STOP);
                }
                if (item.isChecked()) {
                    selected.add(item);
                }
            }
            if (selected.isEmpty()) {
                return;
            }

            for (BalanceItem item : selected) {
                // 原版：状态是 RUN 的跳过
                if (item.getState() == TaskItem.STATE_RUN) {
                    continue;
                }
                if (processedKeys.contains(item.key())) {
                    continue;
                }
                queue.add(new BatchEntry(queue.size(), item, withdraw));
                processedKeys.add(item.key());
            }

            synchronized (this) {
                if (queue.isEmpty() || queue.size() <= 0) {
                    return;
                }
                runOnUiThread(() -> showProgress(queue.size()));
                batchThread = new Thread(() -> drainQueue(withdraw, collector), "balance-batch");
                batchThread.start();
            }
        } catch (Exception e) {
            e.printStackTrace();
            processedKeys.clear();
        }
    }

    /** 原版 l1()：进度框「正在批量启动，共N个任务...」，带一个「取消」按钮 */
    private void showProgress(int count) {
        try {
            dismissProgress();
            progressDialog = new ProgressDialog(this);
            progressDialog.setCancelable(false);
            progressDialog.setMessage("正在批量启动，共" + count + "个任务...");
            progressDialog.setButton(DialogInterface.BUTTON_NEGATIVE, "取消",
                    (dialog, which) -> {
                        // 原版 k1：中断执行线程 + 日志「已取消」
                        if (batchThread != null) {
                            batchThread.interrupt();
                        }
                        android.util.Log.i(TAG, "已取消");
                    });
            progressDialog.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void dismissProgress() {
        try {
            if (progressDialog != null && progressDialog.isShowing()) {
                progressDialog.dismiss();
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * 原版 j1()：循环消费队列
     *   · 队列非空、线程没被打断才继续
     *   · 状态已是 RUN 的跳过
     *   · 先刷新进度文案「平台-账号\n剩余未处理任务：N个」，再把状态置 RUN
     *   · message 非空就用 message，否则拼「平台-账号 查询中/提现中」
     *   · 异常时给「平台,账号状态：失败」/「平台,账号 状态：异常错误」
     * 队列空了以后清空去重表、刷新列表、关进度框，并回调「☆执行完毕☆」
     */
    private void drainQueue(boolean withdraw, BatchCollector collector) {
        try {
            while (!queue.isEmpty() && queue.size() > 0
                    && !Thread.currentThread().isInterrupted()) {
                BatchEntry entry = queue.poll();
                if (entry == null) {
                    continue;
                }
                final BalanceItem item = entry.item;
                if (item.getState() == TaskItem.STATE_RUN) {
                    continue;
                }

                final int remaining = queue.size() + 1;
                runOnUiThread(() -> {
                    if (progressDialog != null && progressDialog.isShowing()) {
                        progressDialog.setMessage(item.platform + "-" + item.username
                                + "\n剩余未处理任务：" + remaining + "个");
                    }
                });

                item.setState(TaskItem.STATE_RUN);
                notifyRowAsync(item);

                String text;
                try {
                    // 模拟一次查询/提现，原版是阻塞式等平台返回
                    Thread.sleep(500);
                    if (withdraw) {
                        text = item.platform + "-" + item.username + "提现中";
                    } else {
                        item.setBalance(mockBalance(item));
                        text = item.platform + "-" + item.username + "查询中";
                    }
                } catch (InterruptedException e) {
                    // 原版 catch_fd 分支：printStackTrace → 释放执行器 → TaskConfig#stop() 复位成 STOP
                    e.printStackTrace();
                    item.setState(TaskItem.STATE_STOP);
                    notifyRowAsync(item);
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    e.printStackTrace();
                    text = item.platform + "," + item.username + "状态：失败";
                }

                if (collector != null) {
                    collector.onMessage(text);
                }

                item.setState(TaskItem.STATE_STOP);
                notifyRowAsync(item);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            // 原版 finally：清 B / C，刷新列表、关进度框，再回调「☆执行完毕☆」
            processedKeys.clear();
            queue.clear();
            runOnUiThread(() -> {
                adapter.refreshAll();
                sum();
                dismissProgress();
                // 余额 / 状态改完，原版 update 回 TaskConfig 表，这里同步落盘
                TaskStore.save();
            });
            String done = "☆执行完毕☆";
            if (collector != null) {
                collector.onMessage(done);
            }
            android.util.Log.i(TAG, "已强制终止程序");
        }
    }

    /** 后台线程改完数据后回主线程刷新某一行 */
    private void notifyRowAsync(final BalanceItem item) {
        runOnUiThread(() -> notifyRow(item));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (batchThread != null) {
                batchThread.interrupt();
            }
            processedKeys.clear();
            queue.clear();
            handler.removeCallbacksAndMessages(null);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
