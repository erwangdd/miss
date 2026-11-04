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
 * 任务配置 · 登录账号段，对应原版 Lai/h + r/z/bm.xml。
 *
 * 原版 executeBindings 的可见性映射：
 *   isShowImei     → IMEI 那一行
 *   isCaptcha      → 验证码那一行
 *   isUploadPic    → 「选择照片」按钮
 *   isShowDeviceId → 机器码那一行
 *   isShowToken    → 权限码那一行（保存时若 where.isShowToken() 且为空要拦）
 * 字段值来自 TaskConfig#getUsername/getPassword 与 TaskSettingBean 的 imei/deviceId/token。
 */
public class TaskUserFragment extends Fragment {

    private EditText etUsername;
    private EditText etPassword;
    private EditText etCaptcha;
    private EditText etImei;
    private EditText etDeviceId;
    private EditText etToken;
    private View layoutCaptcha;
    private View layoutImei;
    private View layoutDeviceId;
    private View layoutToken;
    private View btnPhoto;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_task_user, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etUsername = view.findViewById(R.id.et_username);
        etPassword = view.findViewById(R.id.et_password);
        etCaptcha = view.findViewById(R.id.et_captcha);
        etImei = view.findViewById(R.id.et_imei);
        etDeviceId = view.findViewById(R.id.et_device_id);
        etToken = view.findViewById(R.id.et_token);
        layoutCaptcha = view.findViewById(R.id.layout_captcha);
        layoutImei = view.findViewById(R.id.layout_imei);
        layoutDeviceId = view.findViewById(R.id.layout_device_id);
        layoutToken = view.findViewById(R.id.layout_token);
        btnPhoto = view.findViewById(R.id.btn_photo);

        TaskConfigActivity activity = activity();
        if (activity == null) {
            return;
        }
        TaskSetWhere where = activity.getWhere();
        TaskConfigData data = activity.getData();

        // 原版 executeBindings 里 setVisibility 与 setText 的顺序
        etUsername.setText(data.username);
        etPassword.setText(data.password);
        etCaptcha.setText(data.captcha);
        etImei.setText(data.imei);
        etDeviceId.setText(data.deviceId);
        etToken.setText(data.token);

        layoutImei.setVisibility(where.isShowImei() ? View.VISIBLE : View.GONE);
        layoutCaptcha.setVisibility(where.isCaptcha() ? View.VISIBLE : View.GONE);
        btnPhoto.setVisibility(where.isUploadPic() ? View.VISIBLE : View.GONE);
        layoutDeviceId.setVisibility(where.isShowDeviceId() ? View.VISIBLE : View.GONE);
        layoutToken.setVisibility(where.isShowToken() ? View.VISIBLE : View.GONE);

        // 原版没有给「选择照片」和验证码图片写逻辑（走服务器上传/拉图），这里只挡一下点击
        btnPhoto.setOnClickListener(v -> toast("选择照片"));
    }

    /** 确认时把界面上改过的值写回数据对象，对应原版 TaskConfigActivity#N 读 binding 的顺序 */
    public void collect() {
        TaskConfigActivity activity = activity();
        if (activity == null) {
            return;
        }
        TaskConfigData data = activity.getData();
        data.username = text(etUsername);
        data.password = text(etPassword);
        data.captcha = text(etCaptcha);
        data.imei = text(etImei);
        data.deviceId = text(etDeviceId);
        data.token = text(etToken);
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

    private void toast(String text) {
        if (getContext() != null) {
            android.widget.Toast.makeText(getContext(), text, android.widget.Toast.LENGTH_SHORT).show();
        }
    }
}
