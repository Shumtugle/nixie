package io.github.shumtugle.nixie;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;
import org.xml.sax.Attributes;
import org.xml.sax.helpers.DefaultHandler;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.SAXParserFactory;

/**
 * The news: feeds the reader chose, read on the phone, kept for a day or
 * two, shown newest first.
 *
 * The reader's list is theirs, kept like the bookmarks and copied with
 * them. A catalogue of feeds sorted into subjects and places ships with the
 * browser to choose from; any site's own feed can be added by its address.
 * Nothing is read on anyone's behalf: each feed is fetched from where it is
 * published.
 */
final class Wire {

    /** One feed in the reader's list. */
    static final class Feed {
        String url;
        String title;
        String shelf;
    }

    /** One item of news. */
    static final class Item {
        String title = "";
        String link = "";
        String gist = "";
        String source = "";
        long when;
    }

    /** A subject or a place in the catalogue. */
    static final class Rubric {
        String name;
        String kind;
        final ArrayList<String> feeds = new ArrayList<String>();
    }

    private static final long KEEP_FOR = 72L * 60L * 60L * 1000L;
    private static final int MOST_ITEMS = 400;
    private static final int PER_FEED = 30;
    private static final int MOST_BYTES = 3 * 1024 * 1024;

    private Wire() {
    }

    private static SharedPreferences store(Context context) {
        return context.getSharedPreferences("news", Context.MODE_PRIVATE);
    }

    // ------------------------------------------------------------ the list

    static ArrayList<Feed> feeds(Context context) {
        ArrayList<Feed> out = new ArrayList<Feed>();
        String text = store(context).getString("feeds", "");
        for (String line : text.split("\n")) {
            if (line.trim().length() == 0) {
                continue;
            }
            String[] parts = line.split("\t", -1);
            Feed f = new Feed();
            f.url = parts[0];
            f.title = parts.length > 1 ? parts[1] : "";
            f.shelf = parts.length > 2 ? parts[2] : "";
            out.add(f);
        }
        return out;
    }

