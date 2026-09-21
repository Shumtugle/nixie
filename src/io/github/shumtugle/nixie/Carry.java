package io.github.shumtugle.nixie;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * The browser in a file: its settings, its language and its bookmarks, to
 * carry to another phone or to keep for a bad day.
 *
 * What goes in is chosen by name. The open tabs, the history, the log, the
 * cookies and what sites stored are left out; so is anything the browser
 * noted for itself.
 *
 * The file is a zip, and each part inside it is veiled: the bytes are mixed
 * with a fixed pattern, so an address reads as noise to a glance at a chat
 * preview or a mail attachment. This is not encryption and does not claim
 * to be — anyone with this source can read the file — and what is carried
 * is not the kind of thing that would need it.
 */
final class Carry {

    /** The parts: a store of settings, and the names in it that travel. Null takes all. */
    private static final String[][] PARTS = {
        {"keep", "hue", "sat", "val", "solid", "ground", "night", "zoom", "board", "calm",
            "search", "home", "place", "lat", "lon"},
        {"words"},
        {"marks", "marks"},
        {"shelves"},
        {"jar", "wipe", "kept", "out"},
        {"news", "feeds", "hidden"}
    };

    private static final String MARK = "a copy of this browser";
    private static final byte[] PATTERN = {
        0x4e, 0x21, 0x78, 0x13, 0x69, 0x65, 0x7f, 0x2a, 0x5c, 0x31, 0x6b, 0x0e, 0x57, 0x44, 0x3d
    };

    private Carry() {
    }

    /** What a copy holds, told before it is taken. */
    static final class Contents {
        int bookmarks;
        int shelves;
        String language = "";
        final Map<String, JSONObject> parts = new HashMap<String, JSONObject>();
    }

    static byte[] veil(byte[] in) {
        byte[] out = new byte[in.length];
        for (int i = 0; i < in.length; i++) {
            out[i] = (byte) (in[i] ^ PATTERN[i % PATTERN.length] ^ (i * 31 + 7));
        }
        return out;
    }

    // --------------------------------------------------------------- writing

    static void write(Context context, OutputStream sink) throws IOException, JSONException {
        write(context, sink, null);
    }

    /** A copy of the named parts only, or of all of them. */
    static void write(Context context, OutputStream sink, Set<String> only)
            throws IOException, JSONException {
        ZipOutputStream zip = new ZipOutputStream(sink);
        try {
            put(zip, "nixie", new JSONObject().put("what", MARK).put("form", 1)
                .put("when", System.currentTimeMillis()).toString());
            for (int i = 0; i < PARTS.length; i++) {
                if (only == null || only.contains(PARTS[i][0])) {
                    put(zip, PARTS[i][0], dump(context, PARTS[i]).toString());
                }
            }
        } finally {
            zip.close();
        }
    }

    // ------------------------------------------------------ bookmarks, by themselves

    /** Where the bookmarks keep their own copies, inside the browser's folder. */
    static final String SHELF = "Documents/Nixie/Copies/";
    private static final int GENERATIONS = 5;
    private static final android.os.Handler LATER =
        new android.os.Handler(android.os.Looper.getMainLooper());
    private static Runnable pending;

    /**
     * The bookmarks copy themselves a few seconds after they change: a mark
     * added, a mark taken away, a shelf made. Only the bookmarks and their
     * shelves — the settings are copied by hand, since trying a colour and
     * going back is not something to keep five versions of. The last five
     * copies stay; older ones go. The folder is outside the application, so
     * the copies outlive it.
     */
    static synchronized void soon(Context context) {
        final Context app = context.getApplicationContext();
        if (pending != null) {
            LATER.removeCallbacks(pending);
        }
        pending = new Runnable() {
            public void run() {
                new Thread(new Runnable() {
                    public void run() {
                        keepBookmarks(app);
                    }
                }).start();
            }
        };
        LATER.postDelayed(pending, 3000);
    }

