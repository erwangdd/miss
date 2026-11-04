package com.dox.dxo;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatCheckBox;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;

/**
 * 任务配置 · 自定义控件段，对应原版 Lai/f + r/z/bk.xml。
 *
 * 原版 Lai/f#A2 做两件事：
 *   1. 把 setting.customViews 与 where.customViews 按 Lzh/d 的 key 对齐
 *      （where 有而 setting 没有的 key 会打「控件：%s 无效，进行移除」然后丢掉）
 *   2. zh/d#U(binding, where) 按 key 逐个 setVisibility
 * 本项目没有服务器，按 TaskSetWhere#hasCustomKey 决定 5 个区块的显隐，
 * 控件标题 / 输入框 hint 用 TaskSetWhere#customTip（就是原版下发的 tip），
 * 值直接读写 TaskConfigData 的 customChecks / customValues。
 *
 * 用到的 6 个控件（其余 14 个没有任何平台下发，布局里没建）：
 *   aliba_no_accept    CheckBox
 *   withdrawal_pwd     输入框
 *   refund_type        三选一：全部 / 平台返款 / 商返
 *   continuous_accept  二选一：是 / 否
 *   capture_packets    输入框（惠盟星选=礼品关键词，小天鹅=第几秒接单）
 *   api_service_host   输入框（欢乐豆 pid 412：「接单网址选择」，执行器的 host 池读它）
 *
 * refund_type / continuous_accept 的取值约定：
 *   customValues 里存的是被选中 RadioButton 的文字（「全部」「平台返款」「商返」「是」「否」），
 *   空串表示还没选，回填时按原版 defaultValue 兜底（refund_type 默认「全部」，continuous_accept 默认「否」）。
 */
public class TaskCustomViewFragment extends Fragment {

    private static final String REFUND_ALL = "全部";
    private static final String REFUND_PLATFORM = "平台返款";
    private static final String REFUND_BUSINESS = "商返";
    private static final String CONTINUOUS_YES = "是";
    private static final String CONTINUOUS_NO = "否";

    private View alibaBlock;
    private AppCompatCheckBox cbAliba;
    private View withdrawalBlock;
    private EditText etWithdrawalPwd;
    private View refundBlock;
    private AppCompatTextView tvRefundType;
    private RadioButton rbRefundAll;
    private RadioButton rbRefundPlatform;
    private RadioButton rbRefundBusiness;
    private View continuousBlock;
    private AppCompatTextView tvContinuous;
    private RadioButton rbContinuousYes;
    private RadioButton rbContinuousNo;
    private View packetsBlock;
    private EditText etCapturePackets;
    private View apiHostBlock;
    private AppCompatTextView tvApiServiceHost;
    private Spinner spApiServiceHost;

    /**
     * 原版 Lzh/d.E：当前选中的接单网址。
     * 空串表示还没初始化过（第一次 onItemSelected 回调），
     * 此时只做「按已存值定位下拉项」，不回写；之后用户每次选中才回写。
     */
    private String pickedHost = "";
    private boolean hostInited = false;
    private boolean hostTouched = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_task_custom_view, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        alibaBlock = view.findViewById(R.id.custom_aliba_no_accept);
        cbAliba = view.findViewById(R.id.cb_aliba_no_accept);
        withdrawalBlock = view.findViewById(R.id.custom_withdrawal_pwd);
        etWithdrawalPwd = view.findViewById(R.id.et_withdrawal_pwd);
        refundBlock = view.findViewById(R.id.custom_refund_type);
        tvRefundType = view.findViewById(R.id.tv_refund_type);
        rbRefundAll = view.findViewById(R.id.rb_refund_all);
        rbRefundPlatform = view.findViewById(R.id.rb_refund_platform);
        rbRefundBusiness = view.findViewById(R.id.rb_refund_business);
        continuousBlock = view.findViewById(R.id.custom_continuous_accept);
        tvContinuous = view.findViewById(R.id.tv_continuous_accept);
        rbContinuousYes = view.findViewById(R.id.rb_continuous_yes);
        rbContinuousNo = view.findViewById(R.id.rb_continuous_no);
        packetsBlock = view.findViewById(R.id.custom_capture_packets);
        etCapturePackets = view.findViewById(R.id.et_capture_packets);
        apiHostBlock = view.findViewById(R.id.custom_api_service_host);
        tvApiServiceHost = view.findViewById(R.id.tv_api_service_host);
        spApiServiceHost = view.findViewById(R.id.sp_api_service_host);

