package com.dox.dxo;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.checkbox.MaterialCheckBox;

/**
 * 任务配置 · 任务内容段，对应原版 Lai/e + Lzh/b + r/z/bj.xml。
 *
 * executeBindings 的可见性（true → 显示，false → 隐藏）：
 *   huofan   (货返) ← where.isGive()
 *   liulandan(浏览) ← where.isBrowse()
 *   shenhe   (审核) ← where.isAudit()
 *   taskType (类型) ← where.isType()
 *
 * 勾选值：
 *   huofandanYes/No ← setting.isGive()，liulandanYes/No ← isBrowse()，shenhedanYes/No ← isAudit()
 *   4 个 CheckBox ← Lzh/b 的 x()淘宝 / v()京东 / u()抖音 / w()拼多多
 *   （Lzh/b 字段：h=淘宝 i=京东 j=拼多多 k=抖音，A/B/C/z 分别写 i/j/h/k）
 *
 * 原版 B2 里还有一段「新建任务时四个类型全勾上、编辑时按 setting.getPlatforms() 回填」，
 * 本项目把类型直接存在 TaskConfigData 的四个 boolean 上，等价于后者。
 */
public class TaskContentFragment extends Fragment {

    private View layoutBrowse;
    private View layoutAudit;
    private View layoutGive;
    private View layoutType;
    private RadioButton rbBrowseAccept;
    private RadioButton rbBrowseRefuse;
    private RadioButton rbAuditAccept;
    private RadioButton rbAuditRefuse;
    private RadioButton rbGiveAccept;
    private RadioButton rbGiveRefuse;
    private MaterialCheckBox cbTaobao;
    private MaterialCheckBox cbJd;
    private MaterialCheckBox cbDouyin;
    private MaterialCheckBox cbPdd;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_task_content_state, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        layoutBrowse = view.findViewById(R.id.layout_browse);
        layoutAudit = view.findViewById(R.id.layout_audit);
        layoutGive = view.findViewById(R.id.layout_give);
        layoutType = view.findViewById(R.id.layout_type);

        rbBrowseAccept = view.findViewById(R.id.rb_browse_accept);
        rbBrowseRefuse = view.findViewById(R.id.rb_browse_refuse);
        rbAuditAccept = view.findViewById(R.id.rb_audit_accept);
        rbAuditRefuse = view.findViewById(R.id.rb_audit_refuse);
        rbGiveAccept = view.findViewById(R.id.rb_give_accept);
        rbGiveRefuse = view.findViewById(R.id.rb_give_refuse);
        cbTaobao = view.findViewById(R.id.cb_type_taobao);
        cbJd = view.findViewById(R.id.cb_type_jd);
        cbDouyin = view.findViewById(R.id.cb_type_douyin);
        cbPdd = view.findViewById(R.id.cb_type_pdd);

        TaskConfigActivity activity = activity();
        if (activity == null) {
            return;
        }
        TaskSetWhere where = activity.getWhere();
        TaskConfigData data = activity.getData();

        layoutGive.setVisibility(where.isGive() ? View.VISIBLE : View.GONE);
        layoutBrowse.setVisibility(where.isBrowse() ? View.VISIBLE : View.GONE);
        layoutAudit.setVisibility(where.isAudit() ? View.VISIBLE : View.GONE);
        layoutType.setVisibility(where.isType() ? View.VISIBLE : View.GONE);

        rbGiveAccept.setChecked(data.give);
        rbGiveRefuse.setChecked(!data.give);
        rbBrowseAccept.setChecked(data.browse);
        rbBrowseRefuse.setChecked(!data.browse);
        rbAuditAccept.setChecked(data.audit);
        rbAuditRefuse.setChecked(!data.audit);

        cbTaobao.setChecked(data.typeTaobao);
        cbJd.setChecked(data.typeJd);
        cbDouyin.setChecked(data.typeDouyin);
        cbPdd.setChecked(data.typePdd);
    }

    public void collect() {
        TaskConfigActivity activity = activity();
        if (activity == null) {
            return;
        }
        TaskConfigData data = activity.getData();
        data.give = rbGiveAccept.isChecked();
        data.browse = rbBrowseAccept.isChecked();
        data.audit = rbAuditAccept.isChecked();
        data.typeTaobao = cbTaobao.isChecked();
        data.typeJd = cbJd.isChecked();
        data.typeDouyin = cbDouyin.isChecked();
        data.typePdd = cbPdd.isChecked();
    }

    private TaskConfigActivity activity() {
        if (getActivity() instanceof TaskConfigActivity) {
            return (TaskConfigActivity) getActivity();
        }
        return null;
    }
}
