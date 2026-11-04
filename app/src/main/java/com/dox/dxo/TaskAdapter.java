package com.dox.dxo;

import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.checkbox.MaterialCheckBox;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 任务列表适配器，对应原版 Lf4/g + Lf4/g$a（TaskItemLayoutBinding 的绑定逻辑）。
 * 勾选框会直接改 TaskItem.checked，再通过回调通知页面刷新「全选」状态。
 */
public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskHolder> {

    /** 对应原版 Lf4/g$b#a(View, TaskConfig)：整行点击 → 弹出任务菜单 */
    interface OnItemClickListener {
        void onItemClick(TaskItem item, View itemView);
    }

    private final List<TaskItem> items;
    private final Runnable onSelectionChanged;
    /** 可以为空：为空时整行点击不做任何事（原版 onClick 里也先判回调非空） */
    private OnItemClickListener onItemClickListener;

    public TaskAdapter(List<TaskItem> items, Runnable onSelectionChanged) {
        this.items = items;
        this.onSelectionChanged = onSelectionChanged;
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.onItemClickListener = listener;
    }

    @NonNull
    @Override
    public TaskHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task, parent, false);
        return new TaskHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskHolder holder, int position) {
        TaskItem item = items.get(position);

        holder.title.setText(item.title);
        // 原版绑的是 Ljh/a#q()：remarks 非空显示 remarks，否则显示 username
        holder.account.setText(accountText(item));

        // ---- 以下按原版 TaskItemLayoutBindingImpl#executeBindings 的顺序 ----
        // idLinearLayoutTaskLog.setVisibility(state != STOP ? VISIBLE : GONE)
        holder.logRow.setVisibility(item.state == TaskItem.STATE_STOP ? View.GONE : View.VISIBLE);
        // idTaskLog.setText(message)
        holder.log.setText(item.message == null ? "" : item.message);
        // idTaskCheck.setChecked(checked)
        holder.check.setOnCheckedChangeListener(null);
        holder.check.setChecked(item.checked);
        holder.check.setOnCheckedChangeListener((buttonView, isChecked) -> {
            item.checked = isChecked;
            // 原版 Ljh/a#u(View)：把 checked 写回数据库后重新绑定
            if (onSelectionChanged != null) {
                onSelectionChanged.run();
            }
        });
        // idTaskLog.setTextColor(state.getMessageColor())
        holder.log.setTextColor(TaskState.messageColor(item.state));
        // 平台名、账号 setTextColor(state.getViewTextStateColor())
        int textColor = TaskState.textColor(item.state);
        holder.title.setTextColor(textColor);
        holder.account.setTextColor(textColor);
        // 整行背景 state.getViewBackStateColor()
        holder.head.setBackground(new ColorDrawable(TaskState.backColor(item.state)));
        // 勾选框 setButtonTintList(ColorStateList.valueOf(文字色))（原版要求 SDK >= 21）
        holder.check.setButtonTintList(ColorStateList.valueOf(textColor));

        // 原版整行点击走 Lf4/g$a#onClick → Lf4/g$b#a(View, TaskConfig) → 弹出任务菜单
        holder.itemView.setOnClickListener(v -> {
            if (onItemClickListener != null) {
                onItemClickListener.onItemClick(item, v);
            }
        });
    }

    /**
     * 对应原版 Ljh/a#q()：remarks 为空就显示账号。
     * 列表里「账号」那一列显示的其实是这个名字，不是原始 username。
     */
    static String accountText(TaskItem item) {
        if (item == null) {
            return "";
        }
        if (item.remarks == null || item.remarks.length() == 0) {
            return item.account == null ? "" : item.account;
        }
        return item.remarks;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    /** 搜索任务按位置取条目，对应原版 f4/g#T(I) */
    public TaskItem getItem(int position) {
        if (position < 0 || position >= items.size()) {
            return null;
        }
        return items.get(position);
    }

    public List<TaskItem> getItems() {
        return items;
    }

    public int getSelectedCount() {
        int count = 0;
        for (TaskItem item : items) {
            if (item.checked) {
                count++;
            }
        }
        return count;
    }

    /** 云上传时把当前列表深拷贝出来，对应原版 Lbi/v#g(long) 取出的任务配置 */
    public List<TaskItem> snapshot() {
        List<TaskItem> copy = new ArrayList<>();
        for (TaskItem item : items) {
            if (item != null) {
                copy.add(item.copy());
            }
        }
        return copy;
    }

    /** 云下载时用备份覆盖列表，对应原版 Lih/q#T2 逐条写库后刷新 */
    public void replaceAll(List<TaskItem> source) {
        items.clear();
        if (source != null) {
            for (TaskItem item : source) {
                if (item != null) {
                    items.add(item.copy());
                }
            }
        }
        notifyDataSetChanged();
    }

    public void setAllChecked(boolean checked) {
        for (TaskItem item : items) {
            item.checked = checked;
        }
        notifyDataSetChanged();
    }

    /** 删除任务：从列表移除并刷新，对应原版 delete 后 notifyDataSetChanged */
    public void remove(TaskItem item) {
        int index = items.indexOf(item);
        if (index >= 0) {
            items.remove(index);
            notifyItemRemoved(index);
        }
    }

    /** 单条数据改了之后只刷新它自己，对应原版 binding.invalidateAll() 的效果 */
    public void refresh(TaskItem item) {
        int index = items.indexOf(item);
        if (index >= 0) {
            notifyItemChanged(index);
        }
    }

    /**
     * 原版手动排序，对应 Lf4/g#F0(true) + 比较器 Lf4/g#x0(TaskConfig, TaskConfig)。
     * 依次比较：
     * 1. state 反序（`p1.state.compareTo(p0.state)`，即接单 → 出现问题 → 关闭 → 运行 → 空闲）
     * 2. successDate 反序（新的在前），只有两边都有或都没有才继续
     * 3. findLetter 正序，两边都非空才比；一边有字母一边没有时没字母的排后面
     * 4. 全部相等返回 0
     */
    public void sortByTitle() {
        Collections.sort(items, TaskAdapter::compareTask);
        notifyDataSetChanged();
    }

    /** 对应 Lf4/g#x0，null 的处理和原版一致 */
    static int compareTask(TaskItem a, TaskItem b) {
        if (a == null && b == null) {
            return 0;
        }
        if (a == null) {
            return -1;
        }
        if (b == null) {
            return 1;
        }

        // 状态：原版是 b.state.compareTo(a.state)，所以状态大的排前面
        int stateCompare = Integer.compare(b.state, a.state);
        if (stateCompare != 0) {
            return stateCompare;
        }

        // 接单时间：原版也是 b.successDate.compareTo(a.successDate)，新的在前
        if (b.successDate != null && a.successDate != null) {
            int dateCompare = Long.compare(b.successDate, a.successDate);
            if (dateCompare != 0) {
                return dateCompare;
            }
        } else if (b.successDate == null && a.successDate != null) {
            return -1;
        } else if (b.successDate != null && a.successDate == null) {
            return 1;
        }

        // 首字母：原版先用 isEmpty 做门，再用 == null 做先后判定
        boolean aEmpty = a.findLetter == null || a.findLetter.length() == 0;
        boolean bEmpty = b.findLetter == null || b.findLetter.length() == 0;
        if (!aEmpty && !bEmpty) {
            int letterCompare = a.findLetter.compareTo(b.findLetter);
            if (letterCompare != 0) {
                return letterCompare;
            }
            // 相等时原版继续往下走 null 判定，两边都非 null，最终返回 0
        }
        // 原版这里用 == null 而不是 isEmpty，空串和 null 的处理不同
        if (a.findLetter == null && b.findLetter != null) {
            return 1;
        }
        if (a.findLetter != null && b.findLetter == null) {
            return -1;
        }

        return 0;
    }

    static class TaskHolder extends RecyclerView.ViewHolder {
        final View head;
        final View logRow;
        final MaterialCheckBox check;
        final TextView title;
        final TextView account;
        final TextView log;

        TaskHolder(@NonNull View itemView) {
            super(itemView);
            head = itemView.findViewById(R.id.task_row_head);
            logRow = itemView.findViewById(R.id.task_row_log);
            check = itemView.findViewById(R.id.task_check);
            title = itemView.findViewById(R.id.task_title);
            account = itemView.findViewById(R.id.task_account);
            log = itemView.findViewById(R.id.task_log);
        }
    }
}