        TaskConfigActivity activity = activity();
        if (activity == null) {
            return;
        }
        TaskSetWhere where = activity.getWhere();
        TaskConfigData data = activity.getData();

        // ---- aliba_no_accept：标题就是下发的 tip ----
        boolean hasAliba = where.hasCustomKey(TaskSetWhere.KEY_ALIBA_NO_ACCEPT);
        alibaBlock.setVisibility(hasAliba ? View.VISIBLE : View.GONE);
        if (hasAliba) {
            cbAliba.setText(where.customTip(TaskSetWhere.KEY_ALIBA_NO_ACCEPT));
            cbAliba.setChecked(data.check(TaskSetWhere.KEY_ALIBA_NO_ACCEPT));
        }

        // ---- withdrawal_pwd：hint 就是下发的 tip ----
        boolean hasWithdrawal = where.hasCustomKey(TaskSetWhere.KEY_WITHDRAWAL_PWD);
        withdrawalBlock.setVisibility(hasWithdrawal ? View.VISIBLE : View.GONE);
        if (hasWithdrawal) {
            etWithdrawalPwd.setHint(where.customTip(TaskSetWhere.KEY_WITHDRAWAL_PWD));
            etWithdrawalPwd.setText(data.value(TaskSetWhere.KEY_WITHDRAWAL_PWD));
        }

        // ---- refund_type：标题是 tip，选项固定三个 ----
        boolean hasRefund = where.hasCustomKey(TaskSetWhere.KEY_REFUND_TYPE);
        refundBlock.setVisibility(hasRefund ? View.VISIBLE : View.GONE);
        if (hasRefund) {
            tvRefundType.setText(where.customTip(TaskSetWhere.KEY_REFUND_TYPE));
            String value = data.value(TaskSetWhere.KEY_REFUND_TYPE);
            if (value.length() == 0) {
                value = REFUND_ALL;
            }
            rbRefundAll.setChecked(REFUND_ALL.equals(value));
            rbRefundPlatform.setChecked(REFUND_PLATFORM.equals(value));
            rbRefundBusiness.setChecked(REFUND_BUSINESS.equals(value));
        }

        // ---- continuous_accept：标题是 tip，选项是 / 否，默认否 ----
        boolean hasContinuous = where.hasCustomKey(TaskSetWhere.KEY_CONTINUOUS_ACCEPT);
        continuousBlock.setVisibility(hasContinuous ? View.VISIBLE : View.GONE);
        if (hasContinuous) {
            tvContinuous.setText(where.customTip(TaskSetWhere.KEY_CONTINUOUS_ACCEPT));
            String value = data.value(TaskSetWhere.KEY_CONTINUOUS_ACCEPT);
            if (value.length() == 0) {
                value = CONTINUOUS_NO;
            }
            rbContinuousYes.setChecked(CONTINUOUS_YES.equals(value));
            rbContinuousNo.setChecked(CONTINUOUS_NO.equals(value));
        }

        // ---- capture_packets：hint 是 tip ----
        boolean hasPackets = where.hasCustomKey(TaskSetWhere.KEY_CAPTURE_PACKETS);
        packetsBlock.setVisibility(hasPackets ? View.VISIBLE : View.GONE);
        if (hasPackets) {
            etCapturePackets.setHint(where.customTip(TaskSetWhere.KEY_CAPTURE_PACKETS));
            etCapturePackets.setText(data.value(TaskSetWhere.KEY_CAPTURE_PACKETS));
        }

