package com.bigsinger.liyuanhang;

import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.android.exoplayer2.MediaItem;
import com.google.android.exoplayer2.PlaybackException;
import com.google.android.exoplayer2.Player;
import com.google.android.exoplayer2.ExoPlayer;
import com.google.android.exoplayer2.ui.PlayerView;

import com.bigsinger.liyuanhang.data.ApiCallback;
import com.bigsinger.liyuanhang.data.Repository;
import com.bigsinger.liyuanhang.model.Album;
import com.bigsinger.liyuanhang.model.AlbumDetail;
import com.bigsinger.liyuanhang.model.Episode;
import com.bigsinger.liyuanhang.model.PlaybackAccess;
import com.bigsinger.liyuanhang.ui.ImageLoader;
import com.bigsinger.liyuanhang.ui.Ui;

import java.util.ArrayList;
import java.util.List;

public final class PlayerActivity extends BaseTvActivity {
    private static final String[][] MENU = {
            {"history", "◷ 历史"}, {"yuju", "豫剧"}, {"jingju", "京剧"},
            {"hbbz", "河北梆子"}, {"yueju", "越剧"}, {"hmx", "黄梅戏"},
            {"xiju", "锡剧"}, {"shaojv", "绍剧"}, {"huaiju", "淮剧"}, {"pingju", "评剧"}
    };
    private Repository repository;
    private Album album;
    private Episode episode;
    private PlayerView playerView;
    private ExoPlayer player;
    private TextView status;
    private TextView title;
    private LinearLayout sidePanel;
    private LinearLayout rightList;
    private final List<TextView> leftViews = new ArrayList<>();
    private final List<TextView> rightViews = new ArrayList<>();
    private final List<Album> rightAlbums = new ArrayList<>();
    private int column;
    private int leftIndex;
    private int rightIndex;
    private int activeLeftIndex = -1;
    private boolean menuVisible;
    private final Handler previewHandler = new Handler(Looper.getMainLooper());
    private final Runnable previewGuard = new Runnable() {
        @Override public void run() {
            if (player != null && !PlaybackAccess.hasFullAccess(album, episode,
                    repository.isMemberAuthorized())
                    && player.getCurrentPosition() >= PlaybackAccess.PREVIEW_LIMIT_MS) {
                Log.i("PlaybackAccess", "preview stopped at " + player.getCurrentPosition()
                        + "ms for " + episode.code);
                player.pause();
                statusMessage("试看已结束：当前设备未获得该会员剧目的服务端授权");
                return;
            }
            previewHandler.postDelayed(this, 1000);
        }
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repository = Repository.get(this);
        album = (Album) getIntent().getSerializableExtra("album");
        episode = (Episode) getIntent().getSerializableExtra("episode");
        if (album == null || episode == null) { finish(); return; }
        buildPlayer();
        repository.refreshAuthorization(new ApiCallback<Boolean>() {
            @Override public void onSuccess(Boolean value) { }
            @Override public void onError(String message) { }
        });
        populateCurrentAlbum();
        play(episode);
    }

    private void buildPlayer() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        ImageView poster = new ImageView(this);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        poster.setImageResource(R.drawable.placeholder);
        ImageLoader.get().load(album.image, poster);
        root.addView(poster, new FrameLayout.LayoutParams(-1, -1));

        playerView = new PlayerView(this);
        playerView.setUseController(false);
        playerView.setFocusable(false);
        playerView.setBackgroundColor(Color.TRANSPARENT);
        root.addView(playerView, new FrameLayout.LayoutParams(-1, -1));

        title = Ui.text(this, episode.name, 23);
        title.setPadding(Ui.dp(this, 34), Ui.dp(this, 18), Ui.dp(this, 34), Ui.dp(this, 18));
        title.setBackgroundColor(0x88000000);
        FrameLayout.LayoutParams titleParams = new FrameLayout.LayoutParams(-1, Ui.dp(this, 70), Gravity.TOP);
        root.addView(title, titleParams);

