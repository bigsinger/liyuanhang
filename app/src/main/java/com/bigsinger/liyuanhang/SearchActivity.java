package com.bigsinger.liyuanhang;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.bigsinger.liyuanhang.data.ApiCallback;
import com.bigsinger.liyuanhang.data.Repository;
import com.bigsinger.liyuanhang.model.Album;
import com.bigsinger.liyuanhang.ui.FocusFrame;
import com.bigsinger.liyuanhang.ui.Ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Remote-friendly search: selectable opera terms avoid depending on an IME on televisions. */
public final class SearchActivity extends BaseTvActivity {
    private final String[][] terms = {
            {"jingju", "京剧"}, {"yuju", "豫剧"}, {"hmx", "黄梅戏"}, {"yueju", "越剧"},
            {"hbbz", "河北梆子"}, {"xiju", "锡剧"}, {"pingju", "评剧"}, {"chaoju", "潮剧"}
    };
    private final List<List<View>> rows = new ArrayList<>();
    private LinearLayout page;
    private LinearLayout results;
    private TextView resultTitle;
    private int fixedRowCount;
    private int searchRequestId;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        build();
    }

    private void build() {
        FrameLayout root = new FrameLayout(this);
        ImageView bg = new ImageView(this);
        bg.setImageResource(R.drawable.tv_background);
        bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(bg, new FrameLayout.LayoutParams(-1, -1));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setFocusable(false);
        scroll.setClipToPadding(false);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setClipChildren(false);
        page.setClipToPadding(false);
        page.setPadding(Ui.dp(this, 60), Ui.dp(this, 30), Ui.dp(this, 60), Ui.dp(this, 70));
        scroll.addView(page);
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        TextView back = Ui.button(this, "◀ 返回", 21);
        back.setOnClickListener(v -> finish());
        page.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 150), Ui.dp(this, 60)));
        rows.add(Arrays.asList(back));
        page.addView(Ui.sectionTitle(this, "搜索 · 用遥控器选择剧种"));
        for (int start = 0; start < terms.length; start += 4) {
            LinearLayout row = new LinearLayout(this);
            List<View> focus = new ArrayList<>();
            for (int i = start; i < Math.min(start + 4, terms.length); i++) {
                TextView term = Ui.button(this, terms[i][1], 26);
                final String code = terms[i][0];
                final String title = terms[i][1];
                term.setOnClickListener(v -> search(code, title));
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, Ui.dp(this, 82), 1);
                p.setMargins(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
                row.addView(term, p);
                focus.add(term);
            }
            page.addView(row);
            rows.add(focus);
        }
        resultTitle = Ui.sectionTitle(this, "请选择一个剧种");
        page.addView(resultTitle);
        results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        results.setClipChildren(false);
        results.setClipToPadding(false);
        page.addView(results);
        fixedRowCount = rows.size();
        rebuild();
    }

    private void search(String code, String title) {
        final int requestId = ++searchRequestId;
        results.removeAllViews();
        while (rows.size() > fixedRowCount) rows.remove(rows.size() - 1);
        resultTitle.setText("▶  正在搜索" + title + "…");
        Repository.get(this).albums(code, 1, 10, new ApiCallback<List<Album>>() {
            @Override public void onSuccess(List<Album> albums) {
                if (requestId != searchRequestId) return;
                resultTitle.setText("▶  " + title + " · 搜索结果");
                for (int start = 0; start < albums.size(); start += 5) {
                    LinearLayout row = new LinearLayout(SearchActivity.this);
                    List<View> focus = new ArrayList<>();
                    for (int i = start; i < Math.min(start + 5, albums.size()); i++) {
                        Album album = albums.get(i);
                        FocusFrame card = Ui.albumCard(SearchActivity.this, album, 330, 180, false);
                        card.setOnClickListener(v -> {
                            Intent intent = new Intent(SearchActivity.this, DetailActivity.class);
                            intent.putExtra("album", album);
                            startActivity(intent);
                        });
                        row.addView(card);
                        focus.add(card);
                    }
                    results.addView(row);
                    rows.add(focus);
                }
                rebuild();
            }
            @Override public void onError(String message) {
                if (requestId == searchRequestId) resultTitle.setText("搜索失败：" + message);
            }
        });
    }

    private void rebuild() {
        View focused = getCurrentFocus();
        navigator.clear();
        for (List<View> row : rows) navigator.addRow(row);
        if (focused == null || focused.getWindowToken() == null) page.post(navigator::focusFirst);
    }
}
