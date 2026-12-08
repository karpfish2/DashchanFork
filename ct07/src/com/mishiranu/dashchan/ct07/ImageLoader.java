package com.mishiranu.dashchan.ct07;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;
import java.util.HashSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Миниатюры и полные картинки: один поток, RGB_565 и кеш примерно на 4 МБ. */
final class ImageLoader {
    interface Callback {
        void onImageReady();
    }

    private final Activity activity;
    private final Callback callback;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final HashSet<String> pending = new HashSet<String>();
    private final HashSet<String> failed = new HashSet<String>();
    private final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(4096) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return Math.max(1, (value.getByteCount() + 1023) / 1024);
        }
    };
    private volatile boolean destroyed;

    ImageLoader(Activity activity, Callback callback) {
        this.activity = activity;
        this.callback = callback;
    }

    Bitmap get(String path, boolean full) {
        if (path == null || path.length() == 0) {
            return null;
        }
        String key = (full ? "full:" : "thumb:") + path;
        Bitmap bitmap = cache.get(key);
        if (bitmap != null) {
            return bitmap;
        }
        synchronized (pending) {
            if (destroyed || pending.contains(key) || failed.contains(key)) {
                return null;
            }
            pending.add(key);
        }
        final String requestKey = key;
        final boolean requestFull = full;
        final String requestPath = path;
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    byte[] bytes = Api.image(requestPath);
                    BitmapFactory.Options bounds = new BitmapFactory.Options();
                    bounds.inJustDecodeBounds = true;
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
                    int sample = 1;
                    int max = requestFull ? 1400 : 320;
                    while (bounds.outWidth / sample > max || bounds.outHeight / sample > max) {
                        sample *= 2;
                    }
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inSampleSize = sample;
                    options.inPreferredConfig = Bitmap.Config.RGB_565;
                    Bitmap decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
                    if (decoded == null) throw new java.io.IOException("Формат изображения не поддерживается");
                    if (!destroyed) {
                        activity.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (!destroyed) {
                                    cache.put(requestKey, decoded);
                                    callback.onImageReady();
                                }
                            }
                        });
                    }
                } catch (Throwable error) {
                    synchronized (pending) {
                        failed.add(requestKey);
                    }
                    android.util.Log.e("DashchanCT07", "Image: " + requestPath, error);
                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!destroyed) callback.onImageReady();
                        }
                    });
                } finally {
                    synchronized (pending) {
                        pending.remove(requestKey);
                    }
                }
            }
        });
        return null;
    }

    void retryFailed() {
        synchronized (pending) {
            failed.clear();
        }
    }

    boolean isFailed(String path, boolean full) {
        synchronized (pending) {
            return failed.contains((full ? "full:" : "thumb:") + path);
        }
    }

    void trim() {
        cache.evictAll();
        synchronized (pending) {
            failed.clear();
        }
    }

    void destroy() {
        destroyed = true;
        executor.shutdownNow();
        trim();
    }
}
