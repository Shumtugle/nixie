package io.github.shumtugle.nixie;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * The languages the browser can translate from, as pieces fetched once and
 * kept on the phone.
 *
 * Each piece turns one language into another; a pair is written "es-en".
 * There is a piece from every language into English and one from English
 * into Russian, so whatever goes into Russian goes through English: two
 * pieces, one call. Which pieces exist, how much they weigh and what their
 * sums are is written inside the package; a file that does not match its
 * sum is thrown away unread.
 *
 * They live where the phone's own backups do not look: they are heavy, and
 * can always be fetched again.
 */
final class Stock {

    static final String HUB = "en";

    /** How a fetch goes; told off the main thread. */
    interface Heard {
        void step(int percent);

        /** Null when all is on the phone, otherwise the dictionary's word for what went wrong. */
        void done(String trouble);
    }

    static final class Piece {
        String pair;
        String tag;
        String sum;
        long bytes;
        final ArrayList<String> from = new ArrayList<String>();
    }

    private static LinkedHashMap<String, Piece> pieces;
    private static volatile boolean busy;
    private static volatile boolean stop;
    private static volatile int percent;
    private static volatile String fetching = "";

    private Stock() {
    }

    static synchronized Map<String, Piece> all(Context context) {
        if (pieces != null) {
            return pieces;
        }
        LinkedHashMap<String, Piece> made = new LinkedHashMap<String, Piece>();
        try {
            InputStream in = context.getAssets().open("pieces.json");
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            for (int n; (n = in.read(chunk)) > 0; ) {
                out.write(chunk, 0, n);
            }
            in.close();
            JSONArray list = new JSONArray(new String(out.toByteArray(), "UTF-8"));
            for (int i = 0; i < list.length(); i++) {
                JSONObject one = list.getJSONObject(i);
                Piece p = new Piece();
                p.pair = one.getString("pair");
                p.tag = one.getString("tag");
                p.sum = one.getString("sha256");
                p.bytes = one.getLong("bytes");
                JSONArray from = one.getJSONArray("from");
                for (int k = 0; k < from.length(); k++) {
                    p.from.add(from.getString(k));
                }
                made.put(p.pair, p);
            }
        } catch (Exception broken) {
            Trace.note("the list of languages is unreadable " + broken.getClass().getSimpleName());
        }
        pieces = made;
        return pieces;
    }

    /** The languages a page can be translated into. */
    static List<String> targets() {
        ArrayList<String> list = new ArrayList<String>();
        list.add("ru");
        list.add(HUB);
        return list;
    }

    /** The languages that can come into this one, by code. */
    static List<String> sources(Context context, String into) {
        ArrayList<String> list = new ArrayList<String>();
        for (String pair : all(context).keySet()) {
            String from = pair.substring(0, pair.indexOf('-'));
            if (!from.equals(into) && !list.contains(from) && way(context, from, into) != null) {
                list.add(from);
            }
        }
        return list;
    }

    /** The pairs that lead from one language to another, one or two; null when none do. */
    static List<String> way(Context context, String from, String into) {
        ArrayList<String> list = new ArrayList<String>();
        if (from.equals(into) || from.length() == 0) {
            return null;
        }
        if (all(context).containsKey(from + "-" + into)) {
            list.add(from + "-" + into);
            return list;
        }
        if (all(context).containsKey(from + "-" + HUB)
                && all(context).containsKey(HUB + "-" + into)) {
            list.add(from + "-" + HUB);
            list.add(HUB + "-" + into);
            return list;
        }
        return null;
    }

    /** Those of the pairs that are not on the phone yet. */
    static List<String> missing(Context context, List<String> way) {
        ArrayList<String> list = new ArrayList<String>();
        for (String pair : way) {
            if (!ready(context, pair)) {
                list.add(pair);
            }
        }
        return list;
    }

    static long weigh(Context context, List<String> pairs) {
        long sum = 0;
        for (String pair : pairs) {
            Piece p = all(context).get(pair);
            sum += p == null ? 0 : p.bytes;
        }
        return sum;
    }

    static boolean ready(Context context, String pair) {
        Piece p = all(context).get(pair);
        return p != null && new File(home(context, p), "whole").exists();
    }

