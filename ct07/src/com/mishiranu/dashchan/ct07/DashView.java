package com.mishiranu.dashchan.ct07;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import java.util.ArrayList;

/** Весь интерфейс рисуется одним View: никаких сенсорных областей и системного focus search. */
final class DashView extends View {
    static final int POSTS_PER_PAGE = 50;
    private static final int BG = 0xff101216;
    private static final int PANEL = 0xff171a20;
    private static final int SELECT = 0xff29465d;
    private static final int TEXT = 0xffedf0f2;
    private static final int MUTED = 0xffa7b0ba;
    private static final int ACCENT = 0xff70c4e8;
    private static final int GREEN = 0xff8bd39c;
    private static final int DIVIDER = 0xff303640;
    private static final int HEADER = 30;
    private static final int FOOTER = 25;

    private final DashActivity a;
    private final TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF rect = new RectF();
    private Row[] threadRows = new Row[0];
    private Row[] postRows = new Row[0];

    private static final class Row {
        StaticLayout title;
        StaticLayout body;
        StaticLayout meta;
        int height;
        int top;
    }

    DashView(DashActivity activity) {
        super(activity);
        a = activity;
        setFocusable(false);
        setBackgroundColor(BG);
    }

    void rebuildRows() {
        if (a.screen == DashActivity.THREADS || a.threads.size() != threadRows.length) {
            threadRows = buildThreadRows();
        }
        if (a.screen == DashActivity.POSTS || a.posts.size() != postRows.length) {
            postRows = buildPostRows();
        }
    }

    private Row[] buildThreadRows() {
        int width = Math.max(160, getWidth() == 0 ? 240 : getWidth());
        Row[] rows = new Row[a.threads.size()];
        int top = 0;
        for (int i = 0; i < a.threads.size(); i++) {
            Data.ThreadItem item = a.threads.get(i);
            Row row = new Row();
            int textWidth = width - 12 - (item.files.isEmpty() ? 0 : 52);
            row.title = layout(item.subject, textWidth, 13, TEXT, true);
            String comment = item.comment;
            if (comment.length() > 150) comment = comment.substring(0, 150).trim() + "…";
            row.body = layout(comment, textWidth, 12, TEXT, false);
            String meta = "Ответы: " + item.postsCount + "  Файлы: " + item.filesCount;
            if (item.views > 0) meta += "  ○ " + item.views;
            row.meta = layout(meta, width - 12, 10, MUTED, false);
            row.height = row.title.getHeight() + row.body.getHeight() + row.meta.getHeight() + 14;
            row.top = top;
            top += row.height + 1;
            rows[i] = row;
        }
        return rows;
    }

    private Row[] buildPostRows() {
        int width = Math.max(160, getWidth() == 0 ? 240 : getWidth());
        int start = a.postPage * POSTS_PER_PAGE;
        int end = Math.min(a.posts.size(), start + POSTS_PER_PAGE);
        Row[] rows = new Row[Math.max(0, end - start)];
        int top = 0;
        for (int i = start; i < end; i++) {
            Data.Post item = a.posts.get(i);
            Row row = new Row();
            String heading = "№" + item.number + "  " + item.date;
            int textWidth = width - 12 - (item.files.isEmpty() ? 0 : 48);
            row.title = layout(heading, textWidth, 11, ACCENT, true);
            String text = item.subject.length() == 0 ? item.comment : item.subject + "\n" + item.comment;
            row.body = layout(text, textWidth, 12, TEXT, false);
            String meta = item.files.isEmpty() ? "" : filesLabel(item.files);
            row.meta = layout(meta, width - 12, 11, GREEN, false);
            row.height = row.title.getHeight() + row.body.getHeight() + row.meta.getHeight() + 15;
            row.top = top;
            top += row.height + 1;
            rows[i - start] = row;
        }
        return rows;
    }

    private static String filesLabel(ArrayList<Data.Attachment> files) {
        int images = 0;
        int videos = 0;
        for (int i = 0; i < files.size(); i++) {
            if (files.get(i).isImage()) images++; else videos++;
        }
        String value = "";
        if (images > 0) value = "▣ Изображений: " + images;
        if (videos > 0) value += (value.length() > 0 ? "  " : "") + "▶ Видео: " + videos;
        return value + "  · OK";
    }

