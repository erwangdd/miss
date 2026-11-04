package com.dox.dxo;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * 接单记录列表适配器，对应原版 Lph/a + Lph/a$a + ItemTodayRecordLayoutBindingImpl#executeBindings。
 *
 * 原版列顺序（由 ItemTodayRecordLayoutBindingImpl 的 rebind 顺序反推）：
 *   binding_1 → 平台名（15sp bold、居中、单行）
 *   binding_2 → 账号（14sp）
 *   binding_3 → 接单时间 HH:mm:ss（14sp、居中）
 *   binding_4 → 「详情」，remarks 为空时整块 GONE
 *   binding_5 → 「删除」
 */
public class TodayRecordAdapter extends RecyclerView.Adapter<TodayRecordAdapter.Holder> {

    public interface Listener {
        /** 对应 TodaySuccessRecordInfo#onDetailClick */
        void onDetail(TodayRecord item);

        /** 对应 TodaySuccessRecordInfo#onClick */
        void onDelete(TodayRecord item);
    }

    /** 原版把 ViewModel 里的 List 直接交给 adapter（同一个引用），删完两边同步 */
    private final List<TodayRecord> items;
    private final Listener listener;

    public TodayRecordAdapter(List<TodayRecord> data, Listener listener) {
        items = data;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_today_record, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        TodayRecord item = items.get(position);
        holder.platform.setText(item.platformName);
        holder.username.setText(item.username);
        holder.time.setText(item.getTime());
        // binding_4 的可见性：remarks 为空 → GONE
        holder.detail.setVisibility(item.remarks.isEmpty() ? View.GONE : View.VISIBLE);
        holder.detail.setOnClickListener(v -> listener.onDetail(item));
        holder.delete.setOnClickListener(v -> listener.onDelete(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    /**
     * 对应 Lk1/a#e0(Object)：从数据源里移掉这一条，然后 notifyDataSetChanged。
     * 原版删完不会重算顶部「当日接单：N」那行文字，这里保持一致。
     */
    public void remove(TodayRecord item) {
        items.remove(item);
        notifyDataSetChanged();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final AppCompatTextView platform;
        final AppCompatTextView username;
        final AppCompatTextView time;
        final TextView detail;
        final TextView delete;

        Holder(@NonNull View itemView) {
            super(itemView);
            platform = itemView.findViewById(R.id.tv_platform);
            username = itemView.findViewById(R.id.tv_username);
            time = itemView.findViewById(R.id.tv_time);
            detail = itemView.findViewById(R.id.tv_detail);
            delete = itemView.findViewById(R.id.tv_delete);
        }
    }
}
