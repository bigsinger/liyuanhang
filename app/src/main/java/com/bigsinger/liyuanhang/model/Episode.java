package com.bigsinger.liyuanhang.model;

import org.json.JSONObject;

import java.io.Serializable;

public final class Episode implements Serializable {
    public final String albumCode;
    public final String code;
    public final String name;
    public final String artists;
    public final String image;
    public final int durationSeconds;
    public final int index;
    public final int freeFlag;

    public Episode(String albumCode, String code, String name, String artists, String image,
                   int durationSeconds, int index, int freeFlag) {
        this.albumCode = albumCode;
        this.code = code;
        this.name = name;
        this.artists = artists;
        this.image = image;
        this.durationSeconds = durationSeconds;
        this.index = index;
        this.freeFlag = freeFlag;
    }

    public static Episode from(JSONObject json) {
        return new Episode(
                json.optString("albumCode", ""),
                json.optString("code", ""),
                json.optString("name", "未命名剧目"),
                json.optString("artistName", ""),
                json.optString("image", ""),
                json.optInt("allTime", 0),
                json.optInt("sort", 0),
                json.optInt("freeFlag", 0)
        );
    }
}
