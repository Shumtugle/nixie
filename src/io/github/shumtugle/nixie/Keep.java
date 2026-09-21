package io.github.shumtugle.nixie;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

/**
 * Settings that belong to the owner of the phone, not to the source.
 * The search engine ships as a line of data and is replaceable in the app;
 * the code knows the shape of a query template and nothing about vendors.
 */
public final class Keep {

    private Keep() {
    }

    private static SharedPreferences store(Context context) {
        return context.getSharedPreferences("keep", Context.MODE_PRIVATE);
    }

    public static String search(Context context, String fallback) {
        String kept = store(context).getString("search", "");
        if (kept.trim().length() > 0) {
            return kept.trim();
        }
        return fallback == null ? "" : fallback.trim();
    }

    public static void saveSearch(Context context, String template) {
        store(context).edit().putString("search", template == null ? "" : template.trim()).apply();
    }

    /** Hue, saturation, brightness of the accent, and how solid the chrome is. */
    public static float[] look(Context context) {
        SharedPreferences kept = store(context);
        return new float[] {
            kept.getFloat("hue", 38f),
            kept.getFloat("sat", 0.58f),
            kept.getFloat("val", 1f),
            kept.getInt("solid", 100)
        };
    }

    public static void saveLook(Context context, float hue, float sat, float val, int solid) {
        store(context).edit()
            .putFloat("hue", hue < 0f ? 0f : (hue > 360f ? 360f : hue))
            .putFloat("sat", sat < 0f ? 0f : (sat > 1f ? 1f : sat))
            .putFloat("val", val < 0.4f ? 0.4f : (val > 1f ? 1f : val))
            .putInt("solid", solid < 55 ? 55 : (solid > 100 ? 100 : solid))
            .apply();
    }

    /** How large a page's text is drawn, in percent. */
    public static int zoom(Context context) {
        return store(context).getInt("zoom", 100);
    }

    public static void saveZoom(Context context, int size) {
        store(context).edit().putInt("zoom", size < 70 ? 70 : (size > 200 ? 200 : size))
            .apply();
    }

    /** Whether pages are stripped of their hooks before you read them. */
    public static boolean calm(Context context) {
        return store(context).getBoolean("calm", false);
    }

    public static void saveCalm(Context context, boolean on) {
        store(context).edit().putBoolean("calm", on).apply();
    }

    /** The addresses that were open, and which of them was in front. */
    public static String tabs(Context context) {
        return store(context).getString("tabs", "");
    }

    /**
     * What the engine knows about each kept tab — its history, where it had
     * scrolled — kept in the application's own files, one per tab, in the
     * order of the kept addresses. The engine hands this over as a bundle of
     * byte strings; only those are kept, and a bundle holding anything else
     * is not kept at all, so a change in the engine costs history, never a
     * crash. Written off the main thread.
     */
    public static void saveStates(final Context context, final java.util.List<android.os.Bundle> states) {
        final java.util.ArrayList<java.util.LinkedHashMap<String, byte[]>> packed =
            new java.util.ArrayList<java.util.LinkedHashMap<String, byte[]>>();
        for (int i = 0; i < states.size(); i++) {
            packed.add(bytesOf(states.get(i)));
        }
        new Thread(new Runnable() {
            public void run() {
                synchronized (WRITING) {
                    write(context, packed);
                }
            }
        }).start();
    }

    /** One writer at a time: two quick pauses must not mix their files. */
    private static final Object WRITING = new Object();

    private static void write(Context context,
                              java.util.ArrayList<java.util.LinkedHashMap<String, byte[]>> packed) {
        java.io.File folder = new java.io.File(context.getFilesDir(), "tabs");
        if (!folder.exists() && !folder.mkdirs()) {
            return;
        }
        java.io.File[] old = folder.listFiles();
        for (int i = 0; old != null && i < old.length; i++) {
            old[i].delete();
        }
        for (int i = 0; i < packed.size(); i++) {
            java.util.LinkedHashMap<String, byte[]> one = packed.get(i);
            if (one == null) {
                continue;
            }
            java.io.DataOutputStream out = null;
            try {
                out = new java.io.DataOutputStream(new java.io.BufferedOutputStream(
                    new java.io.FileOutputStream(new java.io.File(folder, i + ".state"))));
                out.writeInt(one.size());
                for (java.util.Map.Entry<String, byte[]> e : one.entrySet()) {
                    out.writeUTF(e.getKey());
                    out.writeInt(e.getValue().length);
                    out.write(e.getValue());
                }
            } catch (java.io.IOException broken) {
                new java.io.File(folder, i + ".state").delete();
            } finally {
                try {
                    if (out != null) {
                        out.close();
                    }
                } catch (java.io.IOException ignored) {
                    // the file is either whole or deleted above
                }
            }
        }
    }

    /** The byte strings of an engine bundle, or null when it holds anything else or too much. */
    private static java.util.LinkedHashMap<String, byte[]> bytesOf(android.os.Bundle state) {
        if (state == null || state.isEmpty()) {
            return null;
        }
        java.util.LinkedHashMap<String, byte[]> out = new java.util.LinkedHashMap<String, byte[]>();
        long total = 0L;
        for (String key : state.keySet()) {
            byte[] value = state.getByteArray(key);
            if (value == null) {
                return null;
            }
            total += value.length;
            out.put(key, value);
        }
        return total > 4L * 1024L * 1024L ? null : out;
    }

