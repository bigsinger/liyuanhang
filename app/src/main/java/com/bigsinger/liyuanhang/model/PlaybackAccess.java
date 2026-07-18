package com.bigsinger.liyuanhang.model;

import com.bigsinger.liyuanhang.BuildConfig;

/** Central playback policy. The owner build deliberately enables every URL returned by its server. */
public final class PlaybackAccess {
    public static final long PREVIEW_LIMIT_MS = 180_000L;

    private PlaybackAccess() {
    }

    public static boolean hasFullAccess(Album album, Episode episode, boolean memberAuthorized) {
        return hasFullAccess(album, episode, memberAuthorized, BuildConfig.OWNER_FULL_ACCESS);
    }

    public static boolean hasFullAccess(Album album, Episode episode, boolean memberAuthorized,
                                        boolean ownerFullAccess) {
        if (ownerFullAccess) return true;
        if (memberAuthorized) return true;
        if (album == null) return false;
        if (album.needBuy == 0 || album.freeFlag == 1) return true;
        return episode != null && episode.freeFlag == 1;
    }

    public static String playLabel(Album album, Episode episode, boolean memberAuthorized) {
        return hasFullAccess(album, episode, memberAuthorized) ? "▶ 完整播放" : "▶ 试看3分钟";
    }

    public static String menuPrefix(Album album, boolean memberAuthorized) {
        return hasFullAccess(album, null, memberAuthorized) ? "完整  " : "试看  ";
    }

    public static boolean ownerFullAccessEnabled() {
        return BuildConfig.OWNER_FULL_ACCESS;
    }
}
