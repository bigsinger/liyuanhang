package com.bigsinger.liyuanhang.model;

import org.json.JSONObject;

import java.io.Serializable;

public final class Album implements Serializable {
    public final String code;
    public final String name;
    public final String image;
    public final String portraitImage;
    public final String description;
    public final String artists;
    public final String sect;
    public final int total;
    public final int needBuy;
    public final int freeFlag;
    public final double score;

    public Album(String code, String name, String image, String portraitImage, String description,
                 String artists, String sect, int total, int needBuy, int freeFlag, double score) {
        this.code = code;
        this.name = name;
        this.image = image;
        this.portraitImage = portraitImage;
        this.description = description;
        this.artists = artists;
        this.sect = sect;
        this.total = total;
        this.needBuy = needBuy;
        this.freeFlag = freeFlag;
        this.score = score;
    }

    public static Album from(JSONObject json) {
        JSONObject imgs = json.optJSONObject("imgs");
        String wide = json.optString("img", "");
        String portrait = json.optString("imgsec", "");
        if (imgs != null) {
            wide = first(imgs.optString("wh169", ""), imgs.optString("hd", ""), wide);
            portrait = first(imgs.optString("wh34", ""), portrait, wide);
        }
        return new Album(
                json.optString("code", ""),
                json.optString("name", "未命名剧目"),
                wide,
                portrait,
                json.optString("des", ""),
                json.optString("artistName", ""),
                json.optString("sect", ""),
                json.optInt("totalNum", 1),
                json.optInt("needBuy", 0),
                json.optInt("freeFlag", 0),
                json.optDouble("score", 0)
        );
    }

    private static String first(String... values) {
        for (String value : values) {
            if (value != null && !value.isEmpty() && !"null".equals(value)) return value;
        }
        return "";
    }
}
