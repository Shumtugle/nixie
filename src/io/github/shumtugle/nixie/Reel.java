package io.github.shumtugle.nixie;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What can be played on a page, sorted into things a person recognises.
 *
 * One recording is often pointed at several ways at once: by its player,
 * by the stream the player asked the network for, by a link, by the page's
 * description of itself. Each address is shown once, where it is trusted
 * most. Alternatives of one recording stay inside it, text tracks stay
 * beside it, and the pieces a stream is cut into are never shown at all.
 */
public final class Reel {

    public static final int VIDEO = 0;
    public static final int AUDIO = 1;
    public static final int STREAM = 2;
    public static final int LIST = 3;
    public static final int PLAYER = 4;

    /** Where a find came from, in the order the sources are trusted. */
    public static final int ON_PAGE = 0;
    public static final int ASKED = 1;
    public static final int LINKED = 2;
    public static final int DESCRIBED = 3;

    private static final int MOST_ENTRIES = 50;
    private static final int MOST_READ = 8;
    private static final int MOST_HEARD = 80;
    private static final int READ_LIMIT = 200000;

    /** One recording, or one list, as the page shows it. */
    public static final class Find {
        public int kind;
        public int from;
        public String url = "";
        public String title = "";
        public int seconds = -1;
        public boolean playing;
        public boolean live;
        /** The address exists only inside this tab. */
        public boolean fleeting;
        /** A connection with no address at all. */
        public boolean held;
        public boolean guarded;
        public int versions;
        /** Other versions of the same recording: address, label. */
        public final ArrayList<String[]> others = new ArrayList<String[]>();
        /** Text tracks: address, label. */
        public final ArrayList<String[]> texts = new ArrayList<String[]>();
        /** What a list holds: address, title. */
        public final ArrayList<String[]> entries = new ArrayList<String[]>();
        /** The streams a main stream description points at: its own versions. */
        public final ArrayList<String> parts = new ArrayList<String>();
        public boolean read;
    }

    private Reel() {
    }

    // ------------------------------------------------------------------ names

    /** What an address says it is by the end of its path alone; -1 when it says nothing. */
    public static int byName(String url) {
        String ending = ending(url);
        if (ending.length() == 0) {
            return -1;
        }
        if (",mp4,webm,ogv,mov,m4v,mkv,".contains("," + ending + ",")) {
            return VIDEO;
        }
        if (",mp3,m4a,aac,oga,ogg,opus,wav,flac,weba,".contains("," + ending + ",")) {
            return AUDIO;
        }
        if ("m3u8".equals(ending) || "mpd".equals(ending)) {
            return STREAM;
        }
        if ("m3u".equals(ending) || "pls".equals(ending) || "xspf".equals(ending)) {
            return LIST;
        }
        return -1;
    }

    private static String path(String url) {
        if (url == null) {
            return "";
        }
        String out = url;
        int cut = out.indexOf('#');
        if (cut >= 0) {
            out = out.substring(0, cut);
        }
        cut = out.indexOf('?');
        if (cut >= 0) {
            out = out.substring(0, cut);
        }
        int scheme = out.indexOf("://");
        if (scheme >= 0) {
            int slash = out.indexOf('/', scheme + 3);
            out = slash < 0 ? "/" : out.substring(slash);
        }
        return out;
    }

    private static String ending(String url) {
        String p = path(url);
        int slash = p.lastIndexOf('/');
        int dot = p.lastIndexOf('.');
        if (dot < 0 || dot < slash) {
            return "";
        }
        return p.substring(dot + 1).toLowerCase(java.util.Locale.ROOT);
    }

    /** The last piece of the path, readable; empty when there is none. */
    public static String fileName(String url) {
        String p = path(url);
        int slash = p.lastIndexOf('/');
        String name = slash < 0 ? p : p.substring(slash + 1);
        try {
            return java.net.URLDecoder.decode(name, "UTF-8");
        } catch (Exception broken) {
            return name;
        }
    }

