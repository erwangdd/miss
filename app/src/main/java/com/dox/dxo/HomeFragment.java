package com.dox.dxo;

import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator;

import java.util.ArrayList;
import java.util.List;

/**
 * 首页：搜索平台 + 四列网格（对应原版 r/z/bd.xml）。
 *
 * 显示规则和原版 FragmentPageHomeBindingImpl#executeBindings 一致：
 *   有搜索结果        -> 显示四列平台网格，引导图 + 提示文字 GONE
 *   没有搜索结果      -> 网格 GONE，显示引导图 + 提示文字
 *
 * 搜索规则照抄原版 Lah/a#onTextChanged：
 *   1. 每次先清空结果列表
 *   2. TextUtils.isEmpty(text) 或 text == "" 时不做匹配（结果为空 -> 空状态）
 *   3. 否则逐条平台判断：
 *        a. getSearch().split("\\|") 每段 toLowerCase().contains(text.toLowerCase())
 *        b. getTitle().contains(text)              <- 大小写敏感
 *        c. getPlatform().toLowerCase().contains(text.toLowerCase())
 *      任意一条成立且结果里还没有它就加进去
 *   4. notifyDataSetChanged()
 */
public class HomeFragment extends Fragment {

    /** 原版 Lf4/b#s0 里 GridLayoutManager(ctx, 4) 的 4 */
    private static final int SPAN_COUNT = 4;
    /** 原版 Lf4/b#s0 里算 gutter 用的 80dp */
    private static final float ITEM_HORIZONTAL_SPACE_DP = 80f;
    /** 原版 Lf4/c#e 里行间距 10dp */
    private static final int ROW_SPACE_DP = 10;

