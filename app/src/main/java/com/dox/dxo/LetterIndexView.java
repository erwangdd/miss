package com.dox.dxo;

import android.content.Context;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

/**
 * 任务页右侧的字母索引条（对应原版的 LetterList 右侧索引）。
 * 目前只负责显示和选中态，跳转逻辑后面再接。
 */
public class LetterIndexView extends LinearLayout {

    private static final String[] LETTERS = {
            "顶", "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M",
            "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z", "#"
    };

    private OnLetterSelectedListener listener;
    private int selectedIndex = -1;

    public interface OnLetterSelectedListener {
        void onLetterSelected(String letter);
    }

    public LetterIndexView(Context context) {
        this(context, null);
    }

    public LetterIndexView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_VERTICAL);

        int pad = dp(2);
        for (int i = 0; i < LETTERS.length; i++) {
            final int index = i;
            TextView tv = new TextView(context);
            tv.setText(LETTERS[i]);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(pad, 0, pad, 0);
            tv.setTextColor(0x5F000000);
            LayoutParams lp = new LayoutParams(
                    LayoutParams.MATCH_PARENT, 0, 1f);
            tv.setLayoutParams(lp);
            tv.setOnClickListener(v -> select(index));
            addView(tv);
        }
    }

    private void select(int index) {
        selectedIndex = index;
        refreshColors();
        if (listener != null) {
            listener.onLetterSelected(LETTERS[index]);
        }
    }

    private void refreshColors() {
        int normal = 0x5F000000;
        int active = ContextCompat.getColor(getContext(), R.color.primary);
        for (int i = 0; i < getChildCount(); i++) {
            ((TextView) getChildAt(i)).setTextColor(i == selectedIndex ? active : normal);
        }
    }

    public void setOnLetterSelectedListener(OnLetterSelectedListener l) {
        this.listener = l;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