    private StaticLayout layout(String text, int width, float size, int color, boolean bold) {
        TextPaint rowPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        rowPaint.setTextSize(size);
        rowPaint.setColor(color);
        rowPaint.setFakeBoldText(bold);
        return new StaticLayout(text == null ? "" : text, rowPaint, Math.max(20, width),
                Layout.Alignment.ALIGN_NORMAL, 1.08f, 0f, false);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        rebuildRows();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        canvas.drawColor(BG);
        drawHeader(canvas, width);
        canvas.save();
        canvas.clipRect(0, HEADER, width, height - FOOTER);
        if (a.screen == DashActivity.IMAGE) drawImage(canvas, width, height);
        else drawList(canvas, width, height);
        canvas.restore();
        drawMessage(canvas, width, height);
        drawFooter(canvas, width, height);
        if (a.menuOpen) drawMenu(canvas, width, height);
        if (a.aboutOpen) drawAbout(canvas, width, height);
    }

    private void drawHeader(Canvas canvas, int width) {
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(PANEL);
        canvas.drawRect(0, 0, width, HEADER, fill);
        String title;
        if (a.screen == DashActivity.BOARDS) title = "Dashchan · 2ch";
        else if (a.screen == DashActivity.THREADS) title = "/" + a.board + "/ · " + a.threads.size() + " тредов";
        else if (a.screen == DashActivity.POSTS) title = "№" + a.threadNumber + " · " + a.posts.size() +
                (a.posts.size() > POSTS_PER_PAGE ? " · стр." + (a.postPage + 1) : "");
        else title = "Файл " + (a.galleryIndex + 1) + "/" + a.gallery.size();
        text(canvas, title, 7, 20, 14, TEXT, true);
        if (a.loading) textRight(canvas, "загрузка…", width - 7, 20, 10, GREEN, false);
        fill.setColor(DIVIDER);
        canvas.drawRect(0, HEADER - 1, width, HEADER, fill);
    }

    private void drawList(Canvas canvas, int width, int height) {
        int size;
        if (a.screen == DashActivity.BOARDS) size = a.boards.size();
        else if (a.screen == DashActivity.THREADS) size = a.threads.size();
        else size = a.posts.size();
        if (size == 0) {
            textCenter(canvas, a.loading ? "Загрузка…" : "Здесь пока пусто", width / 2,
                    (height + HEADER - FOOTER) / 2, 13, MUTED, false);
            return;
        }
        if (a.screen == DashActivity.BOARDS) drawBoards(canvas, width, height);
        else if (a.screen == DashActivity.THREADS) drawThreads(canvas, width, height);
        else drawPosts(canvas, width, height);
    }

    private void drawBoards(Canvas canvas, int width, int height) {
        int rowHeight = 42;
        int visible = Math.max(1, (height - HEADER - FOOTER) / rowHeight);
        a.boardIndex = clamp(a.boardIndex, 0, a.boards.size() - 1);
        if (a.boardIndex < a.boardScroll) a.boardScroll = a.boardIndex;
        if (a.boardIndex >= a.boardScroll + visible) a.boardScroll = a.boardIndex - visible + 1;
        a.boardScroll = clamp(a.boardScroll, 0, Math.max(0, a.boards.size() - visible));
        for (int i = a.boardScroll; i < a.boards.size() && i < a.boardScroll + visible + 1; i++) {
            int y = HEADER + (i - a.boardScroll) * rowHeight;
            if (i == a.boardIndex) selection(canvas, width, y, rowHeight);
            Data.Board board = a.boards.get(i);
            text(canvas, "/" + board.id + "/ — " + board.name, 8, y + 18, 13, TEXT, true);
            text(canvas, board.category, 8, y + 34, 10, MUTED, false);
            separator(canvas, width, y + rowHeight);
        }
        scrollbar(canvas, width, height, a.boardScroll, visible, a.boards.size());
    }

