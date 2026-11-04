package com.dox.dxo;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * 首页平台网格适配器（对应原版 Lf4/b + item_home_platform）：图标 + 平台名。
 *
 * 原版 r0() 只做一件事：把 PlatformConfig#getTitle() 塞进平台名那个 TextView，
 * 点击由外部的 Lah/a$a#a(...) 处理（Intent 带 platform_pid → TaskConfigActivity），
 * 所以这里也只把点击往上抛，不在适配器里做业务。
 */
public class PlatformAdapter extends RecyclerView.Adapter<PlatformAdapter.PlatformHolder> {

    /** 对应原版 Lah/a$a#a(Lk1/a, View, int)：整格点击 → 进任务配置页 */
    interface OnPlatformClickListener {
        void onPlatformClick(PlatformData item, View itemView);
    }

    private final List<PlatformData> items = new ArrayList<>();
    private OnPlatformClickListener onPlatformClickListener;

    public PlatformAdapter(List<PlatformData> data) {
        items.addAll(data);
    }

    public void setOnPlatformClickListener(OnPlatformClickListener listener) {
        this.onPlatformClickListener = listener;
    }

    public void submit(List<PlatformData> data) {
        items.clear();
        items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PlatformHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_platform, parent, false);
        return new PlatformHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PlatformHolder holder, int position) {
        PlatformData item = items.get(position);
        holder.name.setText(item.name);
        holder.itemView.setOnClickListener(v -> {
            if (onPlatformClickListener != null) {
                onPlatformClickListener.onPlatformClick(item, v);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class PlatformHolder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView name;

        PlatformHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.platform_icon);
            name = itemView.findViewById(R.id.platform_name);
        }
    }
}
