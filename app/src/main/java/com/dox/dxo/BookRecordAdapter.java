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
 * 日常记账列表适配器（对应原版 r/z/am.xml / BookItemBinding）。
 * 列：平台名称 | 本:金额 | 佣:金额 | 删除。
 * 第一列是原版 data1（平台名称），点它进编辑页；点「本:」「佣:」切换已返/未返，
 * 颜色跟着变（绿=已返，红=未返），和原版一致。
 */
public class BookRecordAdapter extends RecyclerView.Adapter<BookRecordAdapter.Holder> {

    public interface Listener {
        void onToggleBen(BookRecord item);

        void onToggleYong(BookRecord item);

        void onDelete(BookRecord item);

        /** 原版 BookKeeping#updateRecord(View)：点第一列进编辑 */
        void onEdit(BookRecord item);
    }

    private final List<BookRecord> items = new ArrayList<>();
    private final Listener listener;

    public BookRecordAdapter(Listener listener) {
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
                .inflate(R.layout.item_book_record, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        BookRecord item = items.get(position);
        // 原版 binding_1 绑的是 getData1()，也就是平台名称
        holder.date.setText(item.platformName);
        holder.ben.setText(item.getBenText());
        holder.ben.setTextColor(item.getBenTextColor());
        holder.yong.setText(item.getYongText());
        holder.yong.setTextColor(item.getYongTextColor());
        holder.date.setOnClickListener(v -> listener.onEdit(item));
        holder.boxBen.setOnClickListener(v -> listener.onToggleBen(item));
        holder.boxYong.setOnClickListener(v -> listener.onToggleYong(item));
        holder.delete.setOnClickListener(v -> listener.onDelete(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView date;
        final TextView ben;
        final TextView yong;
        final View boxBen;
        final View boxYong;
        final View delete;

        Holder(@NonNull View itemView) {
            super(itemView);
            date = itemView.findViewById(R.id.tv_platform);
            ben = itemView.findViewById(R.id.tv_ben);
            yong = itemView.findViewById(R.id.tv_yong);
            boxBen = itemView.findViewById(R.id.box_ben);
            boxYong = itemView.findViewById(R.id.box_yong);
            delete = itemView.findViewById(R.id.btn_delete);
        }
    }
}