    private void drawThreads(Canvas canvas, int width, int height) {
        if (threadRows.length != a.threads.size()) threadRows = buildThreadRows();
        a.threadIndex = clamp(a.threadIndex, 0, a.threads.size() - 1);
        a.threadScroll = ensureVisible(threadRows, a.threadIndex, a.threadScroll, height);
        int bottom = height - FOOTER;
        for (int i = 0; i < a.threads.size(); i++) {
            Row row = threadRows[i];
            int y = HEADER + row.top - a.threadScroll;
            if (y > bottom || y + row.height < HEADER) continue;
            if (i == a.threadIndex) selection(canvas, width, y, row.height);
            Data.ThreadItem item = a.threads.get(i);
            int textWidth = width - 12 - (item.files.isEmpty() ? 0 : 52);
            drawLayout(canvas, row.title, 6, y + 4);
            drawLayout(canvas, row.body, 6, y + 4 + row.title.getHeight());
            drawLayout(canvas, row.meta, 6, y + 7 + row.title.getHeight() + row.body.getHeight());
            if (!item.files.isEmpty()) {
                Bitmap bitmap = a.images.get(item.files.get(0).thumbnail, false);
                if (bitmap != null) bitmap(canvas, bitmap, width - 52, y + 5, 46, 46);
                else placeholder(canvas, width - 52, y + 5, 46, 46);
            }
            separator(canvas, width, y + row.height);
        }
        scrollbar(canvas, width, height, a.threadScroll, bottom - HEADER, totalHeight(threadRows));
    }

    private void drawPosts(Canvas canvas, int width, int height) {
        int start = a.postPage * POSTS_PER_PAGE;
        int count = Math.max(0, Math.min(a.posts.size(), start + POSTS_PER_PAGE) - start);
        if (postRows.length != count) postRows = buildPostRows();
        a.postIndex = clamp(a.postIndex, start, Math.max(start, a.posts.size() - 1));
        int selected = a.postIndex - start;
        a.postScroll = ensureVisible(postRows, selected, a.postScroll, height);
        int bottom = height - FOOTER;
        for (int i = 0; i < count; i++) {
            Row row = postRows[i];
            int y = HEADER + row.top - a.postScroll;
            if (y > bottom || y + row.height < HEADER) continue;
            if (i == selected) selection(canvas, width, y, row.height);
            Data.Post item = a.posts.get(start + i);
            drawLayout(canvas, row.title, 6, y + 4);
            int bodyY = y + 4 + row.title.getHeight();
            drawLayout(canvas, row.body, 6, bodyY);
            drawLayout(canvas, row.meta, 6, bodyY + row.body.getHeight() + 2);
            if (!item.files.isEmpty()) {
                Bitmap bitmap = a.images.get(item.files.get(0).thumbnail, false);
                if (bitmap != null) {
                    int size = Math.min(42, Math.max(20, row.height - 12));
                    bitmap(canvas, bitmap, width - size - 5, y + 5, size, size);
                }
            }
            separator(canvas, width, y + row.height);
        }
        scrollbar(canvas, width, height, a.postScroll, bottom - HEADER, totalHeight(postRows));
    }

    private int ensureVisible(Row[] rows, int index, int scroll, int height) {
        if (rows.length == 0) return 0;
        int viewport = height - HEADER - FOOTER;
        Row row = rows[index];
        if (row.height > viewport) {
            scroll = clamp(scroll, row.top, row.top + row.height - viewport);
        } else {
            if (row.top < scroll) scroll = row.top;
            if (row.top + row.height > scroll + viewport) scroll = row.top + row.height - viewport;
        }
        return clamp(scroll, 0, Math.max(0, totalHeight(rows) - viewport));
    }

    private static int totalHeight(Row[] rows) {
        return rows.length == 0 ? 0 : rows[rows.length - 1].top + rows[rows.length - 1].height;
    }

