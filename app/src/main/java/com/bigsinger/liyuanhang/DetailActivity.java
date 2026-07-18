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
import com.bigsinger.liyuanhang.model.AlbumDetail;
import com.bigsinger.liyuanhang.model.Episode;
import com.bigsinger.liyuanhang.model.PlaybackAccess;
import com.bigsinger.liyuanhang.ui.FocusFrame;
import com.bigsinger.liyuanhang.ui.ImageLoader;
import com.bigsinger.liyuanhang.ui.Ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class DetailActivity extends BaseTvActivity {
    private Repository repository;
    private Album album;
    private LinearLayout page;
    private TextView status;
    private TextView playButton;
    private final List<List<View>> rows = new ArrayList<>();

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repository = Repository.get(this);
        album = (Album) getIntent().getSerializableExtra("album");
        if (album == null) { finish(); return; }
        buildPage();
        repository.refreshAuthorization(new ApiCallback<Boolean>() {
            @Override public void onSuccess(Boolean value) { updatePlayButton(); }
            @Override public void onError(String message) { updatePlayButton(); }
        });
        repository.detail(album.code, new ApiCallback<AlbumDetail>() {
            @Override public void onSuccess(AlbumDetail value) {
                album = value.album.code.isEmpty() ? album : value.album;
                status.setText(value.episodes.isEmpty() ? "该专辑暂时没有剧集" : "共 " + value.episodes.size() + " 集 · 请选择播放");
                addEpisodes(value.episodes);
                updatePlayButton();
            }
            @Override public void onError(String message) { status.setText("加载剧集失败：" + message); }
        });
    }

    private void buildPage() {
        FrameLayout root = new FrameLayout(this);
        ImageView background = new ImageView(this);
        background.setImageResource(R.drawable.tv_background);
        background.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(background, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setFocusable(false);
        scroll.setClipToPadding(false);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setClipChildren(false);
        page.setClipToPadding(false);
        page.setPadding(Ui.dp(this, 54), Ui.dp(this, 24), Ui.dp(this, 54), Ui.dp(this, 70));
        scroll.addView(page);
        root.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = Ui.button(this, "◀ 返回", 20);
        back.setOnClickListener(v -> finish());
        header.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 150), Ui.dp(this, 58)));
        TextView title = Ui.text(this, "专辑详情", 24);
        title.setPadding(Ui.dp(this, 24), 0, 0, 0);
        header.addView(title, new LinearLayout.LayoutParams(0, Ui.dp(this, 58), 1));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.liyuanhang_logo);
        logo.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        header.addView(logo, new LinearLayout.LayoutParams(Ui.dp(this, 150), Ui.dp(this, 58)));
        page.addView(header);
        rows.add(Arrays.asList(back));

        LinearLayout intro = new LinearLayout(this);
        intro.setPadding(0, Ui.dp(this, 20), 0, Ui.dp(this, 18));
        FocusFrame coverFrame = new FocusFrame(this);
        coverFrame.setFocusable(false);
        ImageView cover = new ImageView(this);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.setImageResource(R.drawable.placeholder);
        coverFrame.addView(cover, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        intro.addView(coverFrame, new LinearLayout.LayoutParams(Ui.dp(this, 410), Ui.dp(this, 540)));
        ImageLoader.get().load(album.portraitImage.isEmpty() ? album.image : album.portraitImage, cover);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(Ui.dp(this, 44), Ui.dp(this, 18), Ui.dp(this, 20), 0);
        TextView name = Ui.text(this, album.name, 38);
        name.setSingleLine(false);
        name.setMaxLines(2);
        info.addView(name, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 112)));
        TextView meta = Ui.text(this, Ui.sectName(album.sect) + "  ·  " + album.artists +
                (album.score > 0 ? "  ·  " + album.score + "分" : ""), 21);
        meta.setTextColor(getResources().getColor(R.color.muted));
        info.addView(meta, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 56)));
        TextView description = Ui.text(this, album.description.isEmpty() ? "经典戏曲节目" : album.description, 20);
        description.setSingleLine(false);
        description.setMaxLines(7);
        description.setGravity(Gravity.TOP);
        description.setTextColor(Color.rgb(225, 230, 238));
        info.addView(description, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout actions = new LinearLayout(this);
        playButton = Ui.button(this, PlaybackAccess.playLabel(album, null, repository.isMemberAuthorized()), 24);
        playButton.setOnClickListener(v -> playFirst());
        TextView favorite = Ui.button(this, repository.isFavorite(album.code) ? "★ 已收藏" : "☆ 收藏", 24);
        favorite.setOnClickListener(v -> favorite.setText(repository.toggleFavorite(album) ? "★ 已收藏" : "☆ 收藏"));
        LinearLayout.LayoutParams action = new LinearLayout.LayoutParams(Ui.dp(this, 230), Ui.dp(this, 68));
        action.setMargins(0, Ui.dp(this, 14), Ui.dp(this, 20), 0);
        actions.addView(playButton, action);
        actions.addView(favorite, action);
        info.addView(actions);
        rows.add(Arrays.asList(playButton, favorite));
        intro.addView(info, new LinearLayout.LayoutParams(0, Ui.dp(this, 540), 1));
        page.addView(intro);

        status = Ui.sectionTitle(this, "正在加载剧集…");
        page.addView(status);
        rebuildNavigation();
    }

    private final List<Episode> loadedEpisodes = new ArrayList<>();

    private void addEpisodes(List<Episode> episodes) {
        loadedEpisodes.clear();
        loadedEpisodes.addAll(episodes);
        for (int start = 0; start < episodes.size(); start += 4) {
            LinearLayout row = new LinearLayout(this);
            List<View> focus = new ArrayList<>();
            for (int i = start; i < Math.min(start + 4, episodes.size()); i++) {
                Episode episode = episodes.get(i);
                TextView item = Ui.button(this, (episode.index > 0 ? episode.index + ". " : "") + episode.name, 21);
                item.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                item.setPadding(Ui.dp(this, 18), 0, Ui.dp(this, 18), 0);
                item.setOnClickListener(v -> openPlayer(episode));
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, Ui.dp(this, 86), 1);
                p.setMargins(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
                row.addView(item, p);
                focus.add(item);
            }
            for (int i = focus.size(); i < 4; i++) row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
            page.addView(row);
            rows.add(focus);
        }
        rebuildNavigation();
    }

    private void playFirst() {
        if (loadedEpisodes.isEmpty()) message("剧集仍在加载，请稍候");
        else openPlayer(loadedEpisodes.get(0));
    }

    private void updatePlayButton() {
        if (playButton == null || album == null) return;
        Episode first = loadedEpisodes.isEmpty() ? null : loadedEpisodes.get(0);
        playButton.setText(PlaybackAccess.playLabel(album, first, repository.isMemberAuthorized()));
    }

    private void openPlayer(Episode episode) {
        Intent intent = new Intent(this, PlayerActivity.class);
        intent.putExtra("album", album);
        intent.putExtra("episode", episode);
        startActivity(intent);
    }

    private void rebuildNavigation() {
        View focused = getCurrentFocus();
        navigator.clear();
        for (List<View> row : rows) navigator.addRow(row);
        if (focused == null || focused.getWindowToken() == null) page.post(navigator::focusFirst);
    }
}
