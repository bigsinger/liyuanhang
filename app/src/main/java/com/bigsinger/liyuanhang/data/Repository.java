package com.bigsinger.liyuanhang.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.bigsinger.liyuanhang.model.Album;
import com.bigsinger.liyuanhang.model.AlbumDetail;
import com.bigsinger.liyuanhang.model.Episode;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class Repository {
    public static final String PROJECT = "lyhxcx";
    public static final String ITEM = "y8";
    public static final String NODE_CODE = "001000";
    private static volatile Repository instance;
    private final RopApi api;
    private final SharedPreferences preferences;
    private final String userId;

    public static Repository get(Context context) {
        if (instance == null) {
            synchronized (Repository.class) {
                if (instance == null) instance = new Repository(context.getApplicationContext());
            }
        }
        return instance;
    }

    private Repository(Context context) {
        api = new RopApi(context);
        preferences = context.getSharedPreferences("user", Context.MODE_PRIVATE);
        String value = preferences.getString("anonymous_id", "");
        if (value == null || value.isEmpty()) {
            value = UUID.randomUUID().toString().replace("-", "");
            preferences.edit().putString("anonymous_id", value).apply();
        }
        userId = value;
    }

    public String userId() {
        return userId;
    }

    public void recommendations(int count, ApiCallback<List<Album>> callback) {
        JSONObject body = base();
        put(body, "count", String.valueOf(count));
        put(body, "cur", 1);
        put(body, "pageSize", 0);
        api.post("recommand/album", body, true, mapAlbums(callback, "data"));
    }

    public void albums(String sect, int page, int pageSize, ApiCallback<List<Album>> callback) {
        JSONObject body = new JSONObject();
        put(body, "cur", page);
        put(body, "free", 0);
        put(body, "item", ITEM);
        put(body, "pageSize", pageSize);
        JSONArray sects = new JSONArray();
        sects.put(sect);
        put(body, "sect", sects);
        api.post("search/album/list", body, true, new ApiCallback<JSONObject>() {
            @Override public void onSuccess(JSONObject value) {
                callback.onSuccess(parseAlbums(value.optJSONObject("pb"), "dataList"));
            }
            @Override public void onError(String message) { callback.onError(message); }
        });
    }

    public void detail(String albumCode, ApiCallback<AlbumDetail> callback) {
        JSONObject body = base();
        put(body, "albumCode", albumCode);
        put(body, "cur", 1);
        put(body, "pageSize", 100);
        api.post("album/res/list", body, true, new ApiCallback<JSONObject>() {
            @Override public void onSuccess(JSONObject value) {
                Album album = Album.from(value.optJSONObject("album") == null ? new JSONObject() : value.optJSONObject("album"));
                List<Episode> episodes = new ArrayList<>();
                JSONObject pb = value.optJSONObject("pb");
                JSONArray rows = pb == null ? null : pb.optJSONArray("dataList");
                if (rows != null) {
                    for (int i = 0; i < rows.length(); i++) {
                        JSONObject row = rows.optJSONObject(i);
                        if (row != null) episodes.add(Episode.from(row));
                    }
                }
                callback.onSuccess(new AlbumDetail(album, episodes));
            }
            @Override public void onError(String message) { callback.onError(message); }
        });
    }

    public void playUrl(String resCode, ApiCallback<String> callback) {
        JSONObject body = base();
        put(body, "item", ITEM);
        put(body, "nodeCode", NODE_CODE);
        put(body, "px", 2);
        put(body, "resCode", resCode);
        api.post("play/get/playurl", body, false, new ApiCallback<JSONObject>() {
            @Override public void onSuccess(JSONObject value) {
                JSONObject urls = value.optJSONObject("playUrls");
                JSONObject playres = value.optJSONObject("playres");
                String url = urls == null ? "" : urls.optString("hd", "");
                if (url.isEmpty() && playres != null) url = playres.optString("playurl", "");
                if (url.isEmpty()) callback.onError("没有可用的播放地址"); else callback.onSuccess(url);
            }
            @Override public void onError(String message) { callback.onError(message); }
        });
    }

    public boolean toggleFavorite(Album album) {
        String key = "favorite_" + album.code;
        boolean next = !preferences.getBoolean(key, false);
        preferences.edit().putBoolean(key, next).apply();
        return next;
    }

    public boolean isFavorite(String albumCode) {
        return preferences.getBoolean("favorite_" + albumCode, false);
    }

    public void rememberPlayed(Album album, Episode episode) {
        preferences.edit()
                .putString("last_album_code", album.code)
                .putString("last_album_name", album.name)
                .putString("last_album_image", album.image)
                .putString("last_episode_code", episode.code)
                .putString("last_episode_name", episode.name)
                .apply();
    }

    public Album lastPlayed() {
        String code = preferences.getString("last_album_code", "");
        if (code == null || code.isEmpty()) return null;
        return new Album(code, preferences.getString("last_album_name", "历史播放"),
                preferences.getString("last_album_image", ""), "", "", "", "", 1, 0, 0);
    }

    private JSONObject base() {
        JSONObject body = new JSONObject();
        put(body, "project", PROJECT);
        put(body, "userId", userId);
        return body;
    }

    private ApiCallback<JSONObject> mapAlbums(ApiCallback<List<Album>> callback, String field) {
        return new ApiCallback<JSONObject>() {
            @Override public void onSuccess(JSONObject value) { callback.onSuccess(parseAlbums(value, field)); }
            @Override public void onError(String message) { callback.onError(message); }
        };
    }

    private List<Album> parseAlbums(JSONObject parent, String field) {
        if (parent == null) return Collections.emptyList();
        JSONArray rows = parent.optJSONArray(field);
        if (rows == null) return Collections.emptyList();
        List<Album> result = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.optJSONObject(i);
            if (row != null) result.add(Album.from(row));
        }
        return result;
    }

    private static void put(JSONObject object, String key, Object value) {
        try { object.put(key, value); } catch (Exception ignored) { }
    }
}
