package com.dox.dxo;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;

import java.util.ArrayList;
import java.util.List;

/**
 * 平台余额列表适配器，对应原版 Llh/a（RecyclerView 适配器）+ Lmh/b（每行的 ViewModel）。
 *
 * 每行按钮的文字与可用状态完全照 Lmh/b#r() 的三个分支：
 *   1. 任务状态 == RUN          → 「查询中」，不可点（mh/b#j = false）
 *   2. 余额 != -1（查过了）     → 「已查询」，不可点（mh/b#j = false）
 *   3. 其余（还没查）           → 「查 询」（中间有空格），可点（mh/b#j = true）
 * 文字颜色照 BindingImpl：enabled ? -1(白) : -0x777778(灰)。
 * 余额列照 Lmh/b#q()：小于 0 时按 0 显示，再用 String.valueOf(double) 转文本（所以是 "0.0"）。
 */
public class BalanceAdapter extends RecyclerView.Adapter<BalanceAdapter.Holder> {

    /** 原版 Lmh/b#j 置灰时用的颜色 -0x777778 */
    private static final int COLOR_DISABLED = 0xFF888888;

    public interface Listener {
        /** 点了某行的查询按钮（原版 mh/b#w → mh/a$a#L → m1） */
        void onQueryRow(BalanceItem item);

        /** 勾选状态变化（原版 mh/b#x(Z) → setQuerySelection） */
        void onCheckChanged(BalanceItem item, boolean checked);
    }

    private final List<BalanceItem> items;
    private final Listener listener;

    public BalanceAdapter(List<BalanceItem> data, Listener listener) {
        this.items = new ArrayList<>(data);
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_balance_query, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        BalanceItem item = items.get(position);
        holder.platform.setText(item.platform);
        holder.username.setText(item.username);

        // 原版 q()：未查询（-1）按 0 显示，String.valueOf(double) → "0.0"
        holder.balance.setText(String.valueOf(item.displayBalance()));

        boolean running = item.getState() == TaskItem.STATE_RUN;
        boolean queried = item.hasBalance();
        boolean enabled = !running && !queried;

        holder.query.setText(running ? "查询中" : (queried ? "已查询" : "查 询"));
        holder.query.setEnabled(enabled);
        holder.query.setTextColor(enabled ? Color.WHITE : COLOR_DISABLED);

        // 复选框：先解绑再设值，避免复用时把旧监听带过来误触发
        holder.check.setOnCheckedChangeListener(null);
        holder.check.setChecked(item.isChecked());
        holder.check.setOnCheckedChangeListener((buttonView, isChecked) -> {
            item.setChecked(isChecked);
            if (listener != null) {
                listener.onCheckChanged(item, isChecked);
            }
        });

        holder.query.setOnClickListener(v -> {
            if (listener != null) {
                listener.onQueryRow(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public List<BalanceItem> getItems() {
        return items;
    }

    /** 整表刷新，对应原版 Llh/a 的 notifyDataSetChanged() */
    public void refreshAll() {
        notifyDataSetChanged();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final MaterialCheckBox check;
        final TextView platform;
        final TextView username;
        final TextView balance;
        final MaterialButton query;

        Holder(@NonNull View itemView) {
            super(itemView);
            check = itemView.findViewById(R.id.cb_item);
            platform = itemView.findViewById(R.id.tv_platform);
            username = itemView.findViewById(R.id.tv_username);
            balance = itemView.findViewById(R.id.tv_balance);
            query = itemView.findViewById(R.id.btn_row_query);
        }
    }
}