    /** The type another application is told to expect. */
    public static String typeOf(String url, int kind) {
        String ending = ending(url);
        String[][] known = {
            {"mp4", "video/mp4"}, {"webm", "video/webm"}, {"ogv", "video/ogg"},
            {"mov", "video/quicktime"}, {"m4v", "video/x-m4v"}, {"mkv", "video/x-matroska"},
            {"mp3", "audio/mpeg"}, {"m4a", "audio/mp4"}, {"aac", "audio/aac"},
            {"oga", "audio/ogg"}, {"ogg", "audio/ogg"}, {"opus", "audio/ogg"},
            {"wav", "audio/wav"}, {"flac", "audio/flac"}, {"weba", "audio/webm"},
            {"m3u8", "application/vnd.apple.mpegurl"}, {"mpd", "application/dash+xml"},
            {"m3u", "audio/x-mpegurl"}, {"pls", "audio/x-scpls"},
            {"xspf", "application/xspf+xml"},
        };
        for (int i = 0; i < known.length; i++) {
            if (known[i][0].equals(ending)) {
                return known[i][1];
            }
        }
        if (kind == AUDIO) {
            return "audio/*";
        }
        if (kind == STREAM) {
            return "application/vnd.apple.mpegurl";
        }
        if (kind == LIST) {
            return "audio/x-mpegurl";
        }
        return "video/*";
    }

    // ---------------------------------------------------------------- network

    private static final Map<Object, ArrayList<String>> HEARD =
        new WeakHashMap<Object, ArrayList<String>>();
    private static final Map<Object, HashMap<String, Integer>> PILES =
        new WeakHashMap<Object, HashMap<String, Integer>>();

    /**
     * A request a tab made. Called off the main thread, for every request;
     * only addresses that name a media, list or stream file are kept, and a
     * new page starts the tab's record afresh.
     */
    public static void heard(Object tab, String url, boolean page) {
        synchronized (HEARD) {
            if (page) {
                HEARD.remove(tab);
                PILES.remove(tab);
                return;
            }
            int kind = byName(url);
            if (kind < 0 || url.startsWith("blob:") || url.startsWith("data:")) {
                return;
            }
            ArrayList<String> list = HEARD.get(tab);
            if (list == null) {
                list = new ArrayList<String>();
                HEARD.put(tab, list);
            }
            if (list.contains(url) || list.size() >= MOST_HEARD) {
                return;
            }
            if (kind == VIDEO || kind == AUDIO) {
                HashMap<String, Integer> piles = PILES.get(tab);
                if (piles == null) {
                    piles = new HashMap<String, Integer>();
                    PILES.put(tab, piles);
                }
                String folder = folder(url);
                Integer count = piles.get(folder);
                piles.put(folder, count == null ? 1 : count + 1);
            }
            list.add(url);
        }
    }

    /**
     * What a tab asked for, without the pieces. Many files from one folder
     * are the cut-up parts of a stream, not recordings of their own.
     */
    public static ArrayList<String> heardOf(Object tab) {
        ArrayList<String> out = new ArrayList<String>();
        synchronized (HEARD) {
            ArrayList<String> list = HEARD.get(tab);
            HashMap<String, Integer> piles = PILES.get(tab);
            if (list == null) {
                return out;
            }
            for (int i = 0; i < list.size(); i++) {
                String url = list.get(i);
                int kind = byName(url);
                if ((kind == VIDEO || kind == AUDIO) && piles != null) {
                    Integer count = piles.get(folder(url));
                    if (count != null && count > 3) {
                        continue;
                    }
                }
                out.add(url);
            }
        }
        return out;
    }

    public static void forget(Object tab) {
        synchronized (HEARD) {
            HEARD.remove(tab);
            PILES.remove(tab);
        }
    }

    private static String folder(String url) {
        String bare = url;
        int cut = bare.indexOf('?');
        if (cut >= 0) {
            bare = bare.substring(0, cut);
        }
        int slash = bare.lastIndexOf('/');
        return slash < 0 ? bare : bare.substring(0, slash);
    }

