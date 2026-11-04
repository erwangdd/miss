package com.dox.dxo;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dox.dxo.miss.ExecError;
import com.dox.dxo.miss.ExecSuccess;
import com.dox.dxo.miss.TaskExecutorBase;
import com.dox.dxo.miss.TaskExecutorFactory;
import com.google.android.material.checkbox.MaterialCheckBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 任务页：顶部工具按钮、5 个快捷入口、任务列表、底部全选 / 批量开始停止。
 * 目前勾选和按钮都只在本地演示。
 */
public class TaskFragment extends Fragment {

    /** 原版备份/还原走服务器，肉眼能看到进度框；本地没有网络耗时，用这个延时还原观感 */
    private static final long NETWORK_DELAY_MS = 900L;
    /** 原版 Lbi/q0 的日志缓存上限（构造时传入的 d = 0x1e），超过就先踢掉最老的一行 */
    private static final int LOG_CACHE_MAX = 30;

    private TaskAdapter adapter;
    private RecyclerView list;
    private MaterialCheckBox checkAll;
    /** 原版 ih/r#g：全选按钮上的文字，默认「全选」，点一次变「反选」 */
    private String checkAllText = "全选";
    /** 原版 ih/q#l0：已在批量队列里的任务 id，防止重复入队 */
    private final List<String> queuedIds = new ArrayList<>();
    /** 原版 ih/q#m0：批量开始的等待队列（按入队顺序执行的 PriorityQueue） */
    private final java.util.PriorityQueue<BatchTask> batchQueue = new java.util.PriorityQueue<>();
    /** 原版 ih/q#n0：消费队列的线程 */
    private Thread batchThread;
    /** 每个任务一个执行器实例（key = 平台名|账号），对应原版 service 里那张 TaskConfig→执行器 的表 */
    private final java.util.Map<String, TaskExecutorBase> executors = new java.util.HashMap<>();
    /** 每个任务一个执行线程，对应 rx 的 disposable；停止时 interrupt 它 */
    private final java.util.Map<String, Thread> execThreads = new java.util.HashMap<>();
    /** 原版 ih/q->o0：上次搜索命中的位置，搜索时从这里往后找 */
    private int lastSearchIndex;
    /** 原版 ih/r#h：快捷按钮栏是否展开，默认 true */
    private boolean extendShown = true;
    private View extendView;
    private android.widget.ImageView btnExtShowTools;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_task, container, false);

        list = root.findViewById(R.id.task_list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new TaskAdapter(buildTasks(), this::updateCheckAll);
        // 整行点击 → 任务菜单，对应原版 Lf4/g$a#onClick → Lih/q#m3(TaskConfig)
        adapter.setOnItemClickListener(this::showTaskMenu);
        list.setAdapter(adapter);

        // 全选 / 反选：原版 binding_13 只挂了 OnClickListener（executeBindings 里只 setText，
        // 从来不给它 setChecked），点一次在「全选」「反选」之间换文字
        checkAll = root.findViewById(R.id.check_all);
        checkAll.setText(checkAllText);
        checkAll.setOnClickListener(v -> toggleAll());

        // 云上传：原版右上左边第一个图标 → ih/r#J → ih/q#p()
        //   g4/b#a() 为 false（未开通会员）时才弹窗，本项目直接弹
        root.findViewById(R.id.btn_upload).setOnClickListener(v -> showBackupTipDialog());
        // 云下载：原版 ih/r#B → ih/q#g()
        root.findViewById(R.id.btn_download).setOnClickListener(v -> showRestoreTipDialog());
        // 任务排序：原版右上第一个图标 → ih/r#D → ih/q#i()
        // 调 f4/g#F0(true) 排序，然后 Toast「手动排序成功」
        root.findViewById(R.id.btn_sort).setOnClickListener(v -> {
            adapter.sortByTitle();
            Toast.makeText(getContext(), "手动排序成功", Toast.LENGTH_SHORT).show();
        });
        // 全屏：原版右上第二个图标 → ih/r#C，展开/收起第二行快捷按钮
        extendView = root.findViewById(R.id.ly_extend_view);
        btnExtShowTools = root.findViewById(R.id.btn_fullscreen);
        // 原版 ih/q#S2：建页时先从 SharedPreferences 读回展开状态
        extendShown = MenuExtStore.isExtendShown(requireContext());
        refreshExtendView();
        btnExtShowTools.setOnClickListener(v -> toggleExtendView());
        // 搜索任务：原版 ih/q#x() 的弹窗
        root.findViewById(R.id.btn_search_task).setOnClickListener(v -> showSearchAccountDialog());
        // 版本提示条：原版默认 gone，只有 ih/q#i3 拿到 UpdateVersionBean 后
        // 调 ih/r#v() 置 j=true 才可见；本项目没有版本检查接口，保持隐藏
        root.findViewById(R.id.tv_update_tip).setVisibility(View.GONE);
        // 批量停止：原版 binding_14 → Impl10 → ih/r#z → ih/q#w()
        root.findViewById(R.id.btn_stop_all).setOnClickListener(v -> batchStop());
        // 批量开始：原版 binding_15 → Impl4 → ih/r#x → ih/q#a()
        root.findViewById(R.id.btn_start_all).setOnClickListener(v -> batchStart());

        // 今日接单 → 接单记录页
        root.findViewById(R.id.btn_today_order).setOnClickListener(v ->
                startActivity(new android.content.Intent(requireContext(), TodayRecordActivity.class)));

        // 平台余额 → 余额查询页
        root.findViewById(R.id.btn_balance).setOnClickListener(v ->
                startActivity(new android.content.Intent(requireContext(), BalanceActivity.class)));

        // 记账簿 → 记账簿页
        root.findViewById(R.id.btn_book).setOnClickListener(v ->
                startActivity(new android.content.Intent(requireContext(), BookActivity.class)));

        // 问题反馈 → 反馈问题页
        root.findViewById(R.id.btn_feedback).setOnClickListener(v ->
                startActivity(new android.content.Intent(requireContext(), FeedbackActivity.class)));

        // 防掉后台 → 原版 ih/q#k() 打开 TutorialListActivity（教程列表页，属于死代码不复刻）
        // 这里改成提示当前常驻服务状态，让用户知道后台保活是开着的
        root.findViewById(R.id.btn_keep_alive).setOnClickListener(v ->
                Toast.makeText(getContext(),
                        isForegroundServiceRunning()
                                ? "后台保活已开启，请不要清理内存，否则会退出"
                                : "后台保活未开启",
                        Toast.LENGTH_SHORT).show());

        updateCheckAll();
        return root;
    }

    /**
     * 原版 ih/q#h1()（onResume）：若「自动排序」开关打开，就重新排一次序。
     * 原版条件是 isAdded() && ForegroundService 非空；这里只要 adapter 还在就排。
     */
    @Override
    public void onResume() {
        super.onResume();
        // 从配置页返回时，首页新建的任务已经写进 TaskStore，列表要重刷一次才看得到
        if (adapter != null) {
            if (SysConfigStore.isAutoSortStateEnabled(requireContext())) {
                adapter.sortByTitle();
            } else {
                adapter.notifyDataSetChanged();
            }
        }
    }

    /**
     * 原版 ih/q 建页时从 LitePal 的 TaskConfig 表里取全部任务。
     * 本项目用 TaskStore 这个内存单例代替数据库，所以首页新建的任务能直接出现在这里。
     */
    private List<TaskItem> buildTasks() {
        return TaskStore.get();
    }

    /**
     * 搜索账号弹窗，对应原版 ih/q#x()：
     * 标题「查找账号（位置改变后请重新打开）」，一个输入框，
     * 左边「关闭」、右边「搜索」，点「搜索」不关闭弹窗（原版覆盖了 positive 按钮的点击事件）。
     */
    private void showSearchAccountDialog() {
        lastSearchIndex = 0;

        AppCompatEditText input = new AppCompatEditText(requireContext());
        input.setHint("请输入要查找的账号");
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            input.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        }
        input.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        // 原版 ih/q$c：输入内容一变，就从第 0 条重新找
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                lastSearchIndex = 0;
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("查找账号（位置改变后请重新打开）")
                .setView(input)
                .setPositiveButton("搜索", null)
                .setNeutralButton("关闭", null)
                .create();
        dialog.show();

        // 原版 b.e(-1).setOnClickListener(...)：覆盖「搜索」的默认关闭行为
        if (dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> searchAccount(input.getText().toString()));
        }
    }

    /**
     * 对应原版 ih/q#Z2：从上次命中的位置 o0 往后找，
     * 每项按「账号_备注」拼串做 contains 匹配；命中后只在 i > o0 时更新 o0，
     * 然后一律跳出循环，最后滚动到 o0（原版就是这么写的，没命中也会滚回顶部）。
     */
    private void searchAccount(String keyword) {
        try {
            if (adapter == null || adapter.getItemCount() <= 0) {
                return;
            }
            int index = lastSearchIndex;
            while (index < adapter.getItemCount()) {
                TaskItem item = adapter.getItem(index);
                if (item != null) {
                    String candidate = String.format(Locale.US, "%s_%s", item.account, item.remarks);
                    if (candidate.contains(keyword)) {
                        if (index > lastSearchIndex) {
                            lastSearchIndex = index;
                        }
                        break;
                    }
                }
                index++;
            }
            scrollToPosition(lastSearchIndex);
        } catch (Exception e) {
            Toast.makeText(getContext(), "位置以改变，请重新打开搜索对话框", Toast.LENGTH_SHORT).show();
        }
    }

    /** 对应原版 ih/q#k3(int)：LinearLayoutManager 用带偏移的滚动，其它用普通滚动 */
    private void scrollToPosition(int position) {
        if (list == null || position == -1) {
            return;
        }
        RecyclerView.LayoutManager manager = list.getLayoutManager();
        if (manager instanceof LinearLayoutManager) {
            ((LinearLayoutManager) manager).scrollToPositionWithOffset(position, 0);
        } else if (manager != null) {
            manager.scrollToPosition(position);
        }
    }

    /**
     * 对应原版 ih/r#C(View)：点击「全屏」按钮只做三件事
     *   1. 翻转 ih/r#h（这里用 extendShown 代替）
     *   2. 调 ih/r$a#e(ih/r) → ih/q#e → 按状态换 btnExtShowTools 的图标
     *   3. 调 ih/r#j() → 通知数据绑定刷新，让 ly_extend_view 按状态 setVisibility
     * 最后把新状态持久化到 menu_ext_view（"1" / "0"）。
     * 原版这里没有 Toast，也不跳转任何页面。
     */
    private void toggleExtendView() {
        extendShown = !extendShown;
        refreshExtendView();
        MenuExtStore.setExtendShown(requireContext(), extendShown);
    }

    /**
     * 对应原版 ih/q#e(Lih/r;) + executeBindings 里那段可见性计算：
     *   h == true  → 图标 r/i/c3（0x7f070089，向外箭头），ly_extend_view 可见
     *   h == false → 图标 r/i/c4（0x7f07008a，向内箭头），ly_extend_view 隐藏
     */
    private void refreshExtendView() {
        if (extendView != null) {
            extendView.setVisibility(extendShown ? View.VISIBLE : View.GONE);
        }
        if (btnExtShowTools != null) {
            btnExtShowTools.setImageResource(extendShown
                    ? R.drawable.ic_fullscreen
                    : R.drawable.ic_fullscreen_off);
        }
    }

    /** 勾选变化后刷新「全选」状态（原版没有勾选态联动，这里只做列表刷新） */
    private void updateCheckAll() {
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
        // 原版 Ljh/a#u 勾选后会把 checked 写回数据库，这里同步落盘
        TaskStore.save();
    }

    // ------------------------------------------------------------------
    // 全选 / 反选、批量开始、批量停止，对应原版 ih/q#o / #a / #w
    // ------------------------------------------------------------------

    /**
     * 对应原版 ih/q#o(Lih/r)：
     *   当前按钮文字 contains「全选」→ 全部勾上；否则每项取反
     *   勾上的 id 收进 ids，LitePal 先全部置 false 再按 id 置 true
     *   最后按钮文字在「全选」/「反选」之间切换
     * 注意原版这里**不取消已运行的任务**，只改勾选状态。
     */
    private void toggleAll() {
        try {
            if (adapter == null) {
                return;
            }
            boolean selectAll = checkAllText.contains("全选");
            List<TaskItem> all = adapter.getItems();
            for (TaskItem item : all) {
                item.checked = selectAll || !item.checked;
            }
            adapter.notifyDataSetChanged();
            // 原版 ih/r#L(String)：换文字并刷新绑定
            checkAllText = selectAll ? "反选" : "全选";
            checkAll.setText(checkAllText);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 对应原版 ih/q#a()（批量开始）：
     *   遍历任务列表，只处理「已勾选 且 状态不是 RUN」的项
     *   建执行器 → 设置是否连续接单 → 挂日志回调 → 包成 BatchTask 入队
     *   已经在本轮队列里的（靠 id 判重）直接跳过
     *   最后 j3()：队列非空就开线程消费
     */
    private void batchStart() {
        if (adapter == null || adapter.getItemCount() <= 0) {
            return;
        }
        try {
            List<TaskItem> all = adapter.getItems();
            for (TaskItem item : all) {
                if (!item.checked || item.state == TaskItem.STATE_RUN) {
                    continue;
                }
                if (queuedIds.contains(item.key())) {
                    continue;
                }
                // 原版 g4/nc#L5 建执行器失败（平台不可用等）就跳过这一条
                if (item.title == null || item.title.length() == 0) {
                    continue;
                }
                // 原版 a() 里只做「建执行器 + 挂回调 + 入队」，不改 message、不改 state；
                // 真正置 RUN 是在 g3() 里调用 TaskConfig#run() 的那一刻
                batchQueue.add(new BatchTask(item, batchQueue.size()));
                queuedIds.add(item.key());
            }
            consumeQueue();
        } catch (Exception e) {
            e.printStackTrace();
            queuedIds.clear();
        } finally {
            // 原版 finally 里调 j3()
            consumeQueue();
        }
    }

    /**
     * 对应原版 ih/q#w()（批量停止）：
     *   清空队列 → 中断消费线程 → 遍历列表，把「已勾选 且 状态是 RUN / ERROR」的任务 stop()
     *   stop() = release(STOP)：清 successDate、断开观察者、状态置 STOP
     * 异常只打日志，最后统一刷新一次列表（原版 service#h.E0()，即按自动排序开关重排）。
     */
    private void batchStop() {
        try {
            batchQueue.clear();
            if (batchThread != null) {
                batchThread.interrupt();
                batchThread = null;
            }
            if (adapter != null) {
                for (TaskItem item : adapter.getItems()) {
                    if (!item.checked) {
                        continue;
                    }
                    if (item.state == TaskItem.STATE_RUN || item.state == TaskItem.STATE_ERROR) {
                        // 原版 BaseTaskConfig#stop() → release(STOP)
                        releaseStop(item);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            queuedIds.clear();
            // 原版 finally 里调用 service#h.E0()：「自动排序」开着就重排并刷新。
            // 这里必须走 sortOrRefresh 而不是裸 notifyDataSetChanged：
            // releaseStop 刚把 state 改回 STOP，只有 sortOrRefresh 会把这份状态写盘，
            // 否则磁盘里仍是 state:1(RUN)，重启后这些任务会被当成「运行中」而无法再开始。
            sortOrRefresh();
        }
    }

    /** 对应原版 ih/q#j3()：队列非空且没有在跑的线程时，起一个线程消费 */
    private void consumeQueue() {
        if (batchQueue.isEmpty()) {
            return;
        }
        if (batchThread != null && batchThread.isAlive()) {
            return;
        }
        batchThread = new Thread(this::drainQueue, "batch-task");
        batchThread.start();
    }

    /**
     * 对应原版 ih/q#g3()：循环 poll 队列
     *   - 状态已是 RUN 的跳过
     *   - 没有 observable（没在跑）→ 置 EXECUTE → run() 真正开始
     *   - 原版这里会 sleep 500ms 给任务一点启动时间，本项目没有真实网络，省掉
     * 注意原版 run() 只把 state 置 RUN，message / successDate 一律不动，
     * 所以批量开始也不会出现「准备开始」「开始接单」这类中间文案。
     * 结束 / 异常 / 中断都清 queuedIds，最后按「自动排序」开关刷新列表。
     */
    private void drainQueue() {
        try {
            while (!batchQueue.isEmpty() && !Thread.currentThread().isInterrupted()) {
                BatchTask task = batchQueue.poll();
                if (task == null) {
                    break;
                }
                final TaskItem item = task.item;
                if (item.state == TaskItem.STATE_RUN) {
                    continue;
                }
                runOnUi(() -> runTask(item));
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (Thread.currentThread().isInterrupted()) {
                // 原版 ih/q#g3 的 catch InterruptedException 分支：
                // currentThread().interrupt() + 日志「批量停止迭代器异常：%s」
                android.util.Log.i("TaskFragment", "批量停止迭代器异常：" + Thread.currentThread());
            }
            queuedIds.clear();
            runOnUi(() -> {
                if (adapter != null) {
                    if (SysConfigStore.isAutoSortStateEnabled(requireContext())) {
                        adapter.sortByTitle();
                    } else {
                        adapter.notifyDataSetChanged();
                    }
                }
            });
        }
    }

    /** 后台线程改数据后回主线程刷新，对应原版各种 runOnUiThread */
    private void runOnUi(Runnable action) {
        if (list != null) {
            list.post(action);
        }
    }

    // ------------------------------------------------------------------
    // 任务项弹出菜单，对应原版 Lih/q#m3(TaskConfig) + Lyg/r 的 9 个菜单项
    // ------------------------------------------------------------------

    /** 对应原版 Lih/q#m3(TaskConfig)：给当前行弹出菜单 */
    private void showTaskMenu(TaskItem item, View anchor) {
        if (item == null || getActivity() == null) {
            return;
        }
        TaskMenuPopup.show(getActivity(), item, new TaskMenuPopup.Listener() {
            @Override
            public void onStart(TaskItem target, android.widget.PopupWindow popup) {
                startTask(target, popup);
            }

            @Override
            public void onStop(TaskItem target, android.widget.PopupWindow popup) {
                stopTask(target, popup);
            }

            @Override
            public void onEdit(TaskItem target, android.widget.PopupWindow popup) {
                popup.dismiss();
                // 原版 Lyg/r#L：Intent 带任务 id 跳 TaskConfigActivity
                if (getActivity() != null) {
                    List<TaskItem> all = adapter == null ? null : adapter.getItems();
                    TaskConfigActivity.start(getActivity(), target, all);
                }
            }

            @Override
            public void onDelete(TaskItem target, android.widget.PopupWindow popup) {
                popup.dismiss();
                confirmDelete(target);
            }

            @Override
            public void onShowLog(TaskItem target, android.widget.PopupWindow popup) {
                popup.dismiss();
                // 原版 Lyg/r#F：标题 "%s_%s"、日志行、FLAG_ACTIVITY_NEW_TASK
                if (getActivity() != null) {
                    LoggerActivity.start(getActivity(),
                            String.format("%s_%s", target.title, target.account), target.logs);
                }
            }

            @Override
            public void onRename(TaskItem target, android.widget.PopupWindow popup) {
                popup.dismiss();
                showRenameDialog(target);
            }

            @Override
            public void onSyncConfig(TaskItem target, android.widget.PopupWindow popup) {
                popup.dismiss();
                confirmSyncConfig(target);
            }

            @Override
            public void onOpenPlatform(TaskItem target, android.widget.PopupWindow popup) {
                popup.dismiss();
                openPlatform(target);
            }
        });
    }

    /**
     * 对应原版 Lyg/r#I（开始任务）：
     *   state == RUN 时什么都不做（仍然 dismiss）
     *   执行器为 null → Toast「请更新到最新版或重试几次」+ dismiss
     *   否则 EXECUTE 后调 TaskConfig#run()：
     *     run() 里只做三件事 —— 清日志缓存、记下 taskAdapter、把 state 置 RUN。
     *     **它不碰 message，也不碰 successDate**，列表第二行还是上一次留下的文字。
     *   之后执行器在后台跑，结果通过观察者 Lm4/b 回写（见 applyExecutor）。
     */
    private void startTask(TaskItem item, android.widget.PopupWindow popup) {
        try {
            if (item.state != TaskItem.STATE_RUN) {
                runTask(item);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            popup.dismiss();
        }
    }

    /**
     * 对应原版 Lyg/r#J（停止任务）：
     *   只有 RUN / ERROR 才 stop()，其他状态直接 dismiss
     *   stop() = release(STOP)：先清 successDate，再给观察者喂 onComplete() +
     *   onError(InterruptedException) —— 这一步才会把 message 改成「已停止」。
     *   注意：ERROR 已经 in-error 之后 disposable 已被 dispose，
     *   release 里不再走 onError，message 保持上一次的错误文案。
     *
     * 无论 message 是什么，STOP 状态下列表第二行是 GONE（见 TaskAdapter），
     * 所以界面上看到的就是「整行回白底、第二行消失」。
     */
    private void stopTask(TaskItem item, android.widget.PopupWindow popup) {
        try {
            if (item.state == TaskItem.STATE_RUN || item.state == TaskItem.STATE_ERROR) {
                releaseStop(item);
                sortOrRefresh();
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            popup.dismiss();
        }
    }

    /**
     * 对应原版 TaskConfig#run(K1.a, H4.i)：只置 RUN，message / successDate 都不动。
     * 置完 RUN 就交给执行器，这里用 runExecutor() 模拟执行器回调。
     */
    private void runTask(TaskItem item) {
        if (item == null || item.state == TaskItem.STATE_RUN) {
            return;
        }
        // 对应 ForegroundService#s(TaskConfig) 返回 false 的分支：会员到期直接落 ERROR，不建执行器
        if (MembershipStore.isExpired()) {
            addLog(item, MembershipStore.EXPIRED_MESSAGE);
            item.state = TaskItem.STATE_ERROR;
            item.message = MembershipStore.EXPIRED_MESSAGE;
            sortOrRefresh();
            return;
        }
        // 顺序照原版 Lyg/r#I：先 g4/oc#M5 建执行器，拿到实例之后才调 TaskConfig#run()。
        // 执行器为 null（本项目只实现了欢乐豆）时只 Toast，不置 RUN —— 否则会留下
        // 一个没有任何线程在跑的「运行中」状态。
        TaskExecutorBase executor = TaskExecutorFactory.create(item, buildListener(item));
        if (executor == null) {
            if (getContext() != null) {
                Toast.makeText(getContext(), "请更新到最新版或重试几次", Toast.LENGTH_SHORT).show();
            }
            return;
        }
        item.logs.clear();
        item.state = TaskItem.STATE_RUN;
        // 原版 run() 里 setState 之后会 update 数据库；这里同步落盘，重启后状态还在
        TaskStore.save();
        refreshList();
        runExecutor(item, executor);
    }

    /**
     * 真正启动执行器，对应原版 Lyg/r#I 里 ForegroundService#s(TaskConfig) 之后那一段：
     *   s() 返回 false（会员到期）→ 直接落 ERROR 红字，不建执行器
     *   g4/oc#M5(...) 返回 null → Toast「请更新到最新版或重试几次」
     *   拿到执行器 → 在后台线程里跑 h4/i#h1 → accept → u1
     *
     * ★ 多任务隔离 ★
     * 每个任务一个执行器实例、一个后台线程、一个 TaskHttpClient（独立 cookie/header），
     * 两个欢乐豆同时跑也不会串。
     *
     * 结果落点照 Lm4/b 的观察者：
     *   onMessage → message（列表第二行）
     *   onLog     → Lbi/q0#b 的日志缓存（runlog=open 才真正落行）
     *   ExecError → STATE_ERROR + 红字
     *   ExecSuccess → applySuccess（Toast + 提示音 + 接单记录 + 绿字）
     *   AbortException / InterruptedException → 用户已按停止，什么都不做
     */
    private void runExecutor(final TaskItem item, final TaskExecutorBase executor) {
        if (item == null || executor == null) {
            return;
        }

        final String key = item.key();
        executors.put(key, executor);
        Thread thread = new Thread(() -> {
            try {
                executor.execute();
            } catch (ExecSuccess success) {
                // 对应 Lj4/b：接单成功
                runOnUi(() -> {
                    if (item.state != TaskItem.STATE_STOP) {
                        applySuccess(item, success.getMessage() == null ? "接单成功" : success.getMessage());
                    }
                });
            } catch (ExecError error) {
                // 对应 Lj4/a：业务失败，红字
                runOnUi(() -> {
                    item.state = TaskItem.STATE_ERROR;
                    item.message = error.getMessage();
                    sortOrRefresh();
                });
            } catch (InterruptedException e) {
                // 对应 onError(InterruptedException)：用户停止，什么都不做
                Thread.currentThread().interrupt();
            } catch (TaskExecutorBase.AbortException e) {
                // 任务状态已不是 RUN（被停止 / 被删除），静默退出
            } catch (Exception e) {
                // 原版其余异常走 onError(Throwable)，message 就是异常文案
                android.util.Log.w("TaskFragment", "执行异常 " + key, e);
                runOnUi(() -> {
                    if (item.state == TaskItem.STATE_RUN) {
                        item.state = TaskItem.STATE_ERROR;
                        item.message = String.valueOf(e.getMessage());
                        sortOrRefresh();
                    }
                });
            } finally {
                executors.remove(key);
            }
        }, "executor-" + key);
        execThreads.put(key, thread);
        thread.start();
    }

    /**
     * 对应原版 Lm4/b 观察者回调。
     *
     * onMessage → message（列表第二行，只刷新不排序）
     * onLog     → 日志缓存（runlog=open 才真正落行）
     * onError   → STATE_ERROR + 红字
     * onSuccess → applySuccess（已被停止的任务丢弃）
     */
    private TaskExecutorBase.Listener buildListener(final TaskItem item) {
        return new TaskExecutorBase.Listener() {
            @Override
            public void onMessage(String message) {
                runOnUi(() -> {
                    item.message = message;
                    refreshList();
                });
            }

            @Override
            public void onError(String message) {
                runOnUi(() -> {
                    item.state = TaskItem.STATE_ERROR;
                    item.message = message;
                    sortOrRefresh();
                });
            }

            @Override
            public void onSuccess(String message) {
                runOnUi(() -> {
                    // 已被用户停止 / 已删除的任务不再弹接单成功
                    if (item.state == TaskItem.STATE_STOP) {
                        return;
                    }
                    applySuccess(item, message);
                });
            }

            @Override
            public void onLog(String line) {
                runOnUi(() -> addLog(item, line));
            }
        };
    }

    /**
     * 对应 Lm4/b#onError 的 Lj4/b 分支（TaskConfig 接单成功）：
     *   1. Toast「%s平台的%s 接单成功」（平台名、username）
     *   2. 提示音 + 震动：原版先 Lbi/l0#s(ctx) 判断是否「来电音量」，
     *      再 Lbi/l0#l(boolean) 取单例，最后 C(ctx, msg) 播声音 / 震动
     *   3. 存一条今日接单记录（原版写 TodaySuccessRecordInfo 表）
     *   4. successDate = 现在
     *   5. state = SUCCESS
     *   6. message = "%s (%s)"，第一个参数是异常里带的文案，第二个是 successDate 的 HH:mm
     */
    private void applySuccess(TaskItem item, String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(),
                    String.format(Locale.CHINA, "%s平台的%s 接单成功", item.title, item.account),
                    Toast.LENGTH_SHORT).show();
            // 原版 Lj4/b 分支里紧接着就是这两行：取单例 → 播提示音 + 震动
            NoticePlayer.get(requireContext()).notifyOnSuccess(requireContext(), message);
        }
        long now = System.currentTimeMillis();
        String time = new java.text.SimpleDateFormat("HH:mm", Locale.CHINA)
                .format(new java.util.Date(now));
        // 对应 new TodaySuccessRecordInfo(taskConfig) + setRemarks(surpriseInfo) + save()
        TodayRecordActivity.addRecord(item.title, item.account,
                item.remarks == null || item.remarks.length() == 0 ? "自动接单成功" : item.remarks);
        item.successDate = now;
        item.state = TaskItem.STATE_SUCCESS;
        item.message = String.format(Locale.CHINA, "%s (%s)", message, time);
        sortOrRefresh();
    }

    /**
     * 对应 BaseTaskConfig#release(STOP)：
     *   先 successDate = null；
     *   disposable 还没 dispose 时依次 onComplete() → onError(InterruptedException)
     *     → 那边把 state 置 STOP、message 置「已停止」；
     *   ERROR 之后 disposable 已经 dispose，这一段整段跳过，message 保持原样。
     * 最后统一 setState(STOP)。
     */
    private void releaseStop(TaskItem item) {
        if (item == null) {
            return;
        }
        boolean disposableAlive = item.state == TaskItem.STATE_RUN;
        item.successDate = null;
        if (disposableAlive) {
            // onComplete() 只在 state 已经是 STOP 时才记那句「其实走到这里…」，这里 state 还是 RUN，不记；
            // onError(InterruptedException) 里的 e(...) 在原版是空方法，也不会写日志
            item.message = "已停止";
        }
        item.state = TaskItem.STATE_STOP;
        // 先把 state 置 STOP，再中断线程：执行器内部的 checkAlive() 看到 STOP 会抛 AbortException，
        // 阻塞在 sleep / 网络 IO 上的则被 interrupt 唤醒，两条路都能立刻退出。
        stopExecutor(item.key());
    }

    /** 对应原版 disposable.dispose()：中断执行线程并移除实例 */
    private void stopExecutor(String key) {
        if (key == null) {
            return;
        }
        Thread thread = execThreads.remove(key);
        if (thread != null) {
            thread.interrupt();
        }
        TaskExecutorBase executor = executors.remove(key);
        if (executor != null) {
            executor.stop();
        }
    }

    /** 对应 M4/b#g()：开了「任务状态排序」就重排，否则普通刷新 */
    private void sortOrRefresh() {
        if (adapter == null) {
            return;
        }
        if (getContext() != null && SysConfigStore.isAutoSortStateEnabled(requireContext())) {
            adapter.sortByTitle();
        } else {
            adapter.notifyDataSetChanged();
        }
        // 状态 / 日志文字变了，原版会 update 回 LitePal，这里同步落盘
        TaskStore.save();
    }

    /** 对应原版 Lyg/r#D：删除前先弹「是否删除」，标题图标是盾牌感叹号 */
    private void confirmDelete(TaskItem item) {
        try {
            new AlertDialog.Builder(requireContext())
                    .setIcon(R.drawable.ic_shield_info)
                    .setTitle("是否删除")
                    .setMessage(String.format("平台：%s \n账号：%s", item.title, item.account))
                    .setPositiveButton("确定", (dialog, which) -> deleteTask(item))
                    .setNegativeButton("取消", null)
                    .setCancelable(true)
                    .create()
                    .show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 对应原版 Lyg/r#A（删除确认后的动作）：
     *   删设置 → 通知服务移除任务 → 删 token / userid / userId 三个键 → 释放执行器
     * 本项目没有数据库和 SharedPreferences 键，只需从列表里移除这条。
     */
    private void deleteTask(TaskItem item) {
        try {
            // TaskAdapter 持有的就是 TaskStore 返回的同一个 List，
            // 所以这里只走 TaskStore.remove 一次（内部 remove + 落盘），
            // 再从 adapter 侧整表刷新，避免对同一个集合重复 remove。
            TaskStore.remove(item);
            if (adapter != null) {
                if (adapter.getItems().contains(item)) {
                    // 万一两边不是同一个 List，adapter 侧还要再删一次
                    adapter.remove(item);
                } else {
                    adapter.notifyDataSetChanged();
                }
            }
            queuedIds.remove(item.key());
            batchQueue.clear();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 对应原版 Lyg/r#H（自定义名称）：
     *   标题「自定义名称（不输入则显示原账号）」，一个输入框，hint「请输入仅用于显示账号名称」
     *   取消 / 确定；确定后写 remarks（空字符串则列表回退显示账号）
     */
    private void showRenameDialog(TaskItem item) {
        AppCompatEditText input = new AppCompatEditText(requireContext());
        input.setHint("请输入仅用于显示账号名称");
        input.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            input.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        }

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("自定义名称（不输入则显示原账号）")
                .setView(input)
                .setNegativeButton("取消", null)
                .setPositiveButton("确定", (d, which) -> {
                    try {
                        item.remarks = input.getText() == null ? "" : input.getText().toString();
                        // 改名要落盘，否则重启后回到原账号
                        TaskStore.save();
                        refreshList();
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                })
                .create();
        // 原版 yg/r$d#onDismiss：输入框关掉后刷新列表
        dialog.setOnDismissListener(d -> refreshList());
        dialog.show();
    }

    /** 对应原版 Lyg/r#K：配置批量改的确认框，正文是一大段警告 */
    private void confirmSyncConfig(TaskItem source) {
        new AlertDialog.Builder(requireContext())
                .setTitle("请先备份账号，防止同步后出错")
                .setMessage("所有相同平台的配置都将与当前选中的设置参数一致，"
                        + "如有抓包数据或设备码、权限码等不可使用此功能，切记切记！"
                        + "所以备份下账号，如果出现错误了可以恢复，备份在左上角的上下箭头")
                .setNegativeButton("取消", null)
                .setPositiveButton("确定", (dialog, which) -> syncConfig(source))
                .create()
                .show();
    }

    /**
     * 对应原版 Lyg/r$f#onClick：把当前任务的设置参数同步给「同平台」的所有任务。
     * 原版按 platformId + platformSN（忽略大小写）筛选，本项目只有平台名，就用标题相同来判断。
     * 运行中的任务先 stop()；失败的账号收集起来，最后 Toast「同步完成，失败%s个」。
     */
    private void syncConfig(TaskItem source) {
        List<String> failed = new ArrayList<>();
        try {
            if (adapter == null) {
                return;
            }
            for (TaskItem item : adapter.getItems()) {
                try {
                    if (!item.title.equals(source.title)) {
                        continue;
                    }
                    if (item.state == TaskItem.STATE_RUN) {
                        item.state = TaskItem.STATE_STOP;
                        item.successDate = null;
                    }
                    // 原版复制的是 firstData / 睡眠 / 金额区间 / 审核 / 模式 / 浏览 / 渠道 / 自定义视图
                    item.message = source.message;
                    // 原版这里调的是 Lyg/r#v → Lh4/j#i（只打 logcat 的 "当前任务ID：%s"），
                    // 不经过 Lbi/q0#b，所以不会进日志页。这里同样不写日志。
                } catch (Exception e) {
                    failed.add(item.account);
                }
            }
            refreshList();
            Toast.makeText(getContext(),
                    String.format(Locale.US, "同步完成，失败%s个", failed.size()),
                    Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(getContext(),
                    String.format(Locale.US, "同步失败（%s）", e.getMessage()),
                    Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 对应原版 Lyg/r#E（打开平台）。原版 smali 的判定顺序：
     *
     *   1. openLink.trim()；若 browserInfo 非空且以 "browser:" 开头 →
     *      起 BrowserActivity 内嵌浏览器（原版需要服务器下发的 browserInfo，
     *      本项目没有服务器，platformconfig 表也没有 browserinfo 列，此分支为死代码，不复刻）
     *   2. trim 后为空 → Toast「暂未添加访问地址」
     *   3. startsWith("http") → Lbi/d#B：ACTION_VIEW + FLAG_ACTIVITY_NEW_TASK 交给系统浏览器
     *   4. 其余（纯域名 / 应用包名）→ Lbi/d#C，返回 false 时 Toast「可能是更换了或者APP没有安装」
     *
     * openLink 归平台所有（PlatformConfig#getOpenLink），同一平台的所有任务共用，
     * 所以这里按平台名回查 PlatformData，而不是读 TaskItem 上的副本。
     */
    private void openPlatform(TaskItem item) {
        try {
            String link = PlatformData.openLinkOf(item.title).trim();
            if (link.length() == 0) {
                // 原版 Lh4/j#p → Toast.makeText(appContext, text, LENGTH_SHORT)
                Toast.makeText(getContext(), "暂未添加访问地址", Toast.LENGTH_SHORT).show();
                return;
            }
            if (link.startsWith("http")) {
                // Lbi/d#B：交给系统默认浏览器打开，NEW_TASK 让浏览器独立成栈
                android.content.Intent intent =
                        new android.content.Intent(android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(link));
                intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                getContext().startActivity(intent);
                return;
            }
            // Lbi/d#C：尝试用包名/纯域名唤起目标 App。原版实现被加固成 native，
            // 本项目直接按失败路径处理（模拟器未安装目标平台 App 时的真实表现）。
            Toast.makeText(getContext(), "可能是更换了或者APP没有安装", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(getContext(), "可能是更换了或者APP没有安装", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 往任务日志里加一行，对应原版 Lh4/h#t0 里的这段门槛 + Lbi/q0#b(String) + 私有方法 e(String)：
     *
     *   t0 先 F("runlog", "close")，只有 equalsIgnoreCase("open") 且 tempCacheHelper 非空
     *   才把 msg 交给 q0#b；否则整行日志根本不产生。
     *   本地 6 个平台的 platformsetwhere.dataconfig 里都没有 runlog 键，兜底就是 "close"，
     *   所以原版实机上这个页面永远是空的（见 y9.png）。
     *
     * #b 的门槛：null / 空串（TextUtils.isEmpty）/ 长度 >= 100 直接丢弃，然后丢到单线程池异步写。
     * #e 在异步里做的事（顺序照抄，不能对调）：
     *   1. key 不存在就先 put 一个空 LinkedList（本项目每个 TaskItem 自带一个 logs，等价）
     *   2. size() >= d 先 removeFirst，先进先出 —— 注意这一步在过滤之前，
     *      所以即使这一行马上要被过滤掉，也照样会踢掉最老的一行
     *   3. 空串不记
     *   4. 含「秒」的行不记（原版靠这个过滤掉倒计时刷屏）
     *   5. 含「暂无任务」的行不记
     *   6. 真正落库的格式是 "HH:mm:ss\t" + 原文（Lbi/g#h() 取当前时间，Lbi/g#e 格式化）
     */
    void addLog(TaskItem item, String line) {
        if (item == null) {
            return;
        }
        // Lh4/h#t0：runlog 不等于 open 时，连 q0#b 都不会调用
        if (!TaskSetWhere.forTitle(item.title).isRunLogOpen()) {
            return;
        }
        // Lbi/q0#b：这三个条件在提交到线程池之前就挡掉了
        if (TextUtils.isEmpty(line) || line.length() >= 100) {
            return;
        }
        // Lbi/q0#e 第 1~2 步：先按上限踢最老的
        while (item.logs.size() >= LOG_CACHE_MAX) {
            item.logs.remove(0);
        }
        // 第 3~5 步的过滤
        if (line.contains("秒") || line.contains("暂无任务")) {
            return;
        }
        item.logs.add(new java.text.SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new java.util.Date())
                + "\t" + line);
    }

    /** 单条数据变化后刷新列表，对应原版 notifyDataSetChanged */
    private void refreshList() {
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    /** 还没复刻的入口先用 Toast 占位 */
    private void toastOnClick(View view, String text) {
        if (view == null) {
            return;
        }
        view.setOnClickListener(v ->
                Toast.makeText(getContext(), text + "（后续接入）", Toast.LENGTH_SHORT).show());
    }

    /** 判断常驻服务是否在跑，对应原版 App#b 里那段 ActivityManager.getRunningServices 的写法。 */
    private boolean isForegroundServiceRunning() {
        try {
            android.app.ActivityManager manager = (android.app.ActivityManager)
                    requireContext().getSystemService(android.content.Context.ACTIVITY_SERVICE);
            if (manager == null) {
                return false;
            }
            java.util.List<android.app.ActivityManager.RunningServiceInfo> list =
                    manager.getRunningServices(Integer.MAX_VALUE);
            if (list == null) {
                return false;
            }
            for (android.app.ActivityManager.RunningServiceInfo info : list) {
                if (ForegroundService.class.getName().equals(info.service.getClassName())) {
                    return true;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * 对应原版 ih/q$d（批量队列项）：compareTo 比的是「入队那一刻的队列长度」，
     * 所以先入队的先执行。这里字段名换成可读的，比较规则保持一致。
     */
    private static final class BatchTask implements Comparable<BatchTask> {
        final TaskItem item;
        final int order;

        BatchTask(TaskItem item, int order) {
            this.item = item;
            this.order = order;
        }

        @Override
        public int compareTo(BatchTask other) {
            return Integer.compare(order, other.order);
        }
    }

    // ------------------------------------------------------------------
    // 云上传 / 云下载，对应原版 ih/q#p() / ih/q#g() 与 Lrh/a 弹窗
    // ------------------------------------------------------------------

    /** 原版 ih/q#p()：弹「温馨提示 / 确定要备份当前任务列表？」 */
    private void showBackupTipDialog() {
        if (getActivity() == null) {
            return;
        }
        TipPopup.show(getActivity(), "确定要备份当前任务列表？", this::doBackup);
    }

    /** 原版 ih/q#g()：弹「温馨提示 / 确定要还原任务列表？」 */
    private void showRestoreTipDialog() {
        if (getActivity() == null) {
            return;
        }
        TipPopup.show(getActivity(), "确定要还原任务列表？", this::doRestore);
    }

    /**
     * 对应原版 Lih/q#f3(PopupWindow)（上传/备份确认后的动作）：
     *   1. 读本地任务配置 bi/v#g(时间)：为空 → ih/q#e3 Toast「读取任务配置失败1！」
     *   2. 读任务设置 bi/v#f(list)：为空 → ih/q#d3 Toast「读取任务配置失败2！」
     *   3. 组装 TaskBackups → u2("正在备份...") → 上传 → 回调 ih/q#c3
     *      → 成功 ih/q#a3 Toast「备份成功！」/ 失败 ih/q#b3 Toast 服务端 message
     * 本项目没有服务器，第 3 步用本地快照代替上传。
     */
    private void doBackup(android.widget.PopupWindow popup) {
        if (adapter == null || adapter.getItemCount() <= 0) {
            popup.dismiss();
            Toast.makeText(getContext(), "读取任务配置失败1！", Toast.LENGTH_SHORT).show();
            return;
        }
        final List<TaskItem> snapshot = adapter.snapshot();
        final android.app.ProgressDialog dialog = showProgress("正在备份...");

        // 原版要等服务器返回；这里延时一小段，让进度框和原版一样能被看到
        if (list != null) {
            list.postDelayed(() -> {
                if (!isAdded() || getActivity() == null) {
                    return;
                }
                try {
                    TaskBackupStore.save(snapshot);
                    popup.dismiss();
                    dismissProgress(dialog);
                    Toast.makeText(getContext(), "备份成功！", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    // 原版 f3 的 catch 只吞异常，不弹 Toast
                    popup.dismiss();
                    dismissProgress(dialog);
                }
            }, NETWORK_DELAY_MS);
        }
    }

    /**
     * 对应原版 Lih/q#U2(PopupWindow)（下载/还原确认后的动作）：
     *   直接 u2("正在还原中..") → 向服务器要备份 → 回调 ih/q#T2 逐条写库
     *   成功 → 关弹窗 + 关进度框 + Toast 服务端 message（本项目用「还原成功！」）
     *   异常 → Toast「还原任务出现异常错误！」
     * 本项目用本地快照代替服务器；没上传过就当作服务端返回「未找到备份数据!」。
     */
    private void doRestore(android.widget.PopupWindow popup) {
        final android.app.ProgressDialog dialog = showProgress("正在还原中..");
        if (list == null) {
            return;
        }
        list.postDelayed(() -> {
            if (!isAdded() || getActivity() == null) {
                return;
            }
            try {
                if (!TaskBackupStore.hasBackup()) {
                    popup.dismiss();
                    dismissProgress(dialog);
                    Toast.makeText(getContext(), "未找到备份数据!", Toast.LENGTH_SHORT).show();
                    return;
                }
                adapter.replaceAll(TaskBackupStore.load());
                // 对应原版 Lih/q#T2 逐条写库：这里整表覆盖并落盘
                TaskStore.replaceAll(adapter.getItems());
                updateCheckAll();
                popup.dismiss();
                dismissProgress(dialog);
                Toast.makeText(getContext(), "还原成功！", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                popup.dismiss();
                dismissProgress(dialog);
                Toast.makeText(getContext(), "还原任务出现异常错误！", Toast.LENGTH_SHORT).show();
            }
        }, NETWORK_DELAY_MS);
    }

    /** 对应原版 Lh4/c#u2(String)：一个 setCancelable(false) 的 ProgressDialog */
    private android.app.ProgressDialog showProgress(String message) {
        android.app.ProgressDialog dialog =
                new android.app.ProgressDialog(requireActivity());
        dialog.setCancelable(false);
        dialog.setMessage(message);
        try {
            dialog.show();
        } catch (Exception ignored) {
        }
        return dialog;
    }

    /** 对应原版 Lh4/c#o2()：关闭并释放进度框 */
    private void dismissProgress(android.app.ProgressDialog dialog) {
        try {
            if (dialog != null && dialog.isShowing()) {
                dialog.dismiss();
            }
        } catch (Exception ignored) {
        }
    }
}
