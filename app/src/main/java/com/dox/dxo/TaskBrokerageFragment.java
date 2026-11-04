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
 * 任务配置 · 佣金/垫付段，对应原版 Lai/c + r/z/bh.xml。
 *
 * 原版 FragmentTaskBrokerageBindingImpl#executeBindings 只有 4 个 setText：
 *   mboundView1←minGain、mboundView2←maxGain、mboundView3←minMoney、mboundView4←maxMoney
 * Lai/c 本身没有额外逻辑，保存时的范围校验在 TaskConfigActivity#N 里。
 */
public class TaskBrokerageFragment extends Fragment {

    private EditText etMinGain;
    private EditText etMaxGain;
    private EditText etMinMoney;
    private EditText etMaxMoney;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_task_brokerage, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etMinGain = view.findViewById(R.id.et_min_gain);
        etMaxGain = view.findViewById(R.id.et_max_gain);
        etMinMoney = view.findViewById(R.id.et_min_money);
        etMaxMoney = view.findViewById(R.id.et_max_money);

        TaskConfigActivity activity = activity();
        if (activity == null) {
            return;
        }
        TaskConfigData data = activity.getData();

        etMinGain.setText(data.minGain);
        etMaxGain.setText(data.maxGain);
        etMinMoney.setText(data.minMoney);
        etMaxMoney.setText(data.maxMoney);
    }

    public void collect() {
        TaskConfigActivity activity = activity();
        if (activity == null) {
            return;
        }
        TaskConfigData data = activity.getData();
        data.minGain = text(etMinGain);
        data.maxGain = text(etMaxGain);
        data.minMoney = text(etMinMoney);
        data.maxMoney = text(etMaxMoney);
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