    // ---------------------------------------------------------------- sorting

    /**
     * Sorts what the page said and what the tab asked for. The page's answer
     * arrives as the engine returns it, a quoted string, and is unquoted by
     * a real reader rather than by hand.
     */
    public static ArrayList<Find> sort(String answer, ArrayList<String> heard) {
        ArrayList<Find> out = new ArrayList<Find>();
        LinkedHashSet<String> seen = new LinkedHashSet<String>();
        JSONObject all;
        try {
            all = new JSONObject(new JSONArray("[" + answer + "]").getString(0));
        } catch (Exception broken) {
            all = new JSONObject();
        }
        String pageTitle = all.optString("title", "");

        JSONArray items = all.optJSONArray("items");
        int players = items == null ? 0 : items.length();
        for (int i = 0; i < players; i++) {
            JSONObject o = items.optJSONObject(i);
            if (o == null) {
                continue;
            }
            Find f = new Find();
            f.from = ON_PAGE;
            String tag = o.optString("tag", "");
            f.url = o.optString("src", "");
            if ("frame".equals(tag)) {
                f.kind = PLAYER;
                f.title = o.optString("title", "");
            } else {
                f.kind = "audio".equals(tag) ? AUDIO : VIDEO;
                f.held = o.optBoolean("held", false);
                f.seconds = o.optInt("seconds", -1);
                f.live = o.optBoolean("live", false);
                f.playing = o.optBoolean("playing", false);
                f.title = o.optString("title", "");
                JSONArray sources = o.optJSONArray("sources");
                JSONArray tracks = o.optJSONArray("tracks");
                if (f.url.length() == 0 && sources != null && sources.length() > 0) {
                    f.url = sources.optJSONObject(0).optString("src", "");
                }
                for (int j = 0; sources != null && j < sources.length(); j++) {
                    JSONObject s = sources.optJSONObject(j);
                    String src = s == null ? "" : s.optString("src", "");
                    if (src.length() > 0 && !src.equals(f.url)) {
                        f.others.add(new String[] {src, label(src, s.optString("type", ""))});
                        seen.add(src);
                    }
                }
                for (int j = 0; tracks != null && j < tracks.length(); j++) {
                    JSONObject t = tracks.optJSONObject(j);
                    String src = t == null ? "" : t.optString("src", "");
                    if (src.length() > 0) {
                        String name = t.optString("label", "");
                        f.texts.add(new String[] {src, name.length() > 0 ? name : fileName(src)});
                    }
                }
                f.fleeting = f.url.startsWith("blob:");
                if (byName(f.url) == STREAM) {
                    f.kind = STREAM;
                }
            }
            if (f.url.length() == 0 && !f.held) {
                continue;
            }
            if (f.url.length() > 0 && !f.fleeting && !seen.add(f.url)) {
                continue;
            }
            if (f.title.length() == 0) {
                f.title = players == 1 || f.fleeting || f.held || f.kind == PLAYER
                    ? pageTitle : fileName(f.url);
            }
            out.add(f);
        }

        for (int i = 0; heard != null && i < heard.size(); i++) {
            String url = heard.get(i);
            if (!seen.add(url)) {
                continue;
            }
            Find f = new Find();
            f.from = ASKED;
            f.url = url;
            f.kind = byName(url);
            f.title = fileName(url);
            out.add(f);
        }

        JSONArray links = all.optJSONArray("links");
        for (int i = 0; links != null && i < links.length(); i++) {
            JSONObject o = links.optJSONObject(i);
            String url = o == null ? "" : o.optString("src", "");
            if (url.length() == 0 || byName(url) < 0 || !seen.add(url)) {
                continue;
            }
            Find f = new Find();
            f.from = LINKED;
            f.url = url;
            f.kind = byName(url);
            String words = o.optString("title", "");
            f.title = words.length() > 0 ? words : fileName(url);
            out.add(f);
        }

        JSONArray meta = all.optJSONArray("meta");
        for (int i = 0; meta != null && i < meta.length(); i++) {
            JSONObject o = meta.optJSONObject(i);
            String url = o == null ? "" : o.optString("src", "");
            if (!url.startsWith("http") || !seen.add(url)) {
                continue;
            }
            Find f = new Find();
            f.from = DESCRIBED;
            f.url = url;
            int named = byName(url);
            /* A described address that names no file is a player page as
               often as not; it is offered as one, never as a file. */
            f.kind = "embed".equals(o.optString("role", "")) || named < 0 ? PLAYER : named;
            String words = o.optString("title", "");
            f.title = words.length() > 0 ? words : pageTitle;
            out.add(f);
        }
        return out;
    }