        // ---- api_service_host：接单网址选择（欢乐豆 pid 412），选项来自 platformhosts ----
        bindApiHost(where, data);
    }

    /**
     * 对应 Lzh/d#M()（拉网址列表建 adapter）+ Lzh/d#c0（选中回写）+ bk.xml 的 binding_19 区块。
     *
     * 原版流程：
     *   1. getPlatformHosts() 为空 → Toast「获取网站网址失败，请清理缓存后重试！」
     *   2. 非空 → 按 "," split、逐段 trim 去空 → ArrayAdapter(item=da.xml, dropdown=d_.xml)
     *   3. 选中回调：E 为空时按已存值 indexOf 定位 setSelection，否则把选中项写回控件值
     */
    private void bindApiHost(TaskSetWhere where, TaskConfigData data) {
        boolean hasApiHost = where.hasCustomKey(TaskSetWhere.KEY_API_SERVICE_HOST);
        apiHostBlock.setVisibility(hasApiHost ? View.VISIBLE : View.GONE);
        if (!hasApiHost) {
            return;
        }
        tvApiServiceHost.setText(where.customTip(TaskSetWhere.KEY_API_SERVICE_HOST));

        List<String> hosts = new ArrayList<>(where.hostList());
        if (hosts.isEmpty()) {
            Toast.makeText(requireContext(), "获取网站网址失败，请清理缓存后重试！",
                    Toast.LENGTH_SHORT).show();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                R.layout.item_sound_type, hosts);
        adapter.setDropDownViewResource(R.layout.item_sound_type_dropdown);

        String saved = data.value(TaskSetWhere.KEY_API_SERVICE_HOST);
        pickedHost = "";
        hostInited = false;
        hostTouched = false;
        spApiServiceHost.setAdapter(adapter);

        // 原版 E 为空时的定位逻辑：indexOf(已存值) > -1 才 setSelection
        int index = hosts.indexOf(saved);
        if (index > -1) {
            spApiServiceHost.setSelection(index);
        }

        spApiServiceHost.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Object item = parent.getSelectedItem();
                String text = item == null ? "" : item.toString();
                if (!hostInited) {
                    // 第一次回调只用来把 E 落到当前项，不回写（照原版 E 为空分支）
                    hostInited = true;
                    pickedHost = text;
                    return;
                }
                pickedHost = text;
                hostTouched = true;
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }


    public void collect() {
        TaskConfigActivity activity = activity();
        if (activity == null) {
            return;
        }
        TaskConfigData data = activity.getData();
        TaskSetWhere where = activity.getWhere();

        if (where.hasCustomKey(TaskSetWhere.KEY_ALIBA_NO_ACCEPT)) {
            data.setCheck(TaskSetWhere.KEY_ALIBA_NO_ACCEPT, cbAliba.isChecked());
        }
        if (where.hasCustomKey(TaskSetWhere.KEY_WITHDRAWAL_PWD)) {
            data.setValue(TaskSetWhere.KEY_WITHDRAWAL_PWD, text(etWithdrawalPwd));
        }
        if (where.hasCustomKey(TaskSetWhere.KEY_REFUND_TYPE)) {
            data.setValue(TaskSetWhere.KEY_REFUND_TYPE, checkedRefund());
        }
        if (where.hasCustomKey(TaskSetWhere.KEY_CONTINUOUS_ACCEPT)) {
            data.setValue(TaskSetWhere.KEY_CONTINUOUS_ACCEPT,
                    rbContinuousYes.isChecked() ? CONTINUOUS_YES : CONTINUOUS_NO);
        }
        if (where.hasCustomKey(TaskSetWhere.KEY_CAPTURE_PACKETS)) {
            data.setValue(TaskSetWhere.KEY_CAPTURE_PACKETS, text(etCapturePackets));
        }
        if (where.hasCustomKey(TaskSetWhere.KEY_API_SERVICE_HOST)) {
            // 只有用户真的动过下拉框才回写；没动过就保留原值（照原版：E 只在选中回调里被覆盖）
            if (hostTouched && pickedHost.length() > 0) {
                data.setValue(TaskSetWhere.KEY_API_SERVICE_HOST, pickedHost);
            }
        }
    }

    private String checkedRefund() {
        if (rbRefundPlatform.isChecked()) {
            return REFUND_PLATFORM;
        }
        if (rbRefundBusiness.isChecked()) {
            return REFUND_BUSINESS;
        }
        return REFUND_ALL;
    }

    private static String text(EditText editText) {
        return editText == null || editText.getText() == null ? "" : editText.getText().toString();
    }

    private TaskConfigActivity activity() {
        if (getActivity() instanceof TaskConfigActivity) {
            return (TaskConfigActivity) getActivity();
        }
        return null;
    }
}
