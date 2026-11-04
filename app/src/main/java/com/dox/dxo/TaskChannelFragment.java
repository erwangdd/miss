package com.dox.dxo;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/**
 * 任务配置 · 接单通道段，对应原版 Lai/d + r/z/bi.xml。
 *
 * FragmentTaskChannelModeBindingImpl#executeBindings：
 *   tongdao（整块）可见性 = where.isChannel() ? VISIBLE : GONE
 *   rbTd1（默认通道）= setting.getChannel()，rbTd2（其他通道）= 取反
 * 也就是说 TaskSettingBean#getChannel() 为 true 表示「默认通道」。
 * Lai/d#B2 是空方法，没有额外逻辑。
 */
public class TaskChannelFragment extends Fragment {

    private View channelGroup;
    private RadioButton rbDefault;
    private RadioButton rbOther;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_task_channel, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        channelGroup = view.findViewById(R.id.channel_group);
        rbDefault = view.findViewById(R.id.rb_channel_default);
        rbOther = view.findViewById(R.id.rb_channel_other);

        TaskConfigActivity activity = activity();
        if (activity == null) {
            return;
        }
        TaskSetWhere where = activity.getWhere();
        TaskConfigData data = activity.getData();

        channelGroup.setVisibility(where.isChannel() ? View.VISIBLE : View.GONE);

        // data.otherChannel 对应原版 getChannel() 取反
        rbDefault.setChecked(!data.otherChannel);
        rbOther.setChecked(data.otherChannel);
    }

    public void collect() {
        TaskConfigActivity activity = activity();
        if (activity == null) {
            return;
        }
        activity.getData().otherChannel = rbOther.isChecked();
    }

    private TaskConfigActivity activity() {
        if (getActivity() instanceof TaskConfigActivity) {
            return (TaskConfigActivity) getActivity();
        }
        return null;
    }
}