    private static String label(String url, String type) {
        String t = type;
        int cut = t.indexOf(';');
        if (cut >= 0) {
            t = t.substring(0, cut);
        }
        int slash = t.indexOf('/');
        if (slash >= 0 && slash < t.length() - 1) {
            return t.substring(slash + 1).trim();
        }
        String ending = ending(url);
        return ending.length() > 0 ? ending : fileName(url);
    }

    // ---------------------------------------------------------------- reading

    /** True while some list or stream on the page has not been read yet. */
    public static boolean unread(ArrayList<Find> finds) {
        for (int i = 0; i < finds.size(); i++) {
            if (wantsReading(finds.get(i))) {
                return true;
            }
        }
        return false;
    }

    private static boolean wantsReading(Find f) {
        return !f.read && (f.kind == STREAM || f.kind == LIST)
            && (f.url.startsWith("http://") || f.url.startsWith("https://"));
    }

    /**
     * Reads each list and stream description once, as the page would: with
     * its signature and its cookies. A file that turns out to be sound or
     * picture is left unread; an endless radio stream must not be swallowed.
     */
    public static void read(ArrayList<Find> finds, String agent) {
        int done = 0;
        for (int i = 0; i < finds.size() && done < MOST_READ; i++) {
            Find f = finds.get(i);
            if (!wantsReading(f)) {
                continue;
            }
            done++;
            HttpURLConnection line = null;
            try {
                line = (HttpURLConnection) new URL(f.url).openConnection();
                line.setConnectTimeout(6000);
                line.setReadTimeout(6000);
                line.setRequestProperty("User-Agent", agent);
                String biscuits = android.webkit.CookieManager.getInstance().getCookie(f.url);
                if (biscuits != null) {
                    line.setRequestProperty("Cookie", biscuits);
                }
                String type = String.valueOf(line.getContentType())
                    .toLowerCase(java.util.Locale.ROOT);
                if ((type.startsWith("audio/") || type.startsWith("video/"))
                    && !type.contains("mpegurl") && !type.contains("scpls")) {
                    f.kind = type.startsWith("audio/") ? AUDIO : VIDEO;
                    f.live = line.getContentLength() < 0;
                } else {
                    InputStream from = line.getInputStream();
                    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                    byte[] chunk = new byte[8192];
                    int got = from.read(chunk);
                    while (got > 0 && buffer.size() < READ_LIMIT) {
                        buffer.write(chunk, 0, got);
                        got = from.read(chunk);
                    }
                    from.close();
                    understand(f, new String(buffer.toByteArray(), "UTF-8"));
                }
            } catch (Exception broken) {
                Trace.note("media read failed " + broken.getClass().getSimpleName());
            } finally {
                f.read = true;
                if (line != null) {
                    line.disconnect();
                }
            }
        }
        prune(finds);
    }

    /**
     * A main stream description names its versions, and the page asks for
     * them too. Once the main one is read, the versions it named are folded
     * into it and leave the list.
     */
    public static void prune(ArrayList<Find> finds) {
        LinkedHashSet<String> inside = new LinkedHashSet<String>();
        for (int i = 0; i < finds.size(); i++) {
            inside.addAll(finds.get(i).parts);
        }
        for (int i = finds.size() - 1; i >= 0; i--) {
            if (inside.contains(finds.get(i).url) && finds.get(i).parts.isEmpty()) {
                finds.remove(i);
            }
        }
    }

