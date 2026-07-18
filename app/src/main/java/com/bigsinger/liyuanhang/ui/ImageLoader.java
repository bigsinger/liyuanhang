package com.bigsinger.liyuanhang.ui;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import com.bigsinger.liyuanhang.data.RopApi;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ImageLoader {
    private static final ImageLoader INSTANCE = new ImageLoader();
    private final ExecutorService executor = Executors.newFixedThreadPool(5);
    private final Handler main = new Handler(Looper.getMainLooper());
    private final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(32 * 1024) {
        @Override protected int sizeOf(String key, Bitmap value) { return value.getByteCount() / 1024; }
    };

    private ImageLoader() { }
    public static ImageLoader get() { return INSTANCE; }

    public void load(String path, ImageView target) {
        String url = RopApi.imageUrl(path);
        target.setTag(url);
        if (url.isEmpty()) return;
        Bitmap ready = cache.get(url);
        if (ready != null) {
            target.setImageBitmap(ready);
            return;
        }
        executor.execute(() -> {
            Bitmap bitmap = download(url);
            if (bitmap != null) {
                cache.put(url, bitmap);
                main.post(() -> {
                    if (url.equals(target.getTag())) target.setImageBitmap(bitmap);
                });
            }
        });
    }

    private Bitmap download(String url) {
        try {
            HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(12000);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestProperty("User-Agent", "LiYuanHangTV/1.0");
            try (InputStream input = connection.getInputStream()) {
                return BitmapFactory.decodeStream(input);
            } finally {
                connection.disconnect();
            }
        } catch (Exception ignored) {
            return null;
        }
    }
}
