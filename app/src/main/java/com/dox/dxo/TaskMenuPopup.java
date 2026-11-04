package com.dox.dxo;

import android.app.Activity;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.PopupWindow;
import android.widget.TextView;

/**
 * 任务项弹出菜单，对应原版 Lyg/r。
 *
 * 原版实现要点（Lih/q#m3(TaskConfig)）：
 *   1. findViewById(android.R.id.content) 取根 ViewGroup，再 getChildAt(0) 当锚点
 *   2. inflate 布局 popup_menu（本项目对应 popup_menu.xml）
 *   3. new PopupWindow(root, WRAP_CONTENT, WRAP_CONTENT)
 *   4. setAnimationStyle(0x7f1102d5) —— 从 -100% 滑下来 300ms
 *   5. setFocusable(true) + setOutsideTouchable(true)
 *   6. showAtLocation(锚点, Gravity.CENTER, 0, 0)
 *   7. 把 Activity 窗口 alpha 压到 0.4，dismiss 时还原 1.0
 *
 * 可见性（PopupMenuBindingImpl#executeBindings 里 l 那组绑定）：
 *   · menu_more（更多设置）      ：l ? GONE : VISIBLE
 *   · menu_log / custom_name / sync：l ? VISIBLE : GONE
 *   · 打开平台一直在最下面，不受 l 影响
 *   默认 6 行：开始 / 停止 / 更改 / 删除 / 更多设置 / 打开平台
 *   点「更多设置」后：开始 / 停止 / 更改 / 删除 / 查看日志 / 自定义名称 / 配置批量改 / 打开平台
 */
final class TaskMenuPopup {

    /**
     * 菜单各项回调，落点对应原版 Lyg/r 的 I/J/L/D/F/G/H/K/E。
     * 原版这些方法内部自己 dismiss 弹窗（有的先 dismiss 再弹对话框），
     * 所以这里把 popup 一起交回去，由业务侧决定什么时候关。
     */
    interface Listener {
        /** 开始任务（yg/r#I）：成功/失败都 dismiss */
        void onStart(TaskItem item, PopupWindow popup);

        /** 停止任务（yg/r#J）：idle 也 dismiss */
        void onStop(TaskItem item, PopupWindow popup);

        /** 更改任务（yg/r#L）：dismiss 后跳 TaskConfigActivity */
        void onEdit(TaskItem item, PopupWindow popup);

        /** 删除任务（yg/r#D）：dismiss 后弹「是否删除」确认框 */
        void onDelete(TaskItem item, PopupWindow popup);

        /** 查看日志（yg/r#F）：dismiss 后跳 LoggerActivity */
        void onShowLog(TaskItem item, PopupWindow popup);

        /** 自定义名称（yg/r#H）：dismiss 后弹输入框 */
        void onRename(TaskItem item, PopupWindow popup);

        /** 配置批量改（yg/r#K）：dismiss 后弹确认框 */
        void onSyncConfig(TaskItem item, PopupWindow popup);

        /** 打开平台（yg/r#E）：先 dismiss，再按平台 openLink 决定跳转或 Toast */
        void onOpenPlatform(TaskItem item, PopupWindow popup);
    }

    private TaskMenuPopup() {
    }

    static PopupWindow show(Activity activity, TaskItem item, Listener listener) {
        ViewGroup content = activity.findViewById(android.R.id.content);
        View anchor = content.getChildAt(0);

        View root = LayoutInflater.from(activity)
                .inflate(R.layout.popup_menu, content, false);

        // 原版 yg/r#y()：String.format("%s - %s", getTitle(), getUsername())
        TextView title = root.findViewById(R.id.menu_title);
        title.setText(String.format("%s - %s", item.title, item.account));

        View rowMore = root.findViewById(R.id.menu_more);
        View rowLog = root.findViewById(R.id.menu_log);
        View rowCustomName = root.findViewById(R.id.menu_custom_name);
        View rowSync = root.findViewById(R.id.menu_sync);

        PopupWindow popup = new PopupWindow(root,
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        popup.setAnimationStyle(R.style.PopupTopInAnimation);
        popup.setFocusable(true);
        popup.setOutsideTouchable(true);
        // 原版顺序：先 show，再压暗窗口
        popup.showAtLocation(anchor, Gravity.CENTER, 0, 0);
        setWindowAlpha(activity, 0.4f);
        popup.setOnDismissListener(() -> setWindowAlpha(activity, 1.0f));

        // ---- 初始可见性：l = false ----
        applyMoreState(false, rowMore, rowLog, rowCustomName, rowSync);

        // ---- 9 个菜单项的点击 ----
        // 开始 / 停止 / 更改 / 删除：原版方法内部第一件事就是 dismiss
        root.findViewById(R.id.menu_start)
                .setOnClickListener(v -> listener.onStart(item, popup));
        root.findViewById(R.id.menu_stop)
                .setOnClickListener(v -> listener.onStop(item, popup));
        root.findViewById(R.id.menu_edit)
                .setOnClickListener(v -> listener.onEdit(item, popup));
        root.findViewById(R.id.menu_delete)
                .setOnClickListener(v -> listener.onDelete(item, popup));
        root.findViewById(R.id.menu_log)
                .setOnClickListener(v -> listener.onShowLog(item, popup));
        root.findViewById(R.id.menu_custom_name)
                .setOnClickListener(v -> listener.onRename(item, popup));
        root.findViewById(R.id.menu_sync)
                .setOnClickListener(v -> listener.onSyncConfig(item, popup));
        root.findViewById(R.id.menu_open)
                .setOnClickListener(v -> listener.onOpenPlatform(item, popup));

        // 更多设置（yg/r#G）：只把 l 置 true 再刷新绑定，不关弹窗。
        // PopupWindow 的窗口宽高本身就是 WRAP_CONTENT，子 View 换可见性后会自己重新测量。
        rowMore.setOnClickListener(v -> applyMoreState(true, rowMore, rowLog, rowCustomName, rowSync));

        return popup;
    }

    /** 对应 executeBindings 里 l 那组绑定的可见性计算 */
    private static void applyMoreState(boolean more,
                                       View rowMore, View rowLog,
                                       View rowCustomName, View rowSync) {
        rowMore.setVisibility(more ? View.GONE : View.VISIBLE);
        int sub = more ? View.VISIBLE : View.GONE;
        rowLog.setVisibility(sub);
        rowCustomName.setVisibility(sub);
        rowSync.setVisibility(sub);
    }

    /** 对应原版 Lrh/a#b(Activity, float)：改窗口 alpha 后 setAttributes */
    private static void setWindowAlpha(Activity activity, float alpha) {
        Window window = activity.getWindow();
        WindowManager.LayoutParams params = window.getAttributes();
        params.alpha = alpha;
        window.setAttributes(params);
    }
}
