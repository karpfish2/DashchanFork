package com.mishiranu.dashchan.ct07;

import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONObject;

/** Модели публичного JSON API 2ch. Содержат только нужные CT07-клиенту поля. */
final class Data {
    private Data() {}

    static final class Board {
        String id;
        String name;
        String category;

        Board(JSONObject object) {
            id = object.optString("id");
            name = object.optString("name", id);
            category = object.optString("category");
        }
    }

    static final class Attachment {
        String path;
        String thumbnail;
        String name;
        int width;
        int height;
        int type;

        Attachment(JSONObject object) {
            path = object.optString("path");
            thumbnail = object.optString("thumbnail");
            name = object.optString("displayname", object.optString("name"));
            width = object.optInt("width");
            height = object.optInt("height");
            type = object.optInt("type");
        }

        boolean isImage() {
            String value = (path == null || path.length() == 0 ? name : path);
            if (value == null) return false;
            value = value.toLowerCase(java.util.Locale.US);
            return value.endsWith(".jpg") || value.endsWith(".jpeg") || value.endsWith(".png") ||
                    value.endsWith(".gif") || value.endsWith(".webp") || value.endsWith(".bmp");
        }
    }

    static class Post {
        long number;
        String subject;
        String comment;
        String date;
        String name;
        final ArrayList<Attachment> files = new ArrayList<Attachment>();

        Post(JSONObject object) {
            number = object.optLong("num");
            subject = cleanHtml(object.optString("subject"));
            comment = cleanHtml(object.optString("comment"));
            date = cleanHtml(object.optString("date"));
            name = cleanHtml(object.optString("name", "Аноним"));
            JSONArray array = object.optJSONArray("files");
            if (array != null) {
                for (int i = 0; i < array.length(); i++) {
                    JSONObject file = array.optJSONObject(i);
                    if (file != null) {
                        files.add(new Attachment(file));
                    }
                }
            }
        }
    }

    static final class ThreadItem extends Post {
        int postsCount;
        int filesCount;
        int views;

        ThreadItem(JSONObject object) {
            super(object);
            postsCount = object.optInt("posts_count");
            filesCount = object.optInt("files_count", files.size());
            views = object.optInt("views");
            if (subject.length() == 0) {
                subject = "Тред №" + number;
            }
        }
    }

    static String cleanHtml(String html) {
        if (html == null || html.length() == 0) {
            return "";
        }
        String value = html.replaceAll("(?i)<br\\s*/?>", "\n");
        value = value.replaceAll("(?i)</p\\s*>", "\n");
        value = android.text.Html.fromHtml(value).toString();
        value = value.replace('\u00a0', ' ').replaceAll("[ \\t]+\\n", "\n");
        value = value.replaceAll("\\n[ \\t]+", "\n").replaceAll("\\n{3,}", "\n\n");
        return value.trim();
    }
}
