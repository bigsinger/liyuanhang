package com.bigsinger.liyuanhang.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;

import javax.net.ssl.HttpsURLConnection;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Small dependency-free client for the data contract used by the supplied app. */
public final class RopApi {
    private static final Charset UTF_8 = Charset.forName("UTF-8");
    public static final String API_ROOT = "https://fly.daoran.tv/API_ROP/";
    public static final String AUTH_ROOT = "https://fly.daoran.tv/API_UBP/";
    public static final String PHOTO_ROOT = "https://ottphoto.daoran.tv/HD/";
    private static final String API_HEADER = "SkvyrWqK9QHTdCT12Rhxunjx+WwMTe9y4KwgeASFDhbYabRSPskR0Q==";
    private final ExecutorService executor = Executors.newFixedThreadPool(4);
    private final Handler main = new Handler(Looper.getMainLooper());
    private final File cacheDir;

    public RopApi(Context context) {
        cacheDir = new File(context.getCacheDir(), "rop");
        //noinspection ResultOfMethodCallIgnored
        cacheDir.mkdirs();
    }

    public void post(String endpoint, JSONObject request, boolean allowCache, ApiCallback<JSONObject> callback) {
        postAt(API_ROOT, endpoint, request, allowCache, callback);
    }

    public void postAt(String root, String endpoint, JSONObject request, boolean allowCache,
                       ApiCallback<JSONObject> callback) {
        executor.execute(() -> {
            String key = cacheKey(root + endpoint + request.toString());
            try {
                JSONObject result = execute(root, endpoint, request);
                if (result.optInt("code") != 10000000) {
                    throw new IllegalStateException(result.optString("text", "服务返回异常"));
                }
                writeCache(key, result.toString());
                main.post(() -> callback.onSuccess(result));
            } catch (Exception error) {
                JSONObject cached = allowCache ? readCache(key) : null;
                if (cached != null) {
                    main.post(() -> callback.onSuccess(cached));
                } else {
                    String message = error.getMessage();
                    main.post(() -> callback.onError(message == null ? "网络连接失败" : message));
                }
            }
        });
    }

    private JSONObject execute(String root, String endpoint, JSONObject request) throws Exception {
        URL url = new URL(root + endpoint);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        if (connection instanceof HttpsURLConnection) {
            ((HttpsURLConnection) connection).setSSLSocketFactory(
                    new SSLSocketFactoryCompat(HttpsURLConnection.getDefaultSSLSocketFactory()));
        }
        connection.setRequestMethod("POST");
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(20000);
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json;charset=utf-8");
        connection.setRequestProperty("md5", API_HEADER);
        connection.setRequestProperty("User-Agent", "Dalvik/2.1.0 (Linux; Android TV) LiYuanHang/1.0");
        byte[] body = request.toString().getBytes(UTF_8);
        connection.setFixedLengthStreamingMode(body.length);
        try (OutputStream output = connection.getOutputStream()) {
            output.write(body);
        }
        int status = connection.getResponseCode();
        InputStream input = status >= 200 && status < 300
                ? connection.getInputStream() : connection.getErrorStream();
        String text = readAll(input);
        connection.disconnect();
        if (status < 200 || status >= 300) throw new IllegalStateException("HTTP " + status);
        return new JSONObject(text);
    }

    private String readAll(InputStream input) throws Exception {
        if (input == null) return "";
        StringBuilder result = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) result.append(line);
        }
        return result.toString();
    }

    private void writeCache(String key, String text) {
        try (FileOutputStream output = new FileOutputStream(new File(cacheDir, key))) {
            output.write(text.getBytes(UTF_8));
        } catch (Exception ignored) {
        }
    }

    private JSONObject readCache(String key) {
        File file = new File(cacheDir, key);
        if (!file.isFile()) return null;
        try (FileInputStream input = new FileInputStream(file)) {
            return new JSONObject(readAll(input));
        } catch (Exception ignored) {
            return null;
        }
    }

    private String cacheKey(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(UTF_8));
            StringBuilder result = new StringBuilder();
            for (byte b : digest) result.append(String.format("%02x", b));
            return result + ".json";
        } catch (Exception ignored) {
            return Integer.toHexString(value.hashCode()) + ".json";
        }
    }

    public static String imageUrl(String path) {
        if (path == null || path.isEmpty() || "null".equals(path)) return "";
        if (path.startsWith("http://") || path.startsWith("https://")) return path;
        return PHOTO_ROOT + path.replace(" ", "%20");
    }
}