    /** The kept engine state of the tab at a kept position, or null. */
    public static android.os.Bundle state(Context context, int index) {
        java.io.File file = new java.io.File(new java.io.File(context.getFilesDir(), "tabs"),
            index + ".state");
        if (!file.exists()) {
            return null;
        }
        java.io.DataInputStream in = null;
        try {
            in = new java.io.DataInputStream(new java.io.BufferedInputStream(
                new java.io.FileInputStream(file)));
            int count = in.readInt();
            if (count <= 0 || count > 16) {
                return null;
            }
            android.os.Bundle state = new android.os.Bundle();
            for (int i = 0; i < count; i++) {
                String key = in.readUTF();
                int length = in.readInt();
                if (length < 0 || length > 4 * 1024 * 1024) {
                    return null;
                }
                byte[] value = new byte[length];
                in.readFully(value);
                state.putByteArray(key, value);
            }
            return state;
        } catch (java.io.IOException broken) {
            return null;
        } finally {
            try {
                if (in != null) {
                    in.close();
                }
            } catch (java.io.IOException ignored) {
                // nothing was kept open
            }
        }
    }

    public static int live(Context context) {
        return store(context).getInt("live", 0);
    }

    public static void saveTabs(Context context, String blob, int live) {
        store(context).edit().putString("tabs", blob == null ? "" : blob)
            .putInt("live", live).apply();
    }

    /** The place the sky is asked about: a name and two numbers, nothing more. */
    public static String[] here(Context context) {
        SharedPreferences kept = store(context);
        String name = kept.getString("place", "");
        if (name.length() == 0) {
            /* No town is shipped with the browser: until the reader names
               one, or the phone says where it stands, there is no place. */
            return new String[] {"", "", ""};
        }
        return new String[] {name, kept.getString("lat", ""), kept.getString("lon", "")};
    }

    public static void saveHere(Context context, String name, String lat, String lon) {
        store(context).edit().putString("place", name).putString("lat", lat)
            .putString("lon", lon).apply();
    }

    /**
     * Whether translation answers itself for now: every line marked instead
     * of turned, so the taking apart and putting back of a page can be tried
     * before a translator exists.
     */
    public static boolean proving(Context context) {
        return store(context).getBoolean("proving", false);
    }

    public static void saveProving(Context context, boolean on) {
        store(context).edit().putBoolean("proving", on).apply();
    }

    /**
     * At night: whether a site's own dark face is shown, or its light one is
     * asked for and darkened by the engine. Some sites write a dark theme
     * they never read themselves — dark blue on black — and for those the
     * second way is the readable one.
     */
    public static boolean dim(Context context) {
        return store(context).getBoolean("dim", false);
    }

    public static void saveDim(Context context, boolean on) {
        store(context).edit().putBoolean("dim", on).apply();
    }

    /** Whether the browser takes the whole screen, hiding the phone's own bars. */
    public static boolean full(Context context) {
        return store(context).getBoolean("full", false);
    }

    public static void saveFull(Context context, boolean on) {
        store(context).edit().putBoolean("full", on).apply();
    }

    /** How much of the accent's colour the ground takes, in percent; none is near black. */
    public static int ground(Context context) {
        return store(context).getInt("ground", 0);
    }

    public static void saveGround(Context context, int depth) {
        store(context).edit().putInt("ground", depth < 0 ? 0 : (depth > 100 ? 100 : depth))
            .apply();
    }

    public static int board(Context context) {
        return store(context).getInt("board", 92);
    }

    public static void saveBoard(Context context, int solid) {
        store(context).edit().putInt("board", solid < 15 ? 15 : (solid > 100 ? 100 : solid))
            .apply();
    }

    /** The address a new tab opens at: the house of the chosen engine. */
    public static String home(Context context, String fallback) {
        String kept = store(context).getString("home", "");
        if (kept.trim().length() > 0) {
            return kept.trim();
        }
        return fallback == null ? "" : fallback.trim();
    }

    public static void saveHome(Context context, String url) {
        store(context).edit().putString("home", url == null ? "" : url.trim()).apply();
    }

    /**
     * The pages a start opens: one, or several, the first of them the one a
     * new tab goes to. Kept as lines; the single house of an engine chosen
     * earlier stands in as the first line until the reader says otherwise.
     */
    public static java.util.ArrayList<String> homes(Context context, String fallback) {
        java.util.ArrayList<String> out = new java.util.ArrayList<String>();
        String kept = store(context).getString("homes", "");
        for (String line : kept.split("\n")) {
            if (line.trim().length() > 0) {
                out.add(line.trim());
            }
        }
        if (out.isEmpty()) {
            String one = home(context, fallback);
            if (one.length() > 0) {
                out.add(one);
            }
        }
        return out;
    }

    public static void saveHomes(Context context, java.util.List<String> pages) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < pages.size(); i++) {
            b.append(pages.get(i).trim()).append('\n');
        }
        store(context).edit().putString("homes", b.toString()).apply();
        saveHome(context, pages.isEmpty() ? "" : pages.get(0));
    }

    /** Day leaves sites as their authors made them; night lets them be darkened. */
    public static boolean night(Context context) {
        return store(context).getBoolean("night", false);
    }

    public static void saveNight(Context context, boolean on) {
        store(context).edit().putBoolean("night", on).apply();
    }

    /** True when the address is a result page of the engine in use. */
    public static boolean isSearch(String url, String template) {
        if (url == null || template == null || template.length() == 0) {
            return false;
        }
        try {
            String one = Uri.parse(url).getHost();
            String two = Uri.parse(template.replace("%s", "x")).getHost();
            if (one == null || two == null) {
                return false;
            }
            if (one.startsWith("www.")) {
                one = one.substring(4);
            }
            if (two.startsWith("www.")) {
                two = two.substring(4);
            }
            return one.equals(two);
        } catch (Exception broken) {
            return false;
        }
    }
}