    private void drawImage(Canvas canvas, int width, int height) {
        canvas.drawColor(0xff000000);
        if (a.gallery.isEmpty()) return;
        a.galleryIndex = clamp(a.galleryIndex, 0, a.gallery.size() - 1);
        Data.Attachment file = a.gallery.get(a.galleryIndex);
        Bitmap bitmap = a.images.get(file.path, true);
        if (bitmap != null) {
            int available = height - HEADER - FOOTER;
            float scale = Math.min((float) width / bitmap.getWidth(), (float) available / bitmap.getHeight());
            float w = bitmap.getWidth() * scale;
            float h = bitmap.getHeight() * scale;
            bitmap(canvas, bitmap, (width - w) / 2, HEADER + (available - h) / 2, w, h);
        } else {
            String message = a.images.isFailed(file.path, true) ? "Не удалось загрузить" : "Загрузка изображения…";
            textCenter(canvas, message, width / 2, (height + HEADER) / 2, 13, MUTED, false);
        }
        textCenter(canvas, file.name, width / 2, height - FOOTER - 5, 10, MUTED, false);
    }

    private void drawMessage(Canvas canvas, int width, int height) {
        if (a.error == null || a.error.length() == 0 || a.menuOpen || a.aboutOpen) return;
        int y = height - FOOTER - 23;
        fill.setColor(a.error.startsWith("Ссылка") ? 0xff254a32 : 0xff5a2929);
        canvas.drawRect(0, y, width, y + 23, fill);
        text(canvas, a.error, 6, y + 16, 10, TEXT, false);
    }

    private void drawFooter(Canvas canvas, int width, int height) {
        int y = height - FOOTER;
        fill.setColor(PANEL);
        canvas.drawRect(0, y, width, height, fill);
        fill.setColor(DIVIDER);
        canvas.drawRect(0, y, width, y + 1, fill);
        String center;
        String right;
        if (a.aboutOpen || a.menuOpen) {
            center = "Выбрать";
            right = "Закрыть";
        } else if (a.screen == DashActivity.BOARDS) {
            center = "Открыть";
            right = "Выход";
        } else if (a.screen == DashActivity.THREADS) {
            center = "Читать";
            right = "Доски";
        } else if (a.screen == DashActivity.POSTS) {
            center = "Файлы";
            right = "Каталог";
        } else {
            center = "Далее";
            right = "К постам";
        }
        text(canvas, "Меню", 6, height - 8, 11, TEXT, false);
        textCenter(canvas, center, width / 2, height - 8, 11, TEXT, false);
        textRight(canvas, right, width - 6, height - 8, 11, TEXT, false);
    }

    private void drawMenu(Canvas canvas, int width, int height) {
        canvas.drawColor(0x99000000);
        int itemHeight = 36;
        int boxHeight = a.menuSize() * itemHeight + 38;
        int left = 12;
        int top = Math.max(HEADER + 4, (height - boxHeight) / 2);
        fill.setColor(0xff20252d);
        canvas.drawRect(left, top, width - left, top + boxHeight, fill);
        text(canvas, "Меню", left + 10, top + 24, 15, TEXT, true);
        for (int i = 0; i < a.menuSize(); i++) {
            int y = top + 34 + i * itemHeight;
            if (i == a.menuIndex) {
                fill.setColor(SELECT);
                canvas.drawRect(left + 4, y, width - left - 4, y + itemHeight, fill);
            }
            text(canvas, a.menuTitle(i), left + 12, y + 24, 12, TEXT, i == a.menuIndex);
        }
    }

    private void drawAbout(Canvas canvas, int width, int height) {
        canvas.drawColor(0xfa101216);
        int y = HEADER + 24;
        textCenter(canvas, "Dashchan CT07", width / 2, y, 18, TEXT, true);
        y += 29;
        textCenter(canvas, "Кнопочный клиент 2ch", width / 2, y, 12, ACCENT, false);
        y += 28;
        String[] lines = {"↑ ↓ — выбор", "← → — ±5 пунктов", "OK — открыть / файлы",
                "Зелёная — обновить", "Меню — действия", "Назад — предыдущий экран", "",
                "1–9 — быстрый выбор", "Без сенсора · без AndroidX"};
        for (int i = 0; i < lines.length; i++) {
            textCenter(canvas, lines[i], width / 2, y, 11, i == lines.length - 1 ? GREEN : TEXT, false);
            y += 20;
        }
    }

