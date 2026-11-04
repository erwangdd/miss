package com.dox.dxo;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

/**
 * 我的页面：会员信息、充值 / 推广菜单、提醒与系统设置、退出账号。
 */
public class MyFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_my, container, false);

        bindUserInfo(root);

        // 「卡密充值」：对应原版 Lch/e#I2 + r/z/b5.xml + Leh/a
        root.findViewById(R.id.row_card).setOnClickListener(v -> showCardDialog());

        // 「在线充值」：原版点击后先弹「温馨提示」，点「已知晓」用浏览器打开充值网页
        root.findViewById(R.id.row_online).setOnClickListener(v -> showOnlineTipDialog());

        // 「提醒设置」：对应原版 NotificationConfigActivity（原版菜单文字叫「通知设置」）
        root.findViewById(R.id.row_remind).setOnClickListener(v ->
                startActivity(new android.content.Intent(getActivity(), NotificationConfigActivity.class)));

        // 原版「系统设置」里的缓存清理 / 退出登陆，这里先做退出
        root.findViewById(R.id.row_settings).setOnClickListener(v ->
                startActivity(new android.content.Intent(getActivity(), SystemConfigActivity.class)));

        toastOnClick(root.findViewById(R.id.row_download), "下载地址已复制");
        toastOnClick(root.findViewById(R.id.row_version), "检查更新");
        return root;
    }

    /**
     * 头部资料，数据来自登录接口（对应原版 ch/h 的 x() / s() / u() / v() / w()）。
     *
     * 原版 FragmentPageMyBindingImpl#executeBindings 的绑定关系（逐条核对字节码）：
     *   mboundView2  (用户名那一行)  ← h#x()
     *   mboundView3  (到期时间)      ← h#s()
     *   txtJifen     (推广积分)      ← h#u()
     *   txtYqm       (邀请码)        ← h#v()
     *   mboundView16 (应用版本)      ← h#w()
     * 这五个都是 native 方法，拿到的就是登录接口下发的数据，本项目从 LoginStore 里取。
     *
     * 注意：到期时间只显示日期部分（原版真机显示「2024-07-06」，
     * 接口下发的原始值是「2024-07-06 11:42:40」）。
     */
    private void bindUserInfo(View root) {
        String userName = LoginStore.userName(requireContext());
        ((TextView) root.findViewById(R.id.tv_user_name))
                .setText("用户名：" + (TextUtils.isEmpty(userName) ? "" : userName));

        ((TextView) root.findViewById(R.id.tv_expire))
                .setText("到期时间：" + shortDate(LoginStore.expireTime(requireContext())));

        String score = LoginStore.scoreText(requireContext());
        ((TextView) root.findViewById(R.id.tv_points))
                .setText(TextUtils.isEmpty(score) ? "0" : score);

        String invite = LoginStore.invitationCode(requireContext());
        ((TextView) root.findViewById(R.id.tv_invite_code))
                .setText(TextUtils.isEmpty(invite) ? "" : invite);

        ((TextView) root.findViewById(R.id.tv_version))
                .setText("当前版本：" + versionName());
    }

    /** 把「2024-07-06 11:42:40」截成「2024-07-06」；本来就是纯日期则原样返回。 */
    private static String shortDate(String expire) {
        if (TextUtils.isEmpty(expire)) {
            return "";
        }
        String s = expire.trim();
        int space = s.indexOf(' ');
        return space > 0 ? s.substring(0, space) : s;
    }

    /** 对应原版取 PackageInfo.versionName（「我的」页显示「当前版本：2.0.210」）。 */
    private String versionName() {
        try {
            return requireContext().getPackageManager()
                    .getPackageInfo(requireContext().getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * 卡密充值弹窗，对应原版 com.xiao.jun.ui.main.my.card 的 DialogViewCard：
     *   - 标题「卡密（充值成功后要重新登陆）」
     *   - 输入框 hint「请输入卡密信息」，按钮文案「充 \t 值」
     *   - 点按钮后原版先校验卡密长度必须为 32 位（trim 后），
     *     不满足直接关掉弹窗；满足则请求服务器。
     * 本项目没有服务器，保持「不满足关窗、满足提示成功」的原版交互。
     */
    private void showCardDialog() {
        View content = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_view_card, null);
        EditText etCard = content.findViewById(R.id.et_card);
        Button btnRecharge = content.findViewById(R.id.btn_recharge);
        btnRecharge.setText("充 \t 值");

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("卡密（充值成功后要重新登陆）")
                .setView(content)
                .create();

        btnRecharge.setOnClickListener(v -> {
            String card = etCard.getText() == null ? "" : etCard.getText().toString();
            if (!TextUtils.isEmpty(card) && card.trim().length() == 32) {
                // 原版这里调 Ln4/h1#W1(card, callback) 请求服务器
                Toast.makeText(requireContext(), "充值成功（请重新登陆）", Toast.LENGTH_SHORT).show();
            }
            dialog.dismiss();
        });

        dialog.show();
    }

    /**
     * 「在线充值」：对应原版 Lch/e 里点「在线充值」分支。
     * 原版行为（真机实测 + smali 核对）：
     *   1. 弹一个系统 AlertDialog：标题「温馨提示」，正文两行；
     *   2. 只有一个按钮「已知晓」（android:id/button2，即 setNegativeButton），
     *      点外部或返回键都不会关掉；
     *   3. 点「已知晓」后 dismiss，然后用 Intent.ACTION_VIEW 打开系统浏览器。
     * 原版 URL 形如 https://<baseHost>.kehons.xyz/order/?token=<用户名>_<baseHost>，
     * 其中 baseHost 由服务器下发（本机实测为 32 位 hex），这里没有服务器，直接写死。
     */
    private static final String ONLINE_URL =
            "https://4bc052b7f62f48d7a3f08fc517daffbd.kehons.xyz/order/"
                    + "?token=19987931687_4bc052b7f62f48d7a3f08fc517daffbd";

    private void showOnlineTipDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle("温馨提示")
                .setMessage("充值成功后【退出重新登陆】到期时间才会更新\n"
                        + "十分钟未到账请联系客服，如客服不在线请耐心等待！")
                .setNegativeButton("已知晓", (dialog, which) -> openBrowser(ONLINE_URL))
                .setCancelable(false)
                .show();
    }

    private void openBrowser(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            // 设备上没有可用浏览器（原版也会崩在这里，这里给个提示更友好）
            Toast.makeText(requireContext(), "没有可用的浏览器", Toast.LENGTH_SHORT).show();
        }
    }

    private void toastOnClick(View view, String text) {
        if (view == null) {
            return;
        }
        view.setOnClickListener(v ->
                Toast.makeText(getContext(), text + "（后续接入）", Toast.LENGTH_SHORT).show());
    }
}