    private static synchronized void keepBookmarks(Context context) {
        if (android.os.Build.VERSION.SDK_INT < 29) {
            return;
        }
        HashSet<String> only = new HashSet<String>();
        only.add("marks");
        only.add("shelves");
        only.add("news");
        String name = "bookmarks-" + new java.text.SimpleDateFormat("yyyy-MM-dd-HHmmss",
            java.util.Locale.ROOT).format(new java.util.Date()) + ".zip";
        android.content.ContentResolver files = context.getContentResolver();
        android.net.Uri all = android.provider.MediaStore.Files.getContentUri("external");
        try {
            android.content.ContentValues about = new android.content.ContentValues();
            about.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, name);
            about.put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/zip");
            about.put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, SHELF);
            android.net.Uri made = files.insert(all, about);
            if (made == null) {
                return;
            }
            OutputStream out = files.openOutputStream(made);
            if (out == null) {
                return;
            }
            write(context, out, only);
            Trace.note("bookmarks copied");
        } catch (Exception broken) {
            Trace.note("bookmarks not copied " + broken.getClass().getSimpleName());
            return;
        }
        /* The oldest copies beyond the last few go. */
        android.database.Cursor rows = null;
        try {
            String where = android.provider.MediaStore.MediaColumns.RELATIVE_PATH + " = ? AND "
                + android.provider.MediaStore.MediaColumns.DISPLAY_NAME + " LIKE ?";
            String[] what = {SHELF, "bookmarks-%.zip"};
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                where += " AND " + android.provider.MediaStore.MediaColumns.OWNER_PACKAGE_NAME
                    + " = ?";
                what = new String[] {SHELF, "bookmarks-%.zip", context.getPackageName()};
            }
            rows = files.query(all, new String[] {android.provider.MediaStore.MediaColumns._ID},
                where, what, android.provider.MediaStore.MediaColumns.DISPLAY_NAME + " DESC");
            int seen = 0;
            while (rows != null && rows.moveToNext()) {
                if (++seen > GENERATIONS) {
                    files.delete(android.content.ContentUris.withAppendedId(all,
                        rows.getLong(0)), null, null);
                }
            }
        } catch (RuntimeException broken) {
            Trace.note("old copies not cleared " + broken.getClass().getSimpleName());
        } finally {
            if (rows != null) {
                rows.close();
            }
        }
    }

    private static void put(ZipOutputStream zip, String name, String text) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(veil(text.getBytes("UTF-8")));
        zip.closeEntry();
    }

    /** One store as typed values, so each comes back as what it was. */
    private static JSONObject dump(Context context, String[] part) throws JSONException {
        SharedPreferences store = context.getSharedPreferences(part[0], Context.MODE_PRIVATE);
        HashSet<String> wanted = null;
        if (part.length > 1) {
            wanted = new HashSet<String>();
            for (int i = 1; i < part.length; i++) {
                wanted.add(part[i]);
            }
        }
        JSONObject out = new JSONObject();
        for (Map.Entry<String, ?> e : store.getAll().entrySet()) {
            if (wanted != null && !wanted.contains(e.getKey())) {
                continue;
            }
            Object v = e.getValue();
            JSONObject typed = new JSONObject();
            if (v instanceof String) {
                typed.put("t", "s").put("v", v);
            } else if (v instanceof Integer) {
                typed.put("t", "i").put("v", v);
            } else if (v instanceof Long) {
                typed.put("t", "l").put("v", v);
            } else if (v instanceof Float) {
                typed.put("t", "f").put("v", String.valueOf(v));
            } else if (v instanceof Boolean) {
                typed.put("t", "b").put("v", v);
            } else if (v instanceof Set) {
                JSONArray list = new JSONArray();
                for (Object one : (Set<?>) v) {
                    list.put(String.valueOf(one));
                }
                typed.put("t", "S").put("v", list);
            } else {
                continue;
            }
            out.put(e.getKey(), typed);
        }
        return out;
    }

    // --------------------------------------------------------------- reading

    /** Reads a copy, or returns null when the file is not one. */
    static Contents read(InputStream source) throws IOException {
        Contents found = new Contents();
        boolean ours = false;
        ZipInputStream zip = new ZipInputStream(source);
        try {
            ZipEntry e;
            while ((e = zip.getNextEntry()) != null) {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                byte[] chunk = new byte[16384];
                int got;
                while ((got = zip.read(chunk)) > 0) {
                    bytes.write(chunk, 0, got);
                    if (bytes.size() > 16 * 1024 * 1024) {
                        return null;
                    }
                }
                String text = new String(veil(bytes.toByteArray()), "UTF-8");
                try {
                    JSONObject part = new JSONObject(text);
                    if ("nixie".equals(e.getName())) {
                        ours = MARK.equals(part.optString("what"));
                    } else if (allowed(e.getName())) {
                        found.parts.put(e.getName(), part);
                    }
                } catch (JSONException broken) {
                    return null;
                }
            }
        } finally {
            zip.close();
        }
        if (!ours) {
            return null;
        }
        JSONObject marks = found.parts.get("marks");
        if (marks != null && marks.has("marks")) {
            String list = marks.optJSONObject("marks").optString("v", "");
            for (String line : list.split("\n")) {
                if (line.trim().length() > 0) {
                    found.bookmarks++;
                }
            }
        }
        JSONObject shelves = found.parts.get("shelves");
        if (shelves != null && shelves.has("shelves")) {
            String list = shelves.optJSONObject("shelves").optString("v", "");
            for (String line : list.split("\n")) {
                if (line.trim().length() > 0) {
                    found.shelves++;
                }
            }
        }
        JSONObject words = found.parts.get("words");
        if (words != null && words.has("!name")) {
            found.language = words.optJSONObject("!name").optString("v", "");
        }
        return found;
    }

    private static boolean allowed(String name) {
        for (int i = 0; i < PARTS.length; i++) {
            if (PARTS[i][0].equals(name)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Puts a copy in place. Each carried store has its carried names
     * replaced; names that do not travel, like the open tabs, stay as they
     * are. A language is replaced whole.
     */
    static void take(Context context, Contents copy) throws JSONException {
        for (int i = 0; i < PARTS.length; i++) {
            JSONObject part = copy.parts.get(PARTS[i][0]);
            if (part == null) {
                continue;
            }
            SharedPreferences.Editor edit =
                context.getSharedPreferences(PARTS[i][0], Context.MODE_PRIVATE).edit();
            if (PARTS[i].length == 1) {
                edit.clear();
            } else {
                for (int k = 1; k < PARTS[i].length; k++) {
                    edit.remove(PARTS[i][k]);
                }
            }
            java.util.Iterator<String> names = part.keys();
            while (names.hasNext()) {
                String name = names.next();
                if (PARTS[i].length > 1 && !listed(PARTS[i], name)) {
                    continue;
                }
                JSONObject typed = part.getJSONObject(name);
                String t = typed.optString("t");
                if ("s".equals(t)) {
                    edit.putString(name, typed.getString("v"));
                } else if ("i".equals(t)) {
                    edit.putInt(name, typed.getInt("v"));
                } else if ("l".equals(t)) {
                    edit.putLong(name, typed.getLong("v"));
                } else if ("f".equals(t)) {
                    edit.putFloat(name, Float.parseFloat(typed.getString("v")));
                } else if ("b".equals(t)) {
                    edit.putBoolean(name, typed.getBoolean("v"));
                } else if ("S".equals(t)) {
                    JSONArray list = typed.getJSONArray("v");
                    HashSet<String> set = new HashSet<String>();
                    for (int j = 0; j < list.length(); j++) {
                        set.add(list.getString(j));
                    }
                    edit.putStringSet(name, set);
                }
            }
            edit.commit();
        }
        if (copy.parts.containsKey("marks") || copy.parts.containsKey("shelves")
                || copy.parts.containsKey("news")) {
            soon(context);
        }
    }

    private static boolean listed(String[] part, String name) {
        for (int k = 1; k < part.length; k++) {
            if (part[k].equals(name)) {
                return true;
            }
        }
        return false;
    }

    /** For reading a copy that arrived as bytes. */
    static Contents read(byte[] bytes) throws IOException {
        return read(new ByteArrayInputStream(bytes));
    }
}