    private void selection(Canvas canvas, int width, int y, int height) {
        fill.setColor(SELECT);
        canvas.drawRect(0, y, width, y + height, fill);
        fill.setColor(ACCENT);
        canvas.drawRect(0, y, 3, y + height, fill);
    }

    private void separator(Canvas canvas, int width, int y) {
        fill.setColor(DIVIDER);
        canvas.drawRect(5, y, width - 5, y + 1, fill);
    }

    private void placeholder(Canvas canvas, float x, float y, float width, float height) {
        fill.setColor(0xff303640);
        canvas.drawRect(x, y, x + width, y + height, fill);
        textCenter(canvas, "…", x + width / 2, y + height / 2 + 4, 14, MUTED, false);
    }

    private void bitmap(Canvas canvas, Bitmap bitmap, float x, float y, float width, float height) {
        rect.set(x, y, x + width, y + height);
        fill.setColor(0xff000000);
        canvas.drawRect(rect, fill);
        float scale = Math.min(width / bitmap.getWidth(), height / bitmap.getHeight());
        float w = bitmap.getWidth() * scale;
        float h = bitmap.getHeight() * scale;
        RectF target = new RectF(x + (width - w) / 2, y + (height - h) / 2,
                x + (width + w) / 2, y + (height + h) / 2);
        canvas.drawBitmap(bitmap, null, target, bitmapPaint);
    }

    private void scrollbar(Canvas canvas, int width, int height, int scroll, int viewport, int total) {
        if (total <= viewport || viewport <= 0) return;
        int body = height - HEADER - FOOTER;
        int bar = Math.max(16, body * viewport / total);
        int y = HEADER + (body - bar) * scroll / Math.max(1, total - viewport);
        fill.setColor(0xff596674);
        canvas.drawRect(width - 3, y, width, y + bar, fill);
    }

    private void drawLayout(Canvas canvas, StaticLayout layout, float x, float y) {
        canvas.save();
        canvas.translate(x, y);
        layout.draw(canvas);
        canvas.restore();
    }

    private void text(Canvas canvas, String value, float x, float y, float size, int color, boolean bold) {
        paint.setTextSize(size);
        paint.setColor(color);
        paint.setFakeBoldText(bold);
        CharSequence fitted = TextUtils.ellipsize(value == null ? "" : value, paint,
                getWidth() - x - 5, TextUtils.TruncateAt.END);
        canvas.drawText(fitted.toString(), x, y, paint);
    }

    private void textCenter(Canvas canvas, String value, float x, float y, float size, int color, boolean bold) {
        paint.setTextSize(size);
        paint.setColor(color);
        paint.setFakeBoldText(bold);
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(value == null ? "" : value, x, y, paint);
        paint.setTextAlign(Paint.Align.LEFT);
    }

    private void textRight(Canvas canvas, String value, float x, float y, float size, int color, boolean bold) {
        paint.setTextSize(size);
        paint.setColor(color);
        paint.setFakeBoldText(bold);
        paint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(value == null ? "" : value, x, y, paint);
        paint.setTextAlign(Paint.Align.LEFT);
    }

    boolean keyDown(int code, int repeat) {
        if (code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_SOFT_RIGHT) {
            if (repeat == 0 && !a.goBack()) a.finish();
            return true;
        }
        if (code == KeyEvent.KEYCODE_MENU || code == KeyEvent.KEYCODE_SOFT_LEFT) {
            if (repeat == 0) a.openMenu();
            return true;
        }
        if (code == KeyEvent.KEYCODE_CALL) {
            if (repeat == 0 && a.screen != DashActivity.IMAGE) a.refresh();
            return true;
        }
        if (a.aboutOpen) return true;
        if (a.menuOpen) {
            if (code == KeyEvent.KEYCODE_DPAD_UP) a.menuIndex = (a.menuIndex + a.menuSize() - 1) % a.menuSize();
            else if (code == KeyEvent.KEYCODE_DPAD_DOWN) a.menuIndex = (a.menuIndex + 1) % a.menuSize();
            invalidate();
            return true;
        }
        if (code == KeyEvent.KEYCODE_DPAD_UP) move(-1);
        else if (code == KeyEvent.KEYCODE_DPAD_DOWN) move(1);
        else if (code == KeyEvent.KEYCODE_DPAD_LEFT) move(-5);
        else if (code == KeyEvent.KEYCODE_DPAD_RIGHT) move(5);
        else if (code >= KeyEvent.KEYCODE_1 && code <= KeyEvent.KEYCODE_9 && repeat == 0) {
            selectNumber(code - KeyEvent.KEYCODE_0);
        }
        invalidate();
        return true;
    }

