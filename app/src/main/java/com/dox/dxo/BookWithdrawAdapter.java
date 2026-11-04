package com.dox.dxo;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * 提现记账列表适配器（对应原版 r/z/an.xml / BookWithdrawalItemBinding）。
 * 列：日期 | 用户名 | 金额（带已到账/未到账文字） | 删除。
 * 点金额列可切换已到账/未到账，颜色跟着变。
 */
public class BookWithdrawAdapter extends RecyclerView.Adapter<BookWithdrawAdapter.Holder> {

    public interface Listener {
        void onToggle(BookRecord item);

        void onDelete(BookRecord item);

        /** 原版 BookKeeping#updateRecord(View)：点第一列进编辑 */
        void onEdit(BookRecord item);
    }

    private final List<BookRecord> items = new ArrayList<>();
    private final Listener listener;

    public BookWithdrawAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<BookRecord> data) {
        items.clear();
        items.addAll(data);
        notifyDataSetChanged();
    }

    public List<BookRecord> getItems() {
        return items;
    }

    public void remove(BookRecord item) {
        int index = items.indexOf(item);
        if (index >= 0) {
            items.remove(index);
            notifyItemRemoved(index);
        }
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_book_withdraw, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        BookRecord item = items.get(position);
        holder.date.setText(item.date);
        holder.name.setText(item.name);
        // 提现记录的「已返/未返」在这里就是「已到账/未到账」
        holder.price.setText(item.getBenText());
        holder.price.setTextColor(item.getBenTextColor());
        // 原版 BookWithdrawalItemBinding 的第一列也绑了 updateRecord
        holder.date.setOnClickListener(v -> listener.onEdit(item));
        holder.boxPrice.setOnClickListener(v -> listener.onToggle(item));
        holder.delete.setOnClickListener(v -> listener.onDelete(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView date;
        final TextView name;
        final TextView price;
        final View boxPrice;
        final View delete;

        Holder(@NonNull View itemView) {
            super(itemView);
            date = itemView.findViewById(R.id.tv_date);
            name = itemView.findViewById(R.id.tv_name);
            price = itemView.findViewById(R.id.tv_price);
            boxPrice = itemView.findViewById(R.id.box_price);
            delete = itemView.findViewById(R.id.btn_delete);
        }
    }
}