    private static void save(Context context, List<Feed> list) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            Feed f = list.get(i);
            b.append(clean(f.url)).append('\t').append(clean(f.title)).append('\t')
                .append(clean(f.shelf)).append('\n');
        }
        store(context).edit().putString("feeds", b.toString()).apply();
        Carry.soon(context);
    }

    private static String clean(String text) {
        return text == null ? "" : text.replace('\t', ' ').replace('\n', ' ').trim();
    }

    static boolean has(Context context, String url) {
        for (Feed f : feeds(context)) {
            if (f.url.equals(url)) {
                return true;
            }
        }
        return false;
    }

    static void add(Context context, String url, String title, String shelf) {
        if (url == null || !url.startsWith("http") || has(context, url)) {
            return;
        }
        ArrayList<Feed> list = feeds(context);
        Feed f = new Feed();
        f.url = url;
        f.title = title == null ? "" : title;
        f.shelf = shelf == null ? "" : shelf;
        list.add(f);
        save(context, list);
    }

    static void addAll(Context context, List<String> urls, String shelf) {
        ArrayList<Feed> list = feeds(context);
        HashSet<String> there = new HashSet<String>();
        for (Feed f : list) {
            there.add(f.url);
        }
        for (String url : urls) {
            if (there.add(url)) {
                Feed f = new Feed();
                f.url = url;
                f.title = "";
                f.shelf = shelf;
                list.add(f);
            }
        }
        save(context, list);
    }

    static void drop(Context context, String url) {
        ArrayList<Feed> list = feeds(context);
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).url.equals(url)) {
                list.remove(i);
            }
        }
        save(context, list);
    }

    static void dropShelf(Context context, String shelf) {
        ArrayList<Feed> list = feeds(context);
        for (int i = list.size() - 1; i >= 0; i--) {
            if (shelf.equals(list.get(i).shelf)) {
                list.remove(i);
            }
        }
        save(context, list);
    }

    // ------------------------------------------------------------ topics

    static HashSet<String> hidden(Context context) {
        return new HashSet<String>(store(context).getStringSet("hidden", new HashSet<String>()));
    }

    static void hide(Context context, String topic, boolean on) {
        HashSet<String> set = hidden(context);
        if (on) {
            set.add(topic);
        } else {
            set.remove(topic);
        }
        store(context).edit().putStringSet("hidden", set).apply();
    }

    // ------------------------------------------------------------ catalogue

    /**
     * The catalogue, named in the reader's language where it has the name,
     * in English otherwise. The language is the phone's, the one a module is
     * most likely written in.
     */
    static ArrayList<Rubric> catalogue(String json, String language) {
        ArrayList<Rubric> out = new ArrayList<Rubric>();
        try {
            JSONArray all = new JSONObject(json).getJSONArray("c");
            for (int i = 0; i < all.length(); i++) {
                JSONObject one = all.getJSONObject(i);
                JSONObject names = one.getJSONObject("n");
                Rubric s = new Rubric();
                s.name = names.optString(language, names.optString("en", "?"));
                s.kind = one.optString("t", "topic");
                JSONArray feeds = one.getJSONArray("f");
                for (int j = 0; j < feeds.length(); j++) {
                    s.feeds.add(feeds.getString(j));
                }
                out.add(s);
            }
        } catch (Exception broken) {
            Trace.note("catalogue unreadable " + broken.getClass().getSimpleName());
        }
        final java.text.Collator order = java.text.Collator.getInstance(new Locale(language));
        Collections.sort(out, new Comparator<Rubric>() {
            public int compare(Rubric a, Rubric b) {
                return order.compare(a.name, b.name);
            }
        });
        return out;
    }

    // ------------------------------------------------------------ reading

    /** Everything fetched, newest first, the old dropped. Runs off the main thread. */
    static ArrayList<Item> fetchAll(final Context context, final String agent) {
        final ArrayList<Feed> list = feeds(context);
        final ArrayList<Item> got = new ArrayList<Item>();
        final ArrayList<String> titles = new ArrayList<String>();
        ExecutorService crew = Executors.newFixedThreadPool(6);
        for (int i = 0; i < list.size(); i++) {
            final Feed f = list.get(i);
            crew.execute(new Runnable() {
                public void run() {
                    FeedText read = fetch(f.url, agent);
                    if (read == null) {
                        return;
                    }
                    synchronized (got) {
                        got.addAll(read.items);
                        if (read.title.length() > 0 && f.title.length() == 0) {
                            titles.add(f.url + "\t" + read.title);
                        }
                    }
                }
            });
        }
        crew.shutdown();
        try {
            crew.awaitTermination(90, TimeUnit.SECONDS);
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        }
        if (!titles.isEmpty()) {
            ArrayList<Feed> now = feeds(context);
            for (String pair : titles) {
                String[] p = pair.split("\t", 2);
                for (Feed f : now) {
                    if (f.url.equals(p[0]) && f.title.length() == 0) {
                        f.title = p[1];
                    }
                }
            }
            save(context, now);
        }
        ArrayList<Item> fresh = settle(got, System.currentTimeMillis());
        keep(context, fresh);
        Trace.note("news read, " + fresh.size() + " items from " + list.size() + " feeds");
        return fresh;
    }

    /** Old items out, the same story told twice kept once, newest first. */
    static ArrayList<Item> settle(List<Item> items, long now) {
        ArrayList<Item> sorted = new ArrayList<Item>(items);
        Collections.sort(sorted, new Comparator<Item>() {
            public int compare(Item a, Item b) {
                return a.when == b.when ? 0 : (a.when > b.when ? -1 : 1);
            }
        });
        ArrayList<Item> out = new ArrayList<Item>();
        HashSet<String> seen = new HashSet<String>();
        for (Item it : sorted) {
            if (it.when > 0 && now - it.when > KEEP_FOR) {
                continue;
            }
            if (it.when > now + 60L * 60L * 1000L) {
                it.when = now;
            }
            String a = it.link.replaceFirst("^https?://(www\\.)?", "").replaceFirst("[?#].*$", "");
            String t = Match.norm(it.title);
            if (!seen.add("l" + a) || (t.length() > 12 && !seen.add("t" + t))) {
                continue;
            }
            out.add(it);
            if (out.size() >= MOST_ITEMS) {
                break;
            }
        }
        return out;
    }

    static final class FeedText {
        String title = "";
        final ArrayList<Item> items = new ArrayList<Item>();
    }

    static FeedText fetch(String url, String agent) {
        try {
            byte[] body = load(url, agent);
            if (body == null) {
                return null;
            }
            FeedText read = parse(body, host(url));
            return read;
        } catch (Exception broken) {
            Trace.note("feed not read " + host(url) + " " + broken.getClass().getSimpleName());
            return null;
        }
    }

    static byte[] load(String url, String agent) throws Exception {
        String at = url;
        for (int hop = 0; hop < 5; hop++) {
            HttpURLConnection line = (HttpURLConnection) new URL(at).openConnection();
            line.setConnectTimeout(10000);
            line.setReadTimeout(15000);
            line.setInstanceFollowRedirects(false);
            if (agent != null && agent.length() > 0) {
                line.setRequestProperty("User-Agent", agent);
            }
            line.setRequestProperty("Accept",
                "application/rss+xml, application/atom+xml, application/xml, text/xml, text/html;q=0.8");
            int code = line.getResponseCode();
            if (code >= 300 && code < 400) {
                String next = line.getHeaderField("Location");
                line.disconnect();
                if (next == null) {
                    return null;
                }
                at = new URL(new URL(at), next).toString();
                continue;
            }
            if (code != 200) {
                line.disconnect();
                return null;
            }
            InputStream in = line.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] chunk = new byte[16384];
            int n;
            while ((n = in.read(chunk)) > 0) {
                out.write(chunk, 0, n);
                if (out.size() > MOST_BYTES) {
                    break;
                }
            }
            in.close();
            line.disconnect();
            return out.toByteArray();
        }
        return null;
    }

    /**
     * RSS, Atom and the older RDF form, read by element names alone; the
     * prefixes a feed gives them are set aside.
     */
    static FeedText parse(byte[] body, final String source) throws Exception {
        final FeedText out = new FeedText();
        SAXParserFactory made = SAXParserFactory.newInstance();
        made.setNamespaceAware(false);
        /* A feed is a stranger's document: nothing it names from elsewhere is fetched. */
        try {
            made.setFeature("http://xml.org/sax/features/external-general-entities", false);
            made.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        } catch (Exception unsupported) {
            // the platform's reader does not fetch them in the first place
        }
        made.newSAXParser().parse(new ByteArrayInputStream(strip(body)), new DefaultHandler() {
            Item item;
            final StringBuilder text = new StringBuilder();
            int depth;
            int itemDepth = -1;
            boolean channelTitle;

            private String local(String name) {
                int colon = name.indexOf(':');
                return (colon < 0 ? name : name.substring(colon + 1)).toLowerCase(Locale.ROOT);
            }

            @Override
            public void startElement(String uri, String l, String qName, Attributes at) {
                depth++;
                String name = local(qName);
                text.setLength(0);
                if ((name.equals("item") || name.equals("entry")) && item == null) {
                    item = new Item();
                    item.source = source;
                    itemDepth = depth;
                } else if (item != null && name.equals("link")) {
                    String href = at.getValue("href");
                    String rel = at.getValue("rel");
                    if (href != null && (rel == null || rel.equals("alternate"))
                            && item.link.length() == 0) {
                        item.link = href.trim();
                    }
                }
                channelTitle = item == null && name.equals("title") && out.title.length() == 0;
            }

            @Override
            public void characters(char[] ch, int start, int length) {
                text.append(ch, start, length);
            }

            @Override
            public void endElement(String uri, String l, String qName) {
                String name = local(qName);
                String value = text.toString().trim();
                if (item == null) {
                    if (channelTitle && name.equals("title")) {
                        out.title = plain(value);
                        channelTitle = false;
                    }
                } else if (depth == itemDepth && (name.equals("item") || name.equals("entry"))) {
                    if (item.title.length() > 0 && item.link.startsWith("http")
                            && out.items.size() < PER_FEED) {
                        out.items.add(item);
                    }
                    item = null;
                    itemDepth = -1;
                } else if (name.equals("title") && item.title.length() == 0) {
                    item.title = plain(value);
                } else if (name.equals("link") && item.link.length() == 0 && value.length() > 0) {
                    item.link = value;
                } else if ((name.equals("description") || name.equals("summary")
                        || name.equals("encoded") || name.equals("content"))
                        && item.gist.length() == 0) {
                    String gist = plain(value);
                    item.gist = gist.length() > 280 ? gist.substring(0, 277).trim() + "\u2026" : gist;
                } else if ((name.equals("pubdate") || name.equals("published")
                        || name.equals("updated") || name.equals("date")) && item.when == 0) {
                    item.when = time(value);
                }
                text.setLength(0);
                depth--;
            }
        });
        return out;
    }

    /** Whatever a server puts before the document itself would stop the reader. */
    private static byte[] strip(byte[] body) {
        int at = 0;
        while (at < body.length && at < 1024 && body[at] != '<') {
            at++;
        }
        if (at == 0 || at >= body.length) {
            return body;
        }
        byte[] rest = new byte[body.length - at];
        System.arraycopy(body, at, rest, 0, rest.length);
        return rest;
    }

    private static final Pattern TAGS = Pattern.compile("(?s)<[^>]*>");
    private static final Pattern ENTITY = Pattern.compile("&(#x?[0-9a-fA-F]+|[a-zA-Z]+);");

    /** Markup away, the common entities back to letters, spaces folded. */
    static String plain(String html) {
        String t = TAGS.matcher(html).replaceAll(" ");
        Matcher m = ENTITY.matcher(t);
        StringBuffer b = new StringBuffer();
        while (m.find()) {
            String e = m.group(1);
            String r;
            if (e.startsWith("#x") || e.startsWith("#X")) {
                r = code(e.substring(2), 16);
            } else if (e.startsWith("#")) {
                r = code(e.substring(1), 10);
            } else if (e.equals("amp")) {
                r = "&";
            } else if (e.equals("lt")) {
                r = "<";
            } else if (e.equals("gt")) {
                r = ">";
            } else if (e.equals("quot")) {
                r = "\"";
            } else if (e.equals("apos")) {
                r = "'";
            } else if (e.equals("nbsp")) {
                r = " ";
            } else if (e.equals("mdash")) {
                r = "\u2014";
            } else if (e.equals("ndash")) {
                r = "\u2013";
            } else if (e.equals("hellip")) {
                r = "\u2026";
            } else if (e.equals("laquo")) {
                r = "\u00AB";
            } else if (e.equals("raquo")) {
                r = "\u00BB";
            } else {
                r = m.group(0);
            }
            m.appendReplacement(b, Matcher.quoteReplacement(r));
        }
        m.appendTail(b);
        String once = b.toString();
        /* Some feeds escape their markup twice; one more pass takes it away. */
        if (once.indexOf('<') >= 0 && once.indexOf('>') > once.indexOf('<')) {
            once = TAGS.matcher(once).replaceAll(" ");
        }
        return once.replaceAll("\\s+", " ").trim();
    }

    private static String code(String digits, int radix) {
        try {
            return new String(Character.toChars(Integer.parseInt(digits, radix)));
        } catch (RuntimeException broken) {
            return "";
        }
    }

    private static final String[] FORMS = {
        "EEE, dd MMM yyyy HH:mm:ss Z", "EEE, d MMM yyyy HH:mm:ss Z", "dd MMM yyyy HH:mm:ss Z",
        "EEE, dd MMM yyyy HH:mm:ss zzz", "EEE, dd MMM yyyy HH:mm Z", "EEE, dd MMM yyyy HH:mm:ss",
        "yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd'T'HH:mm:ss.SSSXXX", "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd"
    };

    /** A date as feeds write it, in any of the usual shapes; zero when none fits. */
    static long time(String text) {
        String t = text.trim();
        for (int i = 0; i < FORMS.length; i++) {
            try {
                SimpleDateFormat form = new SimpleDateFormat(FORMS[i], Locale.US);
                if (FORMS[i].endsWith("'Z'") || !FORMS[i].contains("Z") && !FORMS[i].contains("X")
                        && !FORMS[i].contains("z")) {
                    form.setTimeZone(TimeZone.getTimeZone("UTC"));
                }
                ParsePosition at = new ParsePosition(0);
                java.util.Date d = form.parse(t, at);
                if (d != null && at.getIndex() > 0) {
                    return d.getTime();
                }
            } catch (RuntimeException broken) {
                // the next shape may fit
            }
        }
        return 0L;
    }

    static String host(String url) {
        try {
            String h = new URL(url).getHost();
            return h.startsWith("www.") ? h.substring(4) : h;
        } catch (Exception broken) {
            return "";
        }
    }

    // ------------------------------------------------------------ keeping

    static void keep(Context context, List<Item> items) {
        try {
            JSONArray all = new JSONArray();
            for (Item it : items) {
                all.put(new JSONObject().put("t", it.title).put("l", it.link).put("g", it.gist)
                    .put("s", it.source).put("w", it.when));
            }
            JSONObject box = new JSONObject().put("at", System.currentTimeMillis()).put("i", all);
            FileOutputStream out = new FileOutputStream(new File(context.getFilesDir(), "news.json"));
            out.write(box.toString().getBytes("UTF-8"));
            out.close();
        } catch (Exception broken) {
            Trace.note("news not kept " + broken.getClass().getSimpleName());
        }
    }

    /** When the reader last looked at the news, and how much has come since. */
    static void sawNews(Context context) {
        store(context).edit().putLong("seen", Math.max(keptAt(context),
            store(context).getLong("seen", 0L))).apply();
    }

    static int fresh(Context context) {
        long seen = store(context).getLong("seen", 0L);
        int count = 0;
        for (Item it : kept(context)) {
            if (it.when > seen) {
                count++;
            }
        }
        return count;
    }

    /** The last reading: when, and what. */
    static long keptAt(Context context) {
        JSONObject box = box(context);
        return box == null ? 0L : box.optLong("at", 0L);
    }

    static ArrayList<Item> kept(Context context) {
        ArrayList<Item> out = new ArrayList<Item>();
        JSONObject box = box(context);
        if (box == null) {
            return out;
        }
        JSONArray all = box.optJSONArray("i");
        for (int i = 0; all != null && i < all.length(); i++) {
            JSONObject o = all.optJSONObject(i);
            if (o == null) {
                continue;
            }
            Item it = new Item();
            it.title = o.optString("t");
            it.link = o.optString("l");
            it.gist = o.optString("g");
            it.source = o.optString("s");
            it.when = o.optLong("w");
            out.add(it);
        }
        return out;
    }

    private static JSONObject box(Context context) {
        File file = new File(context.getFilesDir(), "news.json");
        if (!file.exists()) {
            return null;
        }
        try {
            FileInputStream in = new FileInputStream(file);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] chunk = new byte[16384];
            int n;
            while ((n = in.read(chunk)) > 0) {
                bytes.write(chunk, 0, n);
            }
            in.close();
            return new JSONObject(new String(bytes.toByteArray(), "UTF-8"));
        } catch (Exception broken) {
            return null;
        }
    }

    // ------------------------------------------------------------ a site's feed

    private static final Pattern ALTERNATE = Pattern.compile(
        "(?is)<link[^>]+type=[\"']application/(?:rss|atom)\\+xml[\"'][^>]*>");
    private static final Pattern HREF = Pattern.compile("(?is)href=[\"']([^\"']+)[\"']");

    /**
     * The feed behind an address: the address itself if it is a feed, or
     * the first feed the page names in its head. Null when there is none.
     */
    static String[] find(String url, String agent) {
        try {
            byte[] body = load(url, agent);
            if (body == null) {
                return null;
            }
            FeedText read = null;
            try {
                read = parse(body, host(url));
            } catch (Exception notFeed) {
                read = null;
            }
            if (read != null && (read.items.size() > 0 || read.title.length() > 0)) {
                return new String[] {url, read.title};
            }
            String page = new String(body, 0, Math.min(body.length, 200000), "UTF-8");
            Matcher m = ALTERNATE.matcher(page);
            while (m.find()) {
                Matcher h = HREF.matcher(m.group(0));
                if (h.find()) {
                    String feed = new URL(new URL(url), h.group(1).replace("&amp;", "&")).toString();
                    FeedText again = fetch(feed, agent);
                    if (again != null) {
                        return new String[] {feed, again.title};
                    }
                }
            }
        } catch (Exception broken) {
            Trace.note("no feed found " + broken.getClass().getSimpleName());
        }
        return null;
    }
}
