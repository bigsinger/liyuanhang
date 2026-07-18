package com.bigsinger.liyuanhang.model;

/** Mirrors the supplied client's content flags while keeping server entitlement authoritative. */
public final class PlaybackAccess {
    public static final long PREVIEW_LIMIT_MS = 180_000L;

    private PlaybackAccess() {
    }

    public static boolean hasFullAccess(Album album, Episode episode, boolean memberAuthorized) {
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
}