    private PlatformAdapter adapter;
    private RecyclerView list;
    private ImageView emptyImage;
    private android.widget.TextView emptyHint;
    /** 原版 Lah/b#i：搜索框回填串，由 binding 的 text watcher 写入 */
    private String searchText = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_home, container, false);

        emptyHint = root.findViewById(R.id.empty_hint);
        emptyImage = root.findViewById(R.id.empty_image);

        list = root.findViewById(R.id.platform_list);
        adapter = new PlatformAdapter(new ArrayList<>());
        // 原版 Lah/a$a#a(Lk1/a, View, int)：取到 PlatformConfig，Intent 带 platform_pid
        // 跳 TaskConfigActivity，并且不 finish 首页
        adapter.setOnPlatformClickListener((item, itemView) -> {
            if (getActivity() != null) {
                TaskConfigActivity.startNewPlatform(getActivity(), item, TaskStore.get());
            }
        });
        // 原版 Lah/a#y2：adapter.s0(ctx, recyList)（布局、间距、动画）→ adapter.o0(点击) → setAdapter
        setupGrid();
        list.setAdapter(adapter);

        EditText search = root.findViewById(R.id.search_input);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                // 原版 binding 的 text watcher（FragmentPageHomeBindingImpl$1#onChange）
                // 先把当前文本回写给 Lah/b#v(String)，再由 Lah/a#onTextChanged 做搜索
                searchText = s == null ? "" : s.toString();
                search(searchText);
            }
        });

        // 原版 Lah/b#s(View)：
        //   if (!TextUtils.isEmpty(i) && i.equalsIgnoreCase("88888888"))
        //       Lbi/c0#g(app, "showWithdrawal", "show");
        //       Toast.makeText(app, "已开启提现功能", 0).show();
        //   然后照常回调 Lah/a#m() 进新增平台页（调试彩蛋，不影响正常流程）
        root.findViewById(R.id.btn_add_platform).setOnClickListener(v -> {
            if (!TextUtils.isEmpty(searchText) && "88888888".equalsIgnoreCase(searchText)) {
                Toast.makeText(requireContext(), "已开启提现功能", Toast.LENGTH_SHORT).show();
            }
            startActivity(new Intent(requireContext(), AddPlatformActivity.class));
        });

        // 原版 y2() 每次重建都清空列表重新搜索，这里同样先跑一遍空关键字
        search("");
        return root;
    }

    /** 对应原版 Lf4/b#s0(Context, RecyclerView) */
    private void setupGrid() {
        GridLayoutManager manager = new GridLayoutManager(requireContext(), SPAN_COUNT);
        list.addItemDecoration(new GridSpaceDecoration(requireContext()));
        // 原版 Lf4/b#s0 里还调了 LinearLayoutManager#G2(true) 和 RecyclerView$o#z1(true)。
        // G2 在 GridLayoutManager 上会抛 UnsupportedOperationException（"does not support stack from end"），
        // 说明它在本版本里不是 setStackFromEnd，这里只保留能确认的 setSmoothScrollbarEnabled。
        manager.setSmoothScrollbarEnabled(true);
        list.setNestedScrollingEnabled(false);
        list.setHasFixedSize(true);
        list.setLayoutManager(manager);

        // 原版：ItemAnimator 若是 SimpleItemAnimator / DefaultItemAnimator 就关掉 change 动画
        // （DefaultItemAnimator 是 SimpleItemAnimator 的子类，一个判断就够）
        RecyclerView.ItemAnimator animator = list.getItemAnimator();
        if (animator instanceof SimpleItemAnimator) {
            ((SimpleItemAnimator) animator).setSupportsChangeAnimations(false);
        }
    }

    /**
     * 对应原版 Lf4/c（Lk1/a 的间距装饰器）：
     *   position % 4 == 0 -> left = 0，否则 left = gutter
     *   position >= 4     -> top = 10dp，否则 top = 0
     * gutter = (屏宽 - 80dp * 4) / 8，即 Lf4/b#s0 里算出来的那个值。
     */
    private static class GridSpaceDecoration extends RecyclerView.ItemDecoration {

        private final int gutter;
        private final int rowSpace;

        GridSpaceDecoration(@NonNull android.content.Context ctx) {
            // 屏宽取整个 display 的 widthPixels（原版 Lbi/b0#a）
            int widthPixels = ctx.getResources().getDisplayMetrics().widthPixels;
            int eightyDp = dp(ctx, ITEM_HORIZONTAL_SPACE_DP);
            gutter = (widthPixels - eightyDp * SPAN_COUNT) / (SPAN_COUNT * 2);
            rowSpace = dp(ctx, ROW_SPACE_DP);
        }

        private static int dp(android.content.Context ctx, float value) {
            return (int) (value * ctx.getResources().getDisplayMetrics().density + 0.5f);
        }

        @Override
        public void getItemOffsets(@NonNull Rect outRect, @NonNull View view,
                                   @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
            int position = parent.getChildAdapterPosition(view);
            if (position == RecyclerView.NO_POSITION) {
                return;
            }
            int column = position % SPAN_COUNT;
            outRect.left = column == 0 ? 0 : gutter;
            outRect.top = position >= SPAN_COUNT ? rowSpace : 0;
        }
    }

    /** 对应原版 Lah/a#T0（onDestroyView）：解绑、清空列表，本项目再顺手清掉搜索缓存 */
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (list != null) {
            list.setAdapter(null);
        }
        adapter = null;
        list = null;
        emptyImage = null;
        emptyHint = null;
        searchText = "";
    }

    /**
     * 对应原版 Lah/a#onTextChanged(CharSequence, int, int, int) + Lah/b#r() 的状态机。
     * 返回值在这里没用上，改为直接刷新显示。
     */
    private void search(String keyword) {
        // 原版：service.i.L().clear()
        List<PlatformData> result = new ArrayList<>();

        // 原版：TextUtils.isEmpty(text) 或 text == "" 时不匹配
        if (!TextUtils.isEmpty(keyword) && !"".equals(keyword)) {
            String lower = keyword.toLowerCase();
            for (PlatformData item : PlatformData.getAll()) {
                if (!item.matches(keyword, lower)) {
                    continue;
                }
                if (!result.contains(item)) {
                    result.add(item);
                }
            }
        }

        // 原版：service.i.j() -> notifyDataSetChanged()
        adapter.submit(result);

        // 原版 binding：有结果 -> 网格可见、图和文字 GONE；无结果 -> 反过来
        boolean hasResult = !result.isEmpty();
        list.setVisibility(hasResult ? View.VISIBLE : View.GONE);
        emptyImage.setVisibility(hasResult ? View.GONE : View.VISIBLE);
        emptyHint.setVisibility(hasResult ? View.GONE : View.VISIBLE);
    }
}
