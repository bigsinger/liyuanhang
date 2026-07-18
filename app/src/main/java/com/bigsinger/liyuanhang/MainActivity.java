package com.bigsinger.liyuanhang;

import android.content.Intent;
import android.graphics.Color;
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
import com.bigsinger.liyuanhang.ui.ImageLoader;
import com.bigsinger.liyuanhang.ui.Ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class MainActivity extends BaseTvActivity {
    private static final String[][] SECTIONS = {
            {"yuju", "豫剧"}, {"jingju", "京剧"}, {"hbbz", "河北梆子"},
            {"yueju", "越剧"}, {"hmx", "黄梅戏"}, {"xiju", "锡剧"}
    };
    private final List<List<View>> navigationRows = new ArrayList<>();
    private Repository repository;
    private LinearLayout page;
    private ScrollView scroll;
    private TextView loading;
    private TextView vipButton;
    private final List<TextView> tabs = new ArrayList<>();
    private View focusAfterRebuild;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repository = Repository.get(this);
        buildShell();
        showFeatured(2, false);
        repository.refreshAuthorization(new ApiCallback<Boolean>() {
            @Override public void onSuccess(Boolean value) { updateVipButton(); }
            @Override public void onError(String message) { updateVipButton(); }
        });
    }

    private void buildShell() {
        FrameLayout root = new FrameLayout(this);
        ImageView background = new ImageView(this);
        background.setImageResource(R.drawable.tv_background);
        background.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(background, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setSmoothScrollingEnabled(true);
        scroll.setFocusable(false);
        scroll.setClipToPadding(false);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setClipChildren(false);
        page.setClipToPadding(false);
        page.setPadding(Ui.dp(this, 48), Ui.dp(this, 20), Ui.dp(this, 48), Ui.dp(this, 64));
        scroll.addView(page, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
    }

    private void buildHeaderAndTabs(int activeTab, boolean restoreTabFocus) {
        navigationRows.clear();
        page.removeAllViews();
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView edit = Ui.button(this, "剧种编辑", 18);
        edit.setOnClickListener(v -> message("剧种栏目已按电视端常用顺序排列"));
        header.addView(edit, new LinearLayout.LayoutParams(Ui.dp(this, 140), Ui.dp(this, 54)));
        TextView user = Ui.button(this, "♙  " + shortUserId(), 18);
        user.setOnClickListener(v -> showMine(1, true));
        LinearLayout.LayoutParams userParams = new LinearLayout.LayoutParams(Ui.dp(this, 460), Ui.dp(this, 54));
        userParams.setMargins(Ui.dp(this, 16), 0, 0, 0);
        header.addView(user, userParams);
        vipButton = Ui.button(this, repository.hasFullPlaybackAccess()
                ? "Ⅴ 完整播放已启用" : "Ⅴ 限时低价开通会员", 18);
        vipButton.setTextColor(getResources().getColor(R.color.gold));
        vipButton.setOnClickListener(v -> message(repository.authorizationLabel()));
        LinearLayout.LayoutParams vipParams = new LinearLayout.LayoutParams(Ui.dp(this, 300), Ui.dp(this, 54));
        vipParams.setMargins(Ui.dp(this, 16), 0, 0, 0);
        header.addView(vipButton, vipParams);
        TextView settings = Ui.button(this, "⚙ 设置", 18);
        settings.setOnClickListener(v -> message("当前版本 " + BuildConfig.VERSION_NAME + " · 遥控器模式"));
        LinearLayout.LayoutParams settingParams = new LinearLayout.LayoutParams(Ui.dp(this, 140), Ui.dp(this, 54));
        settingParams.setMargins(Ui.dp(this, 16), 0, 0, 0);
        header.addView(settings, settingParams);
        View spacer = new View(this);
        header.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.liyuanhang_logo);
        logo.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        header.addView(logo, new LinearLayout.LayoutParams(Ui.dp(this, 150), Ui.dp(this, 58)));
        page.addView(header, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 64)));
        navigationRows.add(Arrays.asList(edit, user, vipButton, settings));

        String[] labels = {"⌕ 搜索", "我的", "精选", "精心策划", "4K剧院", "豫剧", "枣梆", "黄梅戏", "越剧", "京剧"};
        String[] codes = {"search", "mine", "featured", "featured", "featured", "yuju", "zaobang", "hmx", "yueju", "jingju"};
        LinearLayout tabRow = new LinearLayout(this);
        tabRow.setGravity(Gravity.CENTER);
        tabs.clear();
        for (int i = 0; i < labels.length; i++) {
            TextView tab = Ui.button(this, labels[i], 23);
            final String code = codes[i];
            final int index = i;
            tab.setOnClickListener(v -> {
                selectTab(index);
                if ("search".equals(code)) startActivity(new Intent(this, SearchActivity.class));
                else if ("mine".equals(code)) showMine(index, true);
                else if ("featured".equals(code)) showFeatured(index, true);
                else showCategory(code, labels[index], index, true);
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, Ui.dp(this, 62), 1);
            params.setMargins(Ui.dp(this, 3), Ui.dp(this, 6), Ui.dp(this, 3), Ui.dp(this, 6));
            tabRow.addView(tab, params);
            tabs.add(tab);
        }
        page.addView(tabRow, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 76)));
        navigationRows.add(new ArrayList<>(tabs));
        selectTab(activeTab);
        if (restoreTabFocus && activeTab >= 0 && activeTab < tabs.size()) {
            focusAfterRebuild = tabs.get(activeTab);
        }
    }

    private void showFeatured(int activeTab, boolean restoreTabFocus) {
        buildHeaderAndTabs(activeTab, restoreTabFocus);
        loading = Ui.text(this, "正在读取梨园行内容…", 24);
        loading.setGravity(Gravity.CENTER);
        page.addView(loading, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 120)));
        repository.recommendations(12, new ApiCallback<List<Album>>() {
            @Override public void onSuccess(List<Album> albums) {
                page.removeView(loading);
                addFeaturedGrid(albums);
                addSectButtons();
                loadSection(0);
            }
            @Override public void onError(String message) {
                loading.setText("内容加载失败：" + message + "\n请检查电视网络后按返回键重试");
                rebuildNavigation();
            }
        });
        rebuildNavigation();
    }

    private void addFeaturedGrid(List<Album> albums) {
        if (albums.isEmpty()) return;
        page.addView(Ui.sectionTitle(this, "精选推荐"));
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.TOP);
        FocusFrame hero = featureCard(albums.get(0), 840, 410, 34);
        top.addView(hero);
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        List<View> topRow = new ArrayList<>();
        List<View> bottomRow = new ArrayList<>();
        topRow.add(hero);
        for (int row = 0; row < 2; row++) {
            LinearLayout tiles = new LinearLayout(this);
            for (int col = 0; col < 2; col++) {
                int index = 1 + row * 2 + col;
                if (index >= albums.size()) break;
                FocusFrame tile = featureCard(albums.get(index), 410, 195, 22);
                tiles.addView(tile);
                if (row == 0) topRow.add(tile); else bottomRow.add(tile);
            }
            right.addView(tiles);
        }
        top.addView(right, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        page.addView(top);
        navigationRows.add(topRow);
        navigationRows.add(bottomRow);
        rebuildNavigation();
    }

    private FocusFrame featureCard(Album album, int width, int height, int textSize) {
        FocusFrame card = new FocusFrame(this);
        ImageView image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setImageResource(R.drawable.placeholder);
        card.addView(image, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        TextView title = Ui.text(this, album.name, textSize);
        title.setGravity(Gravity.BOTTOM | Gravity.START);
        title.setPadding(Ui.dp(this, 20), 0, Ui.dp(this, 16), Ui.dp(this, 18));
        title.setBackgroundColor(0x55000000);
        card.addView(title, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        ImageLoader.get().load(album.image, image);
        card.setOnClickListener(v -> openDetail(album));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(Ui.dp(this, width), Ui.dp(this, height));
        params.setMargins(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        card.setLayoutParams(params);
        return card;
    }

    private void addSectButtons() {
        page.addView(Ui.sectionTitle(this, "我常看的剧种"));
        LinearLayout row = new LinearLayout(this);
        List<View> focus = new ArrayList<>();
        int[] colors = {0xFF317DB1, 0xFFD47B56, 0xFF2A9BA8, 0xFF829A46, 0xFFD45B82, 0xFFD7A43C};
        for (int i = 0; i < SECTIONS.length; i++) {
            TextView item = Ui.button(this, SECTIONS[i][1], 27);
            item.setBackground(Ui.colorCard(colors[i]));
            final String code = SECTIONS[i][0];
            final String title = SECTIONS[i][1];
            item.setOnClickListener(v -> showCategory(code, title, tabIndexForCode(code), true));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, Ui.dp(this, 108), 1);
            params.setMargins(Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10));
            row.addView(item, params);
            focus.add(item);
        }
        page.addView(row);
        navigationRows.add(focus);
        rebuildNavigation();
    }

    private void loadSection(int index) {
        if (index >= SECTIONS.length) {
            addBackTop();
            return;
        }
        String code = SECTIONS[index][0];
        String title = SECTIONS[index][1];
        repository.albums(code, 1, 5, new ApiCallback<List<Album>>() {
            @Override public void onSuccess(List<Album> albums) {
                addAlbumRow(title, albums);
                loadSection(index + 1);
            }
            @Override public void onError(String message) { loadSection(index + 1); }
        });
    }

    private void addAlbumRow(String title, List<Album> albums) {
        if (albums.isEmpty()) return;
        page.addView(Ui.sectionTitle(this, title + "好戏"));
        LinearLayout row = new LinearLayout(this);
        List<View> focus = new ArrayList<>();
        for (Album album : albums) {
            FocusFrame card = Ui.albumCard(this, album, 330, 180, false);
            card.setOnClickListener(v -> openDetail(album));
            row.addView(card);
            focus.add(card);
        }
        page.addView(row);
        navigationRows.add(focus);
        rebuildNavigation();
    }

    private void showCategory(String code, String title, int activeTab, boolean restoreTabFocus) {
        buildHeaderAndTabs(activeTab, restoreTabFocus);
        page.addView(Ui.sectionTitle(this, title + " · 全部剧目"));
        TextView wait = Ui.text(this, "正在加载…", 23);
        wait.setGravity(Gravity.CENTER);
        page.addView(wait, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 100)));
        repository.albums(code, 1, 20, new ApiCallback<List<Album>>() {
            @Override public void onSuccess(List<Album> albums) {
                page.removeView(wait);
                for (int start = 0; start < albums.size(); start += 5) {
                    LinearLayout row = new LinearLayout(MainActivity.this);
                    List<View> focus = new ArrayList<>();
                    for (int i = start; i < Math.min(start + 5, albums.size()); i++) {
                        Album album = albums.get(i);
                        FocusFrame card = Ui.albumCard(MainActivity.this, album, 330, 180, false);
                        card.setOnClickListener(v -> openDetail(album));
                        row.addView(card);
                        focus.add(card);
                    }
                    page.addView(row);
                    navigationRows.add(focus);
                }
                addBackTop();
                rebuildNavigation();
            }
            @Override public void onError(String message) { wait.setText("加载失败：" + message); }
        });
        rebuildNavigation();
    }

    private void showMine(int activeTab, boolean restoreTabFocus) {
        buildHeaderAndTabs(activeTab, restoreTabFocus);
        page.addView(Ui.sectionTitle(this, "我的梨园行"));
        LinearLayout row = new LinearLayout(this);
        List<View> focus = new ArrayList<>();
        Album last = repository.lastPlayed();
        TextView history = Ui.button(this, last == null ? "◷ 历史播放\n暂无记录" : "◷ 历史播放\n" + last.name, 25);
        history.setSingleLine(false);
        history.setOnClickListener(v -> { if (last == null) message("还没有播放记录"); else openDetail(last); });
        TextView favorite = Ui.button(this, "★ 我的收藏\n收藏会保存在本机电视", 25);
        favorite.setSingleLine(false);
        favorite.setOnClickListener(v -> message("请在专辑详情页按“收藏”管理喜欢的剧目"));
        TextView account = Ui.button(this, "♙ 匿名用户\n" + shortUserId(), 25);
        account.setSingleLine(false);
        account.setOnClickListener(v -> message(repository.authorizationLabel()));
        for (TextView item : Arrays.asList(history, favorite, account)) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, Ui.dp(this, 250), 1);
            p.setMargins(Ui.dp(this, 14), Ui.dp(this, 20), Ui.dp(this, 14), Ui.dp(this, 20));
            row.addView(item, p);
            focus.add(item);
        }
        page.addView(row);
        navigationRows.add(focus);
        rebuildNavigation();
    }

    private void addBackTop() {
        TextView top = Ui.button(this, "返回顶部", 24);
        top.setOnClickListener(v -> scroll.smoothScrollTo(0, 0));
        LinearLayout holder = new LinearLayout(this);
        holder.setGravity(Gravity.CENTER);
        holder.addView(top, new LinearLayout.LayoutParams(Ui.dp(this, 240), Ui.dp(this, 62)));
        page.addView(holder, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 100)));
        navigationRows.add(Arrays.asList(top));
        rebuildNavigation();
    }

    private void openDetail(Album album) {
        Intent intent = new Intent(this, DetailActivity.class);
        intent.putExtra("album", album);
        startActivity(intent);
    }

    private void selectTab(int index) {
        for (int i = 0; i < tabs.size(); i++) tabs.get(i).setSelected(i == index);
    }

    private int tabIndexForCode(String code) {
        String[] codes = {"search", "mine", "featured", "featured", "featured", "yuju", "zaobang", "hmx", "yueju", "jingju"};
        for (int i = 0; i < codes.length; i++) if (code.equals(codes[i])) return i;
        return 2;
    }

    private void rebuildNavigation() {
        View focused = getCurrentFocus();
        navigator.clear();
        for (List<View> row : navigationRows) navigator.addRow(row);
        final View requested = focusAfterRebuild;
        focusAfterRebuild = null;
        if (requested != null) {
            page.post(() -> {
                requested.requestFocus();
                scroll.smoothScrollTo(0, 0);
            });
        } else if (focused == null || focused.getWindowToken() == null) {
            page.post(navigator::focusFirst);
        }
    }

    private String shortUserId() {
        String id = repository.userId();
        return id.length() > 24 ? id.substring(0, 24) + "…" : id;
    }

    private void updateVipButton() {
        if (vipButton != null) {
            vipButton.setText(repository.hasFullPlaybackAccess()
                    ? "Ⅴ 完整播放已启用" : "Ⅴ 限时低价开通会员");
        }
    }
}
