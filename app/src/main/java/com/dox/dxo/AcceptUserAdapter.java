package com.dox.dxo;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.checkbox.MaterialCheckBox;

import java.util.List;

/**
 * 接单买号的两列复选框列表，对应原版 Lf4/a（TaskItemLayoutBinding 的买号 adapter）。
 * 原版用 GridLayoutManager(ctx, 2)，勾选回调 Lzh/g#s() 只把 checked 写回实体。
 */
public class AcceptUserAdapter extends RecyclerView.Adapter<AcceptUserAdapter.Holder> {

    private final List<TaskConfigData.AcceptUser> users;

    public AcceptUserAdapter(List<TaskConfigData.AcceptUser> users) {
        this.users = users;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_accept_user, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        TaskConfigData.AcceptUser user = users.get(position);
        // 原版绑的是 Lzh/g#r() 拼出的「(淘宝)昵称」
        holder.checkBox.setText(user.display());
        holder.checkBox.setOnCheckedChangeListener(null);
        holder.checkBox.setChecked(user.checked);
        holder.checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> user.checked = isChecked);
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final MaterialCheckBox checkBox;

        Holder(@NonNull View itemView) {
            super(itemView);
            checkBox = itemView.findViewById(R.id.tv_upper);
        }
    }
}