        status = Ui.text(this, "正在获取播放地址…", 24);
        status.setGravity(Gravity.CENTER);
        status.setBackgroundColor(0x99000000);
        FrameLayout.LayoutParams statusParams = new FrameLayout.LayoutParams(Ui.dp(this, 520), Ui.dp(this, 90), Gravity.CENTER);
        root.addView(status, statusParams);

        TextView hint = Ui.text(this, "确定：剧目菜单    ◀/▶：快退/快进    返回：上一层", 17);
        hint.setGravity(Gravity.CENTER);
        hint.setBackgroundColor(0x88000000);
        root.addView(hint, new FrameLayout.LayoutParams(-1, Ui.dp(this, 48), Gravity.BOTTOM));

        buildSidePanel(root);
        setContentView(root);

        player = new ExoPlayer.Builder(this).build();
        playerView.setPlayer(player);
        player.addListener(new Player.Listener() {
            @Override public void onPlaybackStateChanged(int state) {
                if (state == Player.STATE_READY) status.setVisibility(View.GONE);
                else if (state == Player.STATE_BUFFERING) statusMessage("正在缓冲…");
                else if (state == Player.STATE_ENDED) statusMessage("播放结束，按确定键选择其他剧目");
            }

            @Override public void onPlayerError(PlaybackException error) {
                statusMessage("视频播放失败：" + error.getErrorCodeName());
            }
        });
    }

    private void buildSidePanel(FrameLayout root) {
        sidePanel = new LinearLayout(this);
        sidePanel.setOrientation(LinearLayout.HORIZONTAL);
        sidePanel.setBackgroundColor(0xF00A0B10);
        sidePanel.setPadding(0, Ui.dp(this, 22), 0, Ui.dp(this, 22));

        ScrollView leftScroll = new ScrollView(this);
        leftScroll.setFocusable(false);
        leftScroll.setClipToPadding(false);
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        TextView leftTitle = Ui.text(this, "◷  历史与剧种", 25);
        leftTitle.setPadding(Ui.dp(this, 28), 0, 0, 0);
        left.addView(leftTitle, new LinearLayout.LayoutParams(-1, Ui.dp(this, 72)));
        for (int i = 0; i < MENU.length; i++) {
            TextView item = menuItem(MENU[i][1]);
            final int index = i;
            item.setOnClickListener(v -> chooseLeft(index));
            left.addView(item, new LinearLayout.LayoutParams(-1, Ui.dp(this, 82)));
            leftViews.add(item);
        }
        leftScroll.addView(left);
        sidePanel.addView(leftScroll, new LinearLayout.LayoutParams(Ui.dp(this, 340), -1));

        ScrollView rightScroll = new ScrollView(this);
        rightScroll.setFocusable(false);
        rightScroll.setClipToPadding(false);
        rightList = new LinearLayout(this);
        rightList.setOrientation(LinearLayout.VERTICAL);
        TextView rightTitle = Ui.text(this, album.name, 25);
        rightTitle.setTag("title");
        rightTitle.setPadding(Ui.dp(this, 26), 0, Ui.dp(this, 20), 0);
        rightList.addView(rightTitle, new LinearLayout.LayoutParams(-1, Ui.dp(this, 72)));
        rightScroll.addView(rightList);
        sidePanel.addView(rightScroll, new LinearLayout.LayoutParams(0, -1, 1));

        TextView tip = Ui.text(this, "点击\n其他\n区域\n隐藏", 17);
        tip.setGravity(Gravity.CENTER);
        tip.setSingleLine(false);
        tip.setTextColor(0xFFCBD2DA);
        sidePanel.addView(tip, new LinearLayout.LayoutParams(Ui.dp(this, 70), -1));
        sidePanel.setVisibility(View.GONE);
        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(Ui.dp(this, 1000), -1, Gravity.START);
        root.addView(sidePanel, panelParams);
    }

    private TextView menuItem(String value) {
        TextView view = Ui.button(this, value, 23);
        view.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        view.setPadding(Ui.dp(this, 24), 0, Ui.dp(this, 16), 0);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, Ui.dp(this, 82));
        params.setMargins(Ui.dp(this, 6), Ui.dp(this, 3), Ui.dp(this, 6), Ui.dp(this, 3));
        view.setLayoutParams(params);
        return view;
    }

    private void populateCurrentAlbum() {
        rightAlbums.clear();
        rightAlbums.add(album);
        renderRight(album.name, rightAlbums);
    }

    private void play(Episode target) {
        episode = target;
        title.setText(target.name);
        statusMessage("正在获取播放地址…");
        previewHandler.removeCallbacks(previewGuard);
        player.stop();
        player.clearMediaItems();
        repository.rememberPlayed(album, target);
        repository.playUrl(target.code, new ApiCallback<String>() {
            @Override public void onSuccess(String url) {
                player.setMediaItem(MediaItem.fromUri(url));
                player.prepare();
                player.play();
                boolean fullAccess = PlaybackAccess.hasFullAccess(album, target,
                        repository.isMemberAuthorized());
                Log.i("PlaybackAccess", "album=" + album.code + ", needBuy=" + album.needBuy
                        + ", albumFree=" + album.freeFlag + ", episodeFree=" + target.freeFlag
                        + ", member=" + repository.isMemberAuthorized() + ", full=" + fullAccess);
                previewHandler.post(previewGuard);
                playerView.requestFocus();
            }
            @Override public void onError(String message) { statusMessage("播放地址获取失败：" + message); }
        });
    }

    private void chooseLeft(int index) {
        leftIndex = index;
        activeLeftIndex = index;
        updateLeftSelection();
        String code = MENU[index][0];
        if ("history".equals(code)) {
            Album history = repository.lastPlayed();
            rightAlbums.clear();
            rightAlbums.add(history == null ? album : history);
            renderRight("历史播放", rightAlbums);
            column = 1;
            rightIndex = 0;
            focusMenu();
            return;
        }
        renderRight(MENU[index][1], new ArrayList<>());
        TextView loading = menuItem("正在读取" + MENU[index][1] + "剧目…");
        loading.setFocusable(false);
        rightList.addView(loading);
        repository.albums(code, 1, 20, new ApiCallback<List<Album>>() {
            @Override public void onSuccess(List<Album> albums) {
                rightAlbums.clear();
                rightAlbums.addAll(albums);
                renderRight(MENU[index][1], rightAlbums);
                column = 1;
                rightIndex = 0;
                focusMenu();
            }
            @Override public void onError(String message) {
                renderRight("加载失败：" + message, new ArrayList<>());
                column = 0;
                focusMenu();
            }
        });
    }

    private void renderRight(String heading, List<Album> albums) {
        rightList.removeAllViews();
        rightViews.clear();
        TextView titleView = Ui.text(this, heading, 25);
        titleView.setPadding(Ui.dp(this, 26), 0, Ui.dp(this, 20), 0);
        rightList.addView(titleView, new LinearLayout.LayoutParams(-1, Ui.dp(this, 72)));
        for (int i = 0; i < albums.size(); i++) {
            Album item = albums.get(i);
            String label = PlaybackAccess.menuPrefix(item, repository.isMemberAuthorized())
                    + item.name + (item.total > 1 ? "  全" + item.total + "集" : "");
            TextView row = menuItem(label);
            final int index = i;
            row.setOnClickListener(v -> chooseRight(index));
            rightList.addView(row);
            rightViews.add(row);
        }
    }

    private void chooseRight(int index) {
        if (index < 0 || index >= rightAlbums.size()) return;
        Album selected = rightAlbums.get(index);
        statusMessage("正在读取“" + selected.name + "”…");
        repository.detail(selected.code, new ApiCallback<AlbumDetail>() {
            @Override public void onSuccess(AlbumDetail detail) {
                if (detail.episodes.isEmpty()) {
                    statusMessage("这个专辑暂时没有可播放剧集");
                    return;
                }
                album = detail.album.code.isEmpty() ? selected : detail.album;
                hideMenu();
                play(detail.episodes.get(0));
            }
            @Override public void onError(String message) { statusMessage("读取剧集失败：" + message); }
        });
    }

    private void showMenu() {
        menuVisible = true;
        sidePanel.setVisibility(View.VISIBLE);
        column = 0;
        focusMenu();
    }

    private void hideMenu() {
        menuVisible = false;
        sidePanel.setVisibility(View.GONE);
        playerView.requestFocus();
    }

    private void focusMenu() {
        if (!menuVisible) return;
        if (column == 0 && !leftViews.isEmpty()) {
            leftIndex = Math.max(0, Math.min(leftIndex, leftViews.size() - 1));
            leftViews.get(leftIndex).requestFocus();
        } else if (!rightViews.isEmpty()) {
            column = 1;
            rightIndex = Math.max(0, Math.min(rightIndex, rightViews.size() - 1));
            rightViews.get(rightIndex).requestFocus();
        } else {
            column = 0;
            leftViews.get(leftIndex).requestFocus();
        }
    }

    private void updateLeftSelection() {
        for (int i = 0; i < leftViews.size(); i++) {
            leftViews.get(i).setSelected(i == activeLeftIndex);
        }
    }

    private void statusMessage(String value) {
        status.setText(value);
        status.setVisibility(View.VISIBLE);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        int key = event.getKeyCode();
        boolean supported = key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN ||
                key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT ||
                key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER ||
                key == KeyEvent.KEYCODE_NUMPAD_ENTER || key == KeyEvent.KEYCODE_BACK;
        if (!supported) return super.dispatchKeyEvent(event);
        if (event.getAction() != KeyEvent.ACTION_DOWN) return true;

        if (!menuVisible) {
            if (isConfirm(key)) { showMenu(); return true; }
            if (key == KeyEvent.KEYCODE_DPAD_LEFT && player.isCurrentMediaItemSeekable()) {
                player.seekTo(Math.max(0, player.getCurrentPosition() - 30000));
                return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_RIGHT && player.isCurrentMediaItemSeekable()) {
                player.seekTo(player.getCurrentPosition() + 30000);
                return true;
            }
            if (key == KeyEvent.KEYCODE_BACK) { finish(); return true; }
            return true;
        }

        if (key == KeyEvent.KEYCODE_BACK) { hideMenu(); return true; }
        if (key == KeyEvent.KEYCODE_DPAD_LEFT) { column = 0; focusMenu(); return true; }
        if (key == KeyEvent.KEYCODE_DPAD_RIGHT) {
            if (!rightViews.isEmpty()) column = 1;
            focusMenu();
            return true;
        }
        if (key == KeyEvent.KEYCODE_DPAD_UP) {
            if (column == 0) leftIndex--; else rightIndex--;
            focusMenu();
            return true;
        }
        if (key == KeyEvent.KEYCODE_DPAD_DOWN) {
            if (column == 0) leftIndex++; else rightIndex++;
            focusMenu();
            return true;
        }
        if (isConfirm(key)) {
            if (column == 0) chooseLeft(leftIndex); else chooseRight(rightIndex);
            return true;
        }
        return true;
    }

    private boolean isConfirm(int key) {
        return key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER || key == KeyEvent.KEYCODE_NUMPAD_ENTER;
    }

    @Override protected void onPause() {
        super.onPause();
        if (player != null && player.isPlaying()) player.pause();
    }

    @Override protected void onDestroy() {
        previewHandler.removeCallbacks(previewGuard);
        if (player != null) player.release();
        super.onDestroy();
    }
}