    boolean keyUp(int code) {
        if ((code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER) && !a.aboutOpen) {
            activate();
        } else if (a.aboutOpen && (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER)) {
            a.aboutOpen = false;
        }
        invalidate();
        return true;
    }

    private void move(int delta) {
        if (a.screen == DashActivity.BOARDS) a.boardIndex = clamp(a.boardIndex + delta, 0, a.boards.size() - 1);
        else if (a.screen == DashActivity.THREADS) a.threadIndex = clamp(a.threadIndex + delta, 0, a.threads.size() - 1);
        else if (a.screen == DashActivity.POSTS) {
            int start = a.postPage * POSTS_PER_PAGE;
            int selected = a.postIndex - start;
            int viewport = getHeight() - HEADER - FOOTER;
            if (selected >= 0 && selected < postRows.length && (delta == 1 || delta == -1)) {
                Row row = postRows[selected];
                int last = row.top + row.height - viewport;
                if (delta == 1 && row.height > viewport && a.postScroll < last) {
                    a.postScroll = Math.min(last, a.postScroll + Math.max(40, viewport - 30));
                    return;
                }
                if (delta == -1 && row.height > viewport && a.postScroll > row.top) {
                    a.postScroll = Math.max(row.top, a.postScroll - Math.max(40, viewport - 30));
                    return;
                }
            }
            int oldPage = a.postPage;
            a.postIndex = clamp(a.postIndex + delta, 0, a.posts.size() - 1);
            a.postPage = a.postIndex / POSTS_PER_PAGE;
            if (oldPage != a.postPage) {
                a.postScroll = 0;
                postRows = buildPostRows();
            }
            if (delta < 0) {
                int newSelected = a.postIndex - a.postPage * POSTS_PER_PAGE;
                if (newSelected >= 0 && newSelected < postRows.length) {
                    Row row = postRows[newSelected];
                    if (row.height > viewport) a.postScroll = row.top + row.height - viewport;
                }
            }
        } else if (!a.gallery.isEmpty()) {
            int step = delta < 0 ? -1 : 1;
            a.galleryIndex = (a.galleryIndex + step + a.gallery.size()) % a.gallery.size();
        }
    }

    private void selectNumber(int number) {
        int index = number - 1;
        if (a.screen == DashActivity.BOARDS && index < a.boards.size()) a.boardIndex = index;
        else if (a.screen == DashActivity.THREADS && index < a.threads.size()) a.threadIndex = index;
        else if (a.screen == DashActivity.POSTS) {
            int start = a.postPage * POSTS_PER_PAGE;
            if (start + index < Math.min(a.posts.size(), start + POSTS_PER_PAGE)) a.postIndex = start + index;
        }
    }

    private void activate() {
        if (a.menuOpen) {
            a.performMenu();
        } else if (a.loading && ((a.screen == DashActivity.THREADS && a.threads.isEmpty()) ||
                (a.screen == DashActivity.POSTS && a.posts.isEmpty()))) {
            return;
        } else if (a.screen == DashActivity.BOARDS && !a.boards.isEmpty()) {
            a.openCatalog(a.boards.get(a.boardIndex));
        } else if (a.screen == DashActivity.THREADS && !a.threads.isEmpty()) {
            a.openThread(a.threads.get(a.threadIndex));
        } else if (a.screen == DashActivity.POSTS) {
            a.openGallery();
        } else if (a.screen == DashActivity.IMAGE && !a.gallery.isEmpty()) {
            a.galleryIndex = (a.galleryIndex + 1) % a.gallery.size();
        }
        invalidate();
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
