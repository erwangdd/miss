package com.dox.dxo;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/**
 * 任务配置 · 频率段，对应原版 Lai/g + r/z/bl.xml。
 *
 * 原版 FragmentTaskFrequencyBindingImpl#executeBindings 的三件事：
 *   llNmPlsz（输入框那一行）可见性 = optimumFrequency ? GONE : VISIBLE
 *   zuiy（「内置频率 无需设置」）可见性取反
 *   maxFrequency.setText(setting.getSleepEnd()) / minFrequency.setText(setting.getSleepHome())
 * 也就是左边框是 sleepHome、右边框是 sleepEnd。
 */
public class TaskFrequencyFragment extends Fragment {

    private View layoutInput;
    private View tvBuiltin;
    private EditText etSleepHome;
    private EditText etSleepEnd;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_task_frequency, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        layoutInput = view.findViewById(R.id.layout_frequency_input);
        tvBuiltin = view.findViewById(R.id.tv_builtin_frequency);
        etSleepHome = view.findViewById(R.id.et_sleep_home);
        etSleepEnd = view.findViewById(R.id.et_sleep_end);

        TaskConfigActivity activity = activity();
        if (activity == null) {
            return;
        }
        TaskSetWhere where = activity.getWhere();
        TaskConfigData data = activity.getData();

        boolean builtin = where.isOptimumFrequency();
        layoutInput.setVisibility(builtin ? View.GONE : View.VISIBLE);
        tvBuiltin.setVisibility(builtin ? View.VISIBLE : View.GONE);

        etSleepHome.setText(data.sleepHome);
        etSleepEnd.setText(data.sleepEnd);
    }

    /**
     * 内置频率时输入框是隐藏的，界面上那两个字本来就是空的，
     * 对应原版 Lai/g#B2：optimumFrequency 为真就把 where 的 10 / 15 写进 setting。
     */
    public void collect() {
        TaskConfigActivity activity = activity();
        if (activity == null) {
            return;
        }
        TaskConfigData data = activity.getData();
        TaskSetWhere where = activity.getWhere();
        if (where.isOptimumFrequency()) {
            data.sleepHome = where.sleepHome;
            data.sleepEnd = where.sleepEnd;
            return;
        }
        data.sleepHome = text(etSleepHome);
        data.sleepEnd = text(etSleepEnd);
    }

    private TaskConfigActivity activity() {
        if (getActivity() instanceof TaskConfigActivity) {
            return (TaskConfigActivity) getActivity();
        }
        return null;
    }

    private static String text(EditText editText) {
        return editText == null || editText.getText() == null ? "" : editText.getText().toString();
    }
}
