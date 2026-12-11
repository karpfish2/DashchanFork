package com.mishiranu.dashchan.ct07;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLSocketFactory;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Маленький синхронный клиент 2ch. Вызывается только из рабочих потоков. */
final class Api {
    static final String HOST = "https://2ch.hk";
    private static final int MAX_RESPONSE = 16 * 1024 * 1024;
    private static Context context;

    private Api() {}

    /** Вызывается из onCreate до запуска сетевых задач. */
    static void init(Context value) {
        context = value.getApplicationContext();
    }

    static ArrayList<Data.Board> boards() throws IOException, JSONException {
        String text = get(HOST + "/api/mobile/v2/boards");
        JSONArray array;
        if (text.trim().startsWith("[")) {
            array = new JSONArray(text);
        } else {
            array = new JSONObject(text).optJSONArray("boards");
        }
        ArrayList<Data.Board> result = new ArrayList<Data.Board>();
        if (array != null) {
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.optJSONObject(i);
                if (object != null && object.optString("id").length() > 0) {
                    result.add(new Data.Board(object));
                }
            }
        }
        if (result.isEmpty()) {
            throw new IOException("Сервер вернул пустой список досок");
        }
        return result;
    }

    static ArrayList<Data.ThreadItem> catalog(String board) throws IOException, JSONException {
        JSONObject root = new JSONObject(get(HOST + "/" + board + "/catalog.json"));
        JSONArray array = root.optJSONArray("threads");
        ArrayList<Data.ThreadItem> result = new ArrayList<Data.ThreadItem>();
        if (array != null) {
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.optJSONObject(i);
                if (object != null) {
                    result.add(new Data.ThreadItem(object));
                }
            }
        }
        return result;
    }

    static ArrayList<Data.Post> thread(String board, long thread) throws IOException, JSONException {
        JSONObject root = new JSONObject(get(HOST + "/" + board + "/res/" + thread + ".json"));
        ArrayList<Data.Post> result = new ArrayList<Data.Post>();
        JSONArray threads = root.optJSONArray("threads");
        if (threads != null) {
            for (int i = 0; i < threads.length(); i++) {
                JSONObject group = threads.optJSONObject(i);
                JSONArray posts = group == null ? null : group.optJSONArray("posts");
                if (posts != null) {
                    for (int j = 0; j < posts.length(); j++) {
                        JSONObject object = posts.optJSONObject(j);
                        if (object != null) {
                            result.add(new Data.Post(object));
                        }
                    }
                }
            }
        }
        return result;
    }

    static byte[] image(String path) throws IOException {
        String url = path.startsWith("http://") || path.startsWith("https://") ? path : HOST + path;
        return getBytes(url, MAX_RESPONSE);
    }

    private static String get(String url) throws IOException {
        byte[] bytes = getBytes(url, MAX_RESPONSE);
        return new String(bytes, "UTF-8");
    }

    private static byte[] getBytes(String url, int limit) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        if (connection instanceof HttpsURLConnection) {
            SSLSocketFactory factory = Tls.socketFactory(context);
            if (factory != null) {
                ((HttpsURLConnection) connection).setSSLSocketFactory(factory);
            }
        }
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(30000);
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("User-Agent", "Dashchan-CT07/1.0");
        connection.setRequestProperty("Accept", "application/json,image/*,*/*;q=0.8");
        connection.setRequestProperty("Accept-Encoding", "identity");
        try {
            int code = connection.getResponseCode();
            InputStream stream = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
            if (stream == null) {
                throw new IOException("HTTP " + code);
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream(Math.min(32768, limit));
            try {
                byte[] buffer = new byte[16384];
                int total = 0;
                int count;
                while ((count = stream.read(buffer)) != -1) {
                    total += count;
                    if (total > limit) {
                        throw new IOException("Ответ слишком большой");
                    }
                    output.write(buffer, 0, count);
                }
            } finally {
                stream.close();
            }
            if (code < 200 || code >= 300) {
                throw new IOException("HTTP " + code + ": " + errorText(output.toByteArray()));
            }
            return output.toByteArray();
        } finally {
            connection.disconnect();
        }
    }

    private static String errorText(byte[] bytes) {
        String value = new String(bytes).replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
        return value.length() > 120 ? value.substring(0, 120) : value;
    }
}