    /** Decides what a read list or stream description really is. */
    public static void understand(Find f, String body) {
        String text = body == null ? "" : body.trim();
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        String low = text.toLowerCase(java.util.Locale.ROOT);
        if (text.startsWith("#EXT")) {
            if (text.contains("#EXT-X-STREAM-INF")) {
                f.kind = STREAM;
                f.versions = count(text, "#EXT-X-STREAM-INF");
                f.guarded = text.contains("#EXT-X-SESSION-KEY");
                versions(f, text);
            } else if (text.contains("#EXT-X-TARGETDURATION")
                || text.contains("#EXT-X-MEDIA-SEQUENCE")) {
                f.kind = STREAM;
                f.live = !text.contains("#EXT-X-ENDLIST");
                f.guarded = locked(text);
                if (!f.live) {
                    f.seconds = Math.round(sumOfTimes(text));
                }
            } else {
                listed(f, text);
            }
        } else if (low.startsWith("[playlist]")) {
            shelved(f, text);
        } else if (text.contains("<MPD")) {
            f.kind = STREAM;
            f.live = text.contains("type=\"dynamic\"");
            f.guarded = text.contains("ContentProtection");
            f.versions = pictures(text);
            f.seconds = lasting(text);
        } else if (low.contains("<playlist") && low.contains("<tracklist")) {
            tracked(f, text);
        } else if (low.startsWith("http://") || low.startsWith("https://")) {
            listed(f, text);
        }
    }

    private static int count(String text, String what) {
        int n = 0;
        int at = text.indexOf(what);
        while (at >= 0) {
            n++;
            at = text.indexOf(what, at + what.length());
        }
        return n;
    }

    /** The addresses of a main description's versions and renditions. */
    private static void versions(Find f, String text) {
        String[] lines = text.split("\n");
        boolean next = false;
        for (int i = 0; i < lines.length; i++) {
            String l = lines[i].trim();
            if (l.startsWith("#EXT-X-STREAM-INF")) {
                next = true;
                continue;
            }
            if (l.startsWith("#EXT-X-MEDIA:") || l.startsWith("#EXT-X-I-FRAME-STREAM-INF:")) {
                int at = l.indexOf("URI=\"");
                if (at >= 0) {
                    int end = l.indexOf('"', at + 5);
                    if (end > at) {
                        f.parts.add(resolve(f.url, l.substring(at + 5, end)));
                    }
                }
                continue;
            }
            if (next && l.length() > 0 && !l.startsWith("#")) {
                f.parts.add(resolve(f.url, l));
                next = false;
            }
        }
    }