    /** The languages a removal would take: one pair, or its own half of a road through the hub. */
    static void remove(Context context, String from, String into) {
        List<String> way = way(context, from, into);
        if (way == null) {
            return;
        }
        Piece p = all(context).get(way.get(0));
        wipe(home(context, p));
        Trace.note("a language removed, " + p.pair);
    }

    private static File root(Context context) {
        return new File(context.getNoBackupFilesDir(), "languages");
    }

    private static File home(Context context, Piece p) {
        return new File(root(context), p.tag);
    }

    /** One file of a piece, by the tag and the name the engine asked with; null if there is none. */
    static File file(Context context, String tag, String name) {
        if (!tag.matches("[a-z0-9-]+") || !name.matches("[A-Za-z0-9.]+")) {
            return null;
        }
        File f = new File(new File(root(context), tag), name);
        return f.isFile() ? f : null;
    }

    /** What the engine needs to know of a pair: its name and where its three files are. */
    static JSONObject piece(Context context, String pair) throws Exception {
        Piece p = all(context).get(pair);
        JSONObject said = new JSONObject();
        said.put("pair", pair);
        String[] in = home(context, p).list();
        for (int i = 0; in != null && i < in.length; i++) {
            String kind = in[i].startsWith("model.") ? "model" : in[i].startsWith("lex.") ? "lex"
                : in[i].startsWith("vocab.") ? "vocab" : null;
            if (kind != null) {
                said.put(kind, "/language/" + p.tag + "/" + in[i]);
            }
        }
        if (!said.has("model") || !said.has("lex") || !said.has("vocab")) {
            throw new IOException("a piece is not whole, " + pair);
        }
        return said;
    }

    // -------------------------------------------------------------- fetching

    static boolean busy() {
        return busy;
    }

    static int percent() {
        return percent;
    }

    /** The language being fetched, by code; empty when none is. */
    static String fetching() {
        return busy ? fetching : "";
    }

    static void stop() {
        stop = true;
    }

    /** Fetches the pairs one after another; one fetch at a time. */
    static void fetch(Context context, final String from, final List<String> pairs,
                      final Heard heard) {
        if (busy) {
            return;
        }
        busy = true;
        stop = false;
        percent = 0;
        fetching = from;
        final Context app = context.getApplicationContext();
        new Thread(new Runnable() {
            public void run() {
                String trouble = null;
                try {
                    tidy(app);
                    long whole = weigh(app, pairs);
                    /* The packed file and what comes out of it stand side by side for a moment. */
                    if (app.getNoBackupFilesDir().getUsableSpace() < whole * 2 + (32L << 20)) {
                        trouble = "no_room";
                    } else {
                        long before = 0;
                        for (String pair : pairs) {
                            Piece p = all(app).get(pair);
                            bring(app, p, before, whole, heard);
                            before += p.bytes;
                        }
                    }
                } catch (Exception broken) {
                    trouble = stop ? "" : "fetch_failed";
                    Trace.note("a language did not come, " + broken.getClass().getSimpleName()
                        + " " + broken.getMessage());
                }
                busy = false;
                heard.done(trouble);
            }
        }, "languages").start();
    }

    private static void bring(Context context, Piece p, long before, long whole, Heard heard)
            throws Exception {
        File packed = new File(context.getCacheDir(), p.tag + ".part");
        Exception last = new IOException("no address answered");
        for (String address : p.from) {
            try {
                pull(address, packed, p, before, whole, heard);
                unpack(packed, home(context, p));
                packed.delete();
                Trace.note("a language is on the phone, " + p.pair + ", " + p.bytes + " bytes");
                return;
            } catch (Exception broken) {
                packed.delete();
                last = broken;
                if (stop) {
                    break;
                }
                Trace.note("an address failed, " + broken.getClass().getSimpleName());
            }
        }
        throw last;
    }

