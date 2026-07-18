package com.bigsinger.liyuanhang.model;

import java.util.List;

public final class AlbumDetail {
    public final Album album;
    public final List<Episode> episodes;

    public AlbumDetail(Album album, List<Episode> episodes) {
        this.album = album;
        this.episodes = episodes;
    }
}