    /** A key line that is not a declared absence of a key. */
    private static boolean locked(String text) {
        String[] lines = text.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String l = lines[i].trim();
            if ((l.startsWith("#EXT-X-KEY:") || l.startsWith("#EXT-X-SESSION-KEY:"))
                && !l.contains("METHOD=NONE")) {
                return true;
            }
        }
        return false;
    }

    private static float sumOfTimes(String text) {
        float total = 0f;
        String[] lines = text.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String l = lines[i].trim();
            if (l.startsWith("#EXTINF:")) {
                total += seconds(l);
            }
        }
        return total;
    }

    private static float seconds(String extinf) {
        String rest = extinf.substring("#EXTINF:".length());
        int comma = rest.indexOf(',');
        String value = (comma < 0 ? rest : rest.substring(0, comma)).trim();
        int space = value.indexOf(' ');
        if (space > 0) {
            value = value.substring(0, space);
        }
        try {
            return Math.max(0f, Float.parseFloat(value));
        } catch (NumberFormatException broken) {
            return 0f;
        }
    }

    /** A plain or extended list: one address to a line, a title before it. */
    private static void listed(Find f, String text) {
        f.kind = LIST;
        String[] lines = text.split("\n");
        String title = "";
        for (int i = 0; i < lines.length && f.entries.size() < MOST_ENTRIES; i++) {
            String l = lines[i].trim();
            if (l.length() == 0) {
                continue;
            }
            if (l.startsWith("#EXTINF:")) {
                int comma = l.indexOf(',');
                title = comma < 0 ? "" : l.substring(comma + 1).trim();
                continue;
            }
            if (l.startsWith("#")) {
                continue;
            }
            String url = resolve(f.url, l);
            f.entries.add(new String[] {url, title.length() > 0 ? title : fileName(url)});
            title = "";
        }
    }

    /** The keyed list radio stations like: FileN and TitleN. */
    private static void shelved(Find f, String text) {
        f.kind = LIST;
        HashMap<String, String> files = new HashMap<String, String>();
        HashMap<String, String> titles = new HashMap<String, String>();
        ArrayList<String> order = new ArrayList<String>();
        String[] lines = text.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String l = lines[i].trim();
            int eq = l.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = l.substring(0, eq).trim().toLowerCase(java.util.Locale.ROOT);
            String value = l.substring(eq + 1).trim();
            if (key.startsWith("file")) {
                String n = key.substring(4);
                files.put(n, resolve(f.url, value));
                order.add(n);
            } else if (key.startsWith("title")) {
                titles.put(key.substring(5), value);
            }
        }
        for (int i = 0; i < order.size() && f.entries.size() < MOST_ENTRIES; i++) {
            String url = files.get(order.get(i));
            String title = titles.get(order.get(i));
            f.entries.add(new String[] {url,
                title != null && title.length() > 0 ? title : fileName(url)});
        }
    }

    private static final Pattern TRACK =
        Pattern.compile("<track\\b[^>]*>(.*?)</track>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern WHERE =
        Pattern.compile("<location>(.*?)</location>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern NAMED =
        Pattern.compile("<title>(.*?)</title>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);

    /** The XML list: tracks with a location and, maybe, a title. */
    private static void tracked(Find f, String text) {
        f.kind = LIST;
        Matcher track = TRACK.matcher(text);
        while (track.find() && f.entries.size() < MOST_ENTRIES) {
            Matcher where = WHERE.matcher(track.group(1));
            if (!where.find()) {
                continue;
            }
            String url = resolve(f.url, plain(where.group(1)));
            Matcher named = NAMED.matcher(track.group(1));
            String title = named.find() ? plain(named.group(1)) : "";
            f.entries.add(new String[] {url, title.length() > 0 ? title : fileName(url)});
        }
    }

    private static String plain(String xml) {
        return xml.trim().replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
            .replace("&apos;", "'").replace("&amp;", "&");
    }

    private static final Pattern PICTURE = Pattern.compile(
        "<Representation\\b[^>]*\\bheight=", Pattern.CASE_INSENSITIVE);

    /** Picture versions only: sound tracks and captions are not qualities. */
    private static int pictures(String text) {
        Matcher m = PICTURE.matcher(text);
        int n = 0;
        while (m.find()) {
            n++;
        }
        return n;
    }

    private static final Pattern SPAN = Pattern.compile(
        "mediaPresentationDuration=\"PT(?:(\\d+)H)?(?:(\\d+)M)?(?:([\\d.]+)S)?\"");

    private static int lasting(String text) {
        Matcher m = SPAN.matcher(text);
        if (!m.find()) {
            return -1;
        }
        float total = 0f;
        if (m.group(1) != null) {
            total += Integer.parseInt(m.group(1)) * 3600f;
        }
        if (m.group(2) != null) {
            total += Integer.parseInt(m.group(2)) * 60f;
        }
        if (m.group(3) != null) {
            total += Float.parseFloat(m.group(3));
        }
        return Math.round(total);
    }

    private static String resolve(String base, String relative) {
        try {
            return new URL(new URL(base), relative).toString();
        } catch (Exception broken) {
            return relative;
        }
    }
}
