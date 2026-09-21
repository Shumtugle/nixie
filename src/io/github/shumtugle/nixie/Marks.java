package io.github.shumtugle.nixie;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;

/**
 * Two lists the home page is made of: marks the owner set by hand, and the
 * last addresses the browser saw. Both are plain lines, url and title on one
 * line, so the whole store can be read by eye and carried in a text file.
 */
public final class Marks {

    private static final int RECENT_KEEP = 12;
    private static final String SPLIT = "\t";

    private Marks() {
    }

    private static SharedPreferences store(Context context) {
        return context.getSharedPreferences("marks", Context.MODE_PRIVATE);
    }

    private static ArrayList<String[]> parse(String blob) {
        ArrayList<String[]> out = new ArrayList<String[]>();
        if (blob == null || blob.length() == 0) {
            return out;
        }
        String[] lines = blob.split("\n");
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().length() == 0) {
                continue;
            }
            String[] parts = lines[i].split(SPLIT);
            out.add(new String[] {
                parts.length > 0 ? parts[0].trim() : "",
                parts.length > 1 ? parts[1].trim() : "",
                parts.length > 2 ? parts[2].trim() : ""
            });
        }
        return out;
    }

    private static String write(ArrayList<String[]> rows) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < rows.size(); i++) {
            String[] row = rows.get(i);
            b.append(row[0]).append(SPLIT).append(row.length > 1 ? row[1] : "")
                .append(SPLIT).append(row.length > 2 ? row[2] : "").append('\n');
        }
        return b.toString();
    }

    public static ArrayList<String[]> marks(Context context) {
        return parse(store(context).getString("marks", ""));
    }

    public static ArrayList<String[]> recent(Context context) {
        return parse(store(context).getString("recent", ""));
    }

    public static boolean marked(Context context, String url) {
        ArrayList<String[]> rows = marks(context);
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i)[0].equals(url)) {
                return true;
            }
        }
        return false;
    }

    /** Adding a mark that is already there removes it — one word, both ways. */
    public static void mark(Context context, String url, String title) {
        mark(context, url, title, "");
    }

    /** The third field is the word the page used about itself, if it used one. */
    public static void mark(Context context, String url, String title, String said) {
        if (url == null || url.length() == 0 || url.startsWith("about:")) {
            return;
        }
        ArrayList<String[]> rows = marks(context);
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i)[0].equals(url)) {
                rows.remove(i);
                store(context).edit().putString("marks", write(rows)).apply();
                Carry.soon(context);
                return;
            }
        }
        rows.add(0, new String[] {url, title == null ? "" : title,
            said == null ? "" : said});
        store(context).edit().putString("marks", write(rows)).apply();
        Carry.soon(context);
    }

    public static void forget(Context context, String url) {
        ArrayList<String[]> rows = marks(context);
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i)[0].equals(url)) {
                rows.remove(i);
                break;
            }
        }
        store(context).edit().putString("marks", write(rows)).apply();
        Carry.soon(context);
    }

    public static void visit(Context context, String url, String title) {
        if (url == null || url.length() == 0 || url.startsWith("about:")) {
            return;
        }
        String name = title == null ? "" : title.trim();
        ArrayList<String[]> rows = recent(context);
        for (int i = rows.size() - 1; i >= 0; i--) {
            boolean sameUrl = rows.get(i)[0].equals(url);
            boolean sameName = name.length() > 0 && rows.get(i)[1].equals(name);
            if (sameUrl || sameName) {
                rows.remove(i);
            }
        }
        rows.add(0, new String[] {url, name, ""});
        while (rows.size() > RECENT_KEEP) {
            rows.remove(rows.size() - 1);
        }
        store(context).edit().putString("recent", write(rows)).apply();
    }

    /** Forget one visit, without touching the rest. */
    public static void forgetSeen(Context context, String url) {
        ArrayList<String[]> rows = recent(context);
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i)[0].equals(url)) {
                rows.remove(i);
                break;
            }
        }
        store(context).edit().putString("recent", write(rows)).apply();
    }

    public static void clearRecent(Context context) {
        store(context).edit().putString("recent", "").apply();
    }
}
