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
 * 对应原版 Lrh/a：任务页的「温馨提示」二次确认弹窗。
 *
 * 原版实现要点（Lrh/a#c）：
 *   1. findViewById(android.R.id.content) 取根 ViewGroup，再 getChildAt(0) 当锚点
 *   2. inflate 布局 popup_inquiry_alert（本项目对应 dialog_confirm.xml）
 *   3. new PopupWindow(root, WRAP_CONTENT, WRAP_CONTENT)
 *   4. setAnimationStyle(0x7f1102d5) —— 从 -100% 滑下来 300ms
 *   5. setFocusable(true) + setOutsideTouchable(true)
 *   6. showAtLocation(锚点, Gravity.CENTER, 0, 0)
 *   7. 把 Activity 窗口 alpha 压到 0.4，dismiss 时还原 1.0
 *
 * 注意：点「确定」时原版不关弹窗，要等请求回调里才 dismiss（见 TaskFragment）。
 */
final class TipPopup {

    /** 对应原版 Lsh/a$a：确认回调，把 PopupWindow 交回去，方便在回调里关掉它 */
    interface OnConfirm {
        void onConfirm(PopupWindow popup);
    }

    private TipPopup() {
    }

    static PopupWindow show(Activity activity, String message, OnConfirm onConfirm) {
        ViewGroup content = activity.findViewById(android.R.id.content);
        View anchor = content.getChildAt(0);

        View root = LayoutInflater.from(activity)
                .inflate(R.layout.dialog_confirm, content, false);
        TextView tvMessage = root.findViewById(R.id.tv_message);
        tvMessage.setText(message);

        PopupWindow popup = new PopupWindow(root,
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        popup.setAnimationStyle(R.style.PopupTopInAnimation);
        popup.setFocusable(true);
        popup.setOutsideTouchable(true);
        // 原版顺序：先 show，再压暗窗口
        popup.showAtLocation(anchor, Gravity.CENTER, 0, 0);
        setWindowAlpha(activity, 0.4f);
        popup.setOnDismissListener(() -> setWindowAlpha(activity, 1.0f));

        // 原版 Lsh/a#s：取消直接 dismiss
        root.findViewById(R.id.btn_cancel).setOnClickListener(v -> popup.dismiss());
        // 原版 Lsh/a#r：确定把 popup 交给业务回调，弹窗本身不在这里关
        root.findViewById(R.id.btn_confirm).setOnClickListener(v -> {
            if (onConfirm != null) {
                onConfirm.onConfirm(popup);
            }
        });

        return popup;
    }

    /** 对应原版 Lrh/a#b(Activity, float)：改窗口 alpha 后 setAttributes */
    private static void setWindowAlpha(Activity activity, float alpha) {
        Window window = activity.getWindow();
        WindowManager.LayoutParams params = window.getAttributes();
        params.alpha = alpha;
        window.setAttributes(params);
    }
}