    private static void pull(String address, File into, Piece p, long before, long whole,
                             Heard heard) throws Exception {
        HttpURLConnection line = (HttpURLConnection) new URL(address).openConnection();
        line.setConnectTimeout(15000);
        line.setReadTimeout(20000);
        MessageDigest sum = MessageDigest.getInstance("SHA-256");
        long got = 0;
        try {
            if (line.getResponseCode() != 200) {
                throw new IOException("answered " + line.getResponseCode());
            }
            InputStream in = line.getInputStream();
            OutputStream out = new FileOutputStream(into);
            try {
                byte[] chunk = new byte[1 << 16];
                for (int n; (n = in.read(chunk)) > 0; ) {
                    if (stop) {
                        throw new IOException("stopped");
                    }
                    got += n;
                    if (got > p.bytes) {
                        throw new IOException("longer than it should be");
                    }
                    out.write(chunk, 0, n);
                    sum.update(chunk, 0, n);
                    int now = (int) ((before + got) * 100 / whole);
                    if (now != percent) {
                        percent = now;
                        heard.step(now);
                    }
                }
            } finally {
                out.close();
            }
        } finally {
            line.disconnect();
        }
        StringBuilder hex = new StringBuilder();
        for (byte b : sum.digest()) {
            hex.append(String.format(Locale.ROOT, "%02x", b & 0xff));
        }
        if (!hex.toString().equals(p.sum)) {
            throw new IOException("not the file it should be");
        }
    }

    private static void unpack(File packed, File to) throws IOException {
        File half = new File(to.getPath() + "-half");
        wipe(half);
        if (!half.mkdirs()) {
            throw new IOException("no place to unpack");
        }
        ZipInputStream zip = new ZipInputStream(new FileInputStream(packed));
        try {
            byte[] chunk = new byte[1 << 16];
            for (ZipEntry e = zip.getNextEntry(); e != null; e = zip.getNextEntry()) {
                String name = new File(e.getName()).getName();
                if (e.isDirectory() || name.length() == 0) {
                    continue;
                }
                OutputStream out = new FileOutputStream(new File(half, name));
                try {
                    for (int n; (n = zip.read(chunk)) > 0; ) {
                        out.write(chunk, 0, n);
                    }
                } finally {
                    out.close();
                }
            }
        } finally {
            zip.close();
        }
        new FileOutputStream(new File(half, "whole")).close();
        wipe(to);
        if (!half.renameTo(to)) {
            throw new IOException("the piece could not be put in its place");
        }
    }

    /** Pieces no longer named by the package, and halves left by a fetch cut short. */
    private static void tidy(Context context) {
        File[] kept = root(context).listFiles();
        for (int i = 0; kept != null && i < kept.length; i++) {
            boolean known = false;
            for (Piece p : all(context).values()) {
                known |= p.tag.equals(kept[i].getName());
            }
            if (!known) {
                wipe(kept[i]);
            }
        }
    }

    private static void wipe(File dir) {
        File[] in = dir.listFiles();
        for (int i = 0; in != null && i < in.length; i++) {
            in[i].delete();
        }
        dir.delete();
    }

    // --------------------------------------------------------------- naming

    /**
     * The locale of the interface: a language module names itself in its own
     * tongue, and the phone knows what every tongue calls itself.
     */
    static Locale spoken(String module) {
        String name = module == null ? "" : module.trim();
        if (name.length() == 0) {
            return Locale.ENGLISH;
        }
        for (String code : Locale.getISOLanguages()) {
            Locale one = new Locale(code);
            if (one.getDisplayLanguage(one).equalsIgnoreCase(name)) {
                return one;
            }
        }
        return Locale.ENGLISH;
    }

    static String name(String code, String module) {
        String said = new Locale(code).getDisplayLanguage(spoken(module));
        return said.length() == 0 ? code : said;
    }

    /** The same standing alone on a card, where a name begins with a capital. */
    static String title(String code, String module) {
        String said = name(code, module);
        return said.substring(0, 1).toUpperCase(spoken(module)) + said.substring(1);
    }

    /** The language a reader most likely wants, of those there are. */
    static String wanted(String module) {
        String[] guess = {spoken(module).getLanguage(), Locale.getDefault().getLanguage()};
        for (int i = 0; i < guess.length; i++) {
            if ("ru".equals(guess[i])) {
                return "ru";
            }
        }
        return HUB;
    }
}
