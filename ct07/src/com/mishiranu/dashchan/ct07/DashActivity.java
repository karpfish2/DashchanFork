package com.mishiranu.dashchan.ct07;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.Window;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DashActivity extends Activity implements ImageLoader.Callback {
    static final int BOARDS = 0;
    static final int THREADS = 1;
    static final int POSTS = 2;
    static final int IMAGE = 3;

    final ArrayList<Data.Board> boards = new ArrayList<Data.Board>();
    final ArrayList<Data.ThreadItem> threads = new ArrayList<Data.ThreadItem>();
    final ArrayList<Data.Post> posts = new ArrayList<Data.Post>();
    final ArrayList<Data.Attachment> gallery = new ArrayList<Data.Attachment>();
    int screen = BOARDS;
    int boardIndex;
    int threadIndex;
    int postIndex;
    int postPage;
    int galleryIndex;
    int boardScroll;
    int threadScroll;
    int postScroll;
    boolean loading;
    boolean menuOpen;
    boolean aboutOpen;
    int menuIndex;
    String error;
    String board = "mobi";
    String boardName = "Мобильные устройства";
    long threadNumber;
    Data.ThreadItem currentThread;
    DashView view;
    ImageLoader images;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private int generation;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        Api.init(this);
        images = new ImageLoader(this, this);
        setDefaultBoards();
        view = new DashView(this);
        setContentView(view);
        Uri uri = getIntent().getData();
        if (!openUri(uri)) {
            loadBoards();
        }
    }

    @Override
    public void onImageReady() {
        if (view != null) {
            view.invalidate();
        }
    }

    void changed(boolean rebuild) {
        if (rebuild && view != null) {
            view.rebuildRows();
        }
        if (view != null) {
            view.invalidate();
        }
    }

    void loadBoards() {
        final int request = beginLoading();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final ArrayList<Data.Board> result = Api.boards();
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (request != generation) return;
                            boards.clear();
                            boards.addAll(result);
                            boardIndex = findBoard(board);
                            if (boardIndex < 0) boardIndex = 0;
                            endLoading(null);
                        }
                    });
                } catch (final Throwable failure) {
                    loadFailed(request, failure);
                }
            }
        });
    }

    void openCatalog(Data.Board selected) {
        board = selected.id;
        boardName = selected.name;
        screen = THREADS;
        threads.clear();
        currentThread = null;
        threadIndex = 0;
        threadScroll = 0;
        menuOpen = false;
        loadCatalog();
    }

    void loadCatalog() {
        final int request = beginLoading();
        final String requestedBoard = board;
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final ArrayList<Data.ThreadItem> result = Api.catalog(requestedBoard);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (request != generation) return;
                            threads.clear();
                            threads.addAll(result);
                            threadIndex = Math.min(threadIndex, Math.max(0, threads.size() - 1));
                            endLoading(null);
                        }
                    });
                } catch (final Throwable failure) {
                    loadFailed(request, failure);
                }
            }
        });
    }

    void openThread(Data.ThreadItem selected) {
        currentThread = selected;
        threadNumber = selected.number;
        screen = POSTS;
        posts.clear();
        postIndex = 0;
        postPage = 0;
        postScroll = 0;
        menuOpen = false;
        loadThread();
    }

    void loadThread() {
        final int request = beginLoading();
        final String requestedBoard = board;
        final long requestedThread = threadNumber;
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final ArrayList<Data.Post> result = Api.thread(requestedBoard, requestedThread);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (request != generation) return;
                            posts.clear();
                            posts.addAll(result);
                            postIndex = Math.min(postIndex, Math.max(0, posts.size() - 1));
                            postPage = postIndex / DashView.POSTS_PER_PAGE;
                            endLoading(null);
                        }
                    });
                } catch (final Throwable failure) {
                    loadFailed(request, failure);
                }
            }
        });
    }

    private int beginLoading() {
        loading = true;
        error = null;
        changed(false);
        return ++generation;
    }

    private void endLoading(String failure) {
        loading = false;
        error = failure;
        changed(true);
    }

    private void loadFailed(final int request, Throwable failure) {
        android.util.Log.e("DashchanCT07", "Request failed", failure);
        final String message = readableError(failure);
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (request == generation) endLoading(message);
            }
        });
    }

    private static String readableError(Throwable failure) {
        String value = failure.getMessage();
        if (value == null || value.length() == 0) value = failure.getClass().getSimpleName();
        if (value.contains("Unable to resolve host")) return "Нет сети или DNS";
        if (value.contains("timed out")) return "Тайм-аут соединения";
        if (value.startsWith("HTTP 522")) return "2ch не отвечает (522). Повторите";
        if (value.startsWith("HTTP 403")) return "2ch отклонил запрос (403)";
        if (value.startsWith("HTTP 5")) return "Ошибка сервера 2ch. Повторите";
        if (value.startsWith("Value <")) return "Сервер вернул HTML вместо JSON";
        return value.length() > 120 ? value.substring(0, 120) : value;
    }

    void openGallery() {
        if (posts.isEmpty()) return;
        Data.Post post = posts.get(postIndex);
        gallery.clear();
        galleryIndex = 0;
        boolean selectedHasImage = false;
        for (int i = 0; i < posts.size(); i++) {
            Data.Post item = posts.get(i);
            for (int j = 0; j < item.files.size(); j++) {
                Data.Attachment file = item.files.get(j);
                if (file.isImage()) {
                    if (i == postIndex) {
                        if (!selectedHasImage) galleryIndex = gallery.size();
                        selectedHasImage = true;
                    }
                    gallery.add(file);
                }
            }
        }
        if (selectedHasImage) {
            screen = IMAGE;
            menuOpen = false;
            error = null;
            changed(false);
        } else {
            error = post.files.isEmpty() ? "У поста нет файлов" : "Видео пока не поддерживается";
            changed(false);
        }
    }

    void refresh() {
        menuOpen = false;
        aboutOpen = false;
        images.retryFailed();
        if (loading) {
            changed(false);
            return;
        }
        if (screen == BOARDS) loadBoards();
        else if (screen == THREADS) loadCatalog();
        else if (screen == POSTS) loadThread();
    }

    void showBoards() {
        generation++;
        loading = false;
        screen = BOARDS;
        menuOpen = false;
        aboutOpen = false;
        error = null;
        changed(false);
    }

    boolean goBack() {
        if (aboutOpen) {
            aboutOpen = false;
        } else if (menuOpen) {
            menuOpen = false;
        } else if (screen == IMAGE) {
            screen = POSTS;
        } else if (screen == POSTS) {
            screen = THREADS;
            if (threads.isEmpty()) {
                loadCatalog();
                return true;
            }
        } else if (screen == THREADS) {
            screen = BOARDS;
        } else {
            return false;
        }
        changed(false);
        return true;
    }

    void openMenu() {
        if (aboutOpen) {
            aboutOpen = false;
        } else {
            menuOpen = !menuOpen;
            menuIndex = 0;
        }
        changed(false);
    }

    int menuSize() {
        return screen == BOARDS ? 2 : screen == IMAGE ? 2 : 4;
    }

    String menuTitle(int index) {
        if (index == menuSize() - 1) return "О программе";
        if (screen == BOARDS) return "Обновить доски";
        if (screen == IMAGE) return "Копировать ссылку";
        if (index == 0) return "Обновить";
        if (index == 1) return "Список досок";
        return screen == THREADS ? "Копировать ссылку доски" : "Копировать ссылку треда";
    }

    void performMenu() {
        int action = menuIndex;
        menuOpen = false;
        if (action == menuSize() - 1) {
            aboutOpen = true;
        } else if (screen == BOARDS) {
            loadBoards();
            return;
        } else if (screen == IMAGE) {
            copyCurrentLink();
        } else if (action == 0) {
            refresh();
            return;
        } else if (action == 1) {
            showBoards();
            return;
        } else {
            copyCurrentLink();
        }
        changed(false);
    }

    private void copyCurrentLink() {
        String url = Api.HOST;
        if (screen == IMAGE && !gallery.isEmpty()) {
            url += gallery.get(galleryIndex).path;
        } else if (screen == POSTS) {
            url += "/" + board + "/res/" + threadNumber + ".html";
        } else {
            url += "/" + board + "/";
        }
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText("Dashchan", url));
        error = "Ссылка скопирована";
    }

    private boolean openUri(Uri uri) {
        if (uri == null || uri.getHost() == null) return false;
        String host = uri.getHost().toLowerCase(java.util.Locale.US);
        if (!host.equals("2ch.hk") && !host.endsWith(".2ch.hk")) return false;
        String path = uri.getPath() == null ? "" : uri.getPath();
        Matcher matcher = Pattern.compile("^/([a-z0-9]+)/res/(\\d{1,18})(?:\\.html)?/?$").matcher(path);
        if (!matcher.matches()) return false;
        try {
            board = matcher.group(1);
            threadNumber = Long.parseLong(matcher.group(2));
        } catch (NumberFormatException ignored) {
            return false;
        }
        int knownBoard = findBoard(board);
        boardName = knownBoard >= 0 ? boards.get(knownBoard).name : "/" + board + "/";
        currentThread = null;
        threads.clear();
        posts.clear();
        gallery.clear();
        postIndex = 0;
        postPage = 0;
        postScroll = 0;
        menuOpen = false;
        aboutOpen = false;
        error = null;
        screen = POSTS;
        loadThread();
        return true;
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        openUri(intent.getData());
    }

    private int findBoard(String id) {
        for (int i = 0; i < boards.size(); i++) {
            if (boards.get(i).id.equals(id)) return i;
        }
        return -1;
    }

    private void setDefaultBoards() {
        String[][] values = {{"mobi", "Мобильные устройства", "Техника и софт"},
                {"hw", "Железо и техника", "Техника и софт"},
                {"pr", "Программирование", "Техника и софт"},
                {"s", "Программы", "Техника и софт"},
                {"b", "Бред", "Разное"}, {"a", "Аниме", "Японская культура"},
                {"bo", "Книги", "Тематика"}, {"sci", "Наука", "Тематика"},
                {"spc", "Космос и астрономия", "Тематика"},
                {"diy", "Сделай сам", "Тематика"}, {"mu", "Музыка", "Тематика"},
                {"vg", "Видеоигры", "Японская культура"}};
        for (int i = 0; i < values.length; i++) {
            org.json.JSONObject object = new org.json.JSONObject();
            try {
                object.put("id", values[i][0]);
                object.put("name", values[i][1]);
                object.put("category", values[i][2]);
                boards.add(new Data.Board(object));
            } catch (org.json.JSONException ignored) {}
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();
        if (code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN ||
                code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT ||
                code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER ||
                code == KeyEvent.KEYCODE_MENU || code == KeyEvent.KEYCODE_SOFT_LEFT ||
                code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_SOFT_RIGHT ||
                code == KeyEvent.KEYCODE_CALL || (code >= KeyEvent.KEYCODE_0 && code <= KeyEvent.KEYCODE_9)) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) return view.keyDown(code, event.getRepeatCount());
            if (event.getAction() == KeyEvent.ACTION_UP) return view.keyUp(code);
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public void onBackPressed() {
        if (!goBack()) super.onBackPressed();
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (images != null && level >= TRIM_MEMORY_MODERATE) images.trim();
    }

    @Override
    protected void onDestroy() {
        generation++;
        executor.shutdownNow();
        if (images != null) images.destroy();
        super.onDestroy();
    }
}
