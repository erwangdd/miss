package com.dox.dxo;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatSpinner;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator;

import java.util.ArrayList;
import java.util.List;

/**
 * 任务配置 · 接单买号段，对应原版 Lai/a + r/z/bg.xml。
 *
 * 原版 Lai/a#E2 按 PlatformSetWhere#getAcceptSelectMode() 二选一：
 *   MULTIPLE → C2：两列 CheckBox（Lf4/a + GridLayoutManager(ctx, 2)）
 *   SINGLE   → D2：单列下拉框（ArrayAdapter + 「默认自动切换」）
 * 标题文字来自 Lzh/e#q()：
 *   MULTIPLE 且有买号 → 「选择接单买号（选择多个）」
 *   SINGLE   且有买号 → 「指定接单买号：」
 *   没有买号          → 「启动任务后选择买号」
 *
 * 原版 executeBindings 的可见性：MULTIPLE → quanquan 可见、xuanze 隐藏；SINGLE 反过来。
 */
public class TaskAcceptUserFragment extends Fragment {

    private static final String TEXT_PICK_MULTIPLE = "选择接单买号（选择多个）";
    private static final String TEXT_PICK_SINGLE = "指定接单买号：";
    private static final String TEXT_PICK_LATER = "启动任务后选择买号";

    private View quanquan;
    private View xuanze;
    private AppCompatTextView titleView;
    private AppCompatTextView singleTitle;
    private RecyclerView recyclerView;
    private AppCompatSpinner spinner;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_task_accept_user, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        quanquan = view.findViewById(R.id.quanquan);
        xuanze = view.findViewById(R.id.xuanze);
        titleView = view.findViewById(R.id.tv_accept_title);
        singleTitle = view.findViewById(R.id.tv_single_title);
        recyclerView = view.findViewById(R.id.rv_accept_users);
        spinner = view.findViewById(R.id.spinner_accept);

        TaskConfigActivity activity = activity();
        if (activity == null) {
            return;
        }
        TaskSetWhere where = activity.getWhere();
        TaskConfigData data = activity.getData();

        boolean multiple = where.getAcceptSelectMode() == TaskSetWhere.MODE_MULTIPLE;
        boolean single = where.getAcceptSelectMode() == TaskSetWhere.MODE_SINGLE;

        // executeBindings：MULTIPLE 显示 quanquan，SINGLE 显示 xuanze
        quanquan.setVisibility(multiple ? View.VISIBLE : View.GONE);
        xuanze.setVisibility(single ? View.VISIBLE : View.GONE);

        if (multiple) {
            titleView.setText(data.acceptUsers.isEmpty() ? TEXT_PICK_LATER : TEXT_PICK_MULTIPLE);
            bindMultiple(data);
        } else if (single) {
            singleTitle.setText(data.acceptUsers.isEmpty() ? TEXT_PICK_LATER : TEXT_PICK_SINGLE);
            bindSingle(data);
        }
    }

    /**
     * 对应原版 Lai/a#C2 → Lf4/a#u0（dump1.txt 805695）：
     *   new GridLayoutManager(ctx, 2)
     *   reverseLayout = true、stackFromEnd = true
     *   setNestedScrollingEnabled(false)、setHasFixedSize(true)
     *   关闭 item 动画（changeAnimations）
     */
    private void bindMultiple(TaskConfigData data) {
        GridLayoutManager manager = new GridLayoutManager(requireContext(), 2);
        manager.setReverseLayout(true);
        // 原版调用的是 chad 库 k1/a#z1(true)（自定义包装），GridLayoutManager 本身禁止
        // setStackFromEnd，会抛 UnsupportedOperationException，这里按框架限制跳过。
        recyclerView.setNestedScrollingEnabled(false);
        recyclerView.setHasFixedSize(true);
        recyclerView.setLayoutManager(manager);
        RecyclerView.ItemAnimator animator = recyclerView.getItemAnimator();
        if (animator instanceof SimpleItemAnimator) {
            ((SimpleItemAnimator) animator).setSupportsChangeAnimations(false);
        }
        recyclerView.setAdapter(new AcceptUserAdapter(data.acceptUsers));
    }


    /**
     * 对应原版 Lai/a#D2：把所有买号按「(平台)昵称」塞进 ArrayAdapter，
     * 默认选中第一个 checked 的（找不到就 0），选中回调只把 checked 写回实体。
     */
    private void bindSingle(TaskConfigData data) {
        List<String> names = new ArrayList<>();
        int selected = 0;
        for (int i = 0; i < data.acceptUsers.size(); i++) {
            TaskConfigData.AcceptUser user = data.acceptUsers.get(i);
            names.add(user.display());
            if (user.checked) {
                selected = i;
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(selected);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                for (int i = 0; i < data.acceptUsers.size(); i++) {
                    data.acceptUsers.get(i).checked = i == position;
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    /** 多选段的值已经在勾选回调里写回实体，这里什么都不用做 */
    public void collect() {
    }

    private TaskConfigActivity activity() {
        if (getActivity() instanceof TaskConfigActivity) {
            return (TaskConfigActivity) getActivity();
        }
        return null;
    }
}
