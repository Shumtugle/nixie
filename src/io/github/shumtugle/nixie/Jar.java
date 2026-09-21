package io.github.shumtugle.nixie;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.webkit.CookieManager;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * What happens to a site's cookies.
 *
 * Every site is left alone unless the reader says otherwise, and nothing is
 * ever wiped unless the reader has switched the wipe on. Three states:
 *
 *   usual   — cookies live as the one switch says: kept, or wiped when the
 *             browser closes;
 *   kept    — survives every wipe, together with its subdomains;
 *   session — wiped when the browser closes, even when nothing else is:
 *             the site greets you as a stranger next time, consent question
 *             and all, but works normally while you are reading it;
 *   out     — wiped after every page of the site, so it never remembers you.
 *
 * A wipe takes the site's stored data with its cookies: a question answered
 * into the page's own store would otherwise stay answered.
 *
 * The cookie store cannot list its hosts or delete by host. So the browser
 * notes, for itself, every host the pages talked to, and the wipe walks that
 * list: each cookie a host can see is written again, already expired, under
 * the host and its parent domains. A domain that a kept site also sees is
 * never touched, or wiping a neighbour would sign the reader out of the
 * site they asked to keep. With nothing kept the whole store is simply
 * cleared, which misses nothing.
 */
final class Jar {

    static final int USUAL = 0;
    static final int KEPT = 1;
    /** Wiped when the browser closes, whatever the one switch says. */
    static final int SESSION = 3;
    static final int OUT = 2;

    private static final int MOST_HOSTS = 3000;
    private static final Set<String> HEARD = new LinkedHashSet<String>();
    private static boolean loaded;

    private Jar() {
    }

    private static SharedPreferences store(Context context) {
        return context.getSharedPreferences("jar", Context.MODE_PRIVATE);
    }

    private static boolean started;

    /**
     * True only the first time in a process. A window made again — after a
     * change the system handles by rebuilding it, or after a copy is taken —
     * is not a fresh start, and must not wipe.
     */
    static synchronized boolean freshStart() {
        if (started) {
            return false;
        }
        started = true;
        return true;
    }

    /**
     * Whether a page may hand cookies to the sites it borrows things from.
     * Allowed, one shop's shelf follows the reader across every other site;
     * refused by default, which is what the rest of the web has settled on.
     */
    static boolean blockOthers(Context context) {
        return store(context).getBoolean("others", true);
    }

    static void setBlockOthers(Context context, boolean out) {
        store(context).edit().putBoolean("others", out).apply();
    }

    static boolean wipeOnExit(Context context) {
        return store(context).getBoolean("wipe", false);
    }

    static void setWipeOnExit(Context context, boolean on) {
        store(context).edit().putBoolean("wipe", on).apply();
    }

    static TreeSet<String> kept(Context context) {
        return new TreeSet<String>(store(context).getStringSet("kept", new TreeSet<String>()));
    }

    static TreeSet<String> out(Context context) {
        return new TreeSet<String>(store(context).getStringSet("out", new TreeSet<String>()));
    }

    static TreeSet<String> session(Context context) {
        return new TreeSet<String>(store(context).getStringSet("session", new TreeSet<String>()));
    }

    /** A host's state; a kept or refused parent domain speaks for its subdomains. */
    static int mode(Context context, String host) {
        if (host == null || host.length() == 0) {
            return USUAL;
        }
        if (covered(host, kept(context))) {
            return KEPT;
        }
        if (covered(host, out(context))) {
            return OUT;
        }
        if (covered(host, session(context))) {
            return SESSION;
        }
        return USUAL;
    }

    static void setMode(Context context, String host, int mode) {
        if (host == null || host.length() == 0) {
            return;
        }
        TreeSet<String> keep = kept(context);
        TreeSet<String> refuse = out(context);
        TreeSet<String> visit = session(context);
        keep.remove(host);
        refuse.remove(host);
        visit.remove(host);
        if (mode == KEPT) {
            keep.add(host);
        } else if (mode == OUT) {
            refuse.add(host);
        } else if (mode == SESSION) {
            visit.add(host);
        }
        store(context).edit().putStringSet("kept", keep).putStringSet("out", refuse)
            .putStringSet("session", visit).apply();
    }

    /** The host itself, or a subdomain of one on the list. */
    static boolean covered(String host, Collection<String> list) {
        for (String one : list) {
            if (host.equals(one) || host.endsWith("." + one)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------ the list

    /** A host a page talked to. Called from the network thread for every request. */
    static void heard(String host) {
        if (host == null || host.length() == 0) {
            return;
        }
        synchronized (HEARD) {
            if (HEARD.size() < MOST_HOSTS) {
                HEARD.add(host.toLowerCase(java.util.Locale.ROOT));
            }
        }
    }

    private static void load(Context context) {
        synchronized (HEARD) {
            if (!loaded) {
                HEARD.addAll(store(context).getStringSet("heard", new TreeSet<String>()));
                loaded = true;
            }
        }
    }

    /** Written when the browser steps back; only host names, only on the phone. */
    static void keepHeard(Context context) {
        load(context);
        TreeSet<String> copy;
        synchronized (HEARD) {
            copy = new TreeSet<String>(HEARD);
        }
        store(context).edit().putStringSet("heard", copy).apply();
    }

    // ------------------------------------------------------------ the list itself

    /**
     * Every cookie a host can be sent, with the domain it sits on: the host
     * itself, then its parents, stopping before the part nobody owns. The
     * same cookie seen twice is listed once, under the nearest domain.
     *
     * This is a reader's window into the jar, not a policy: a site's own
     * name for you is sometimes the one thing another program needs.
     */
    static ArrayList<String[]> listed(String host) {
        ArrayList<String[]> out = new ArrayList<String[]>();
        if (host == null || host.length() == 0) {
            return out;
        }
        CookieManager jar = CookieManager.getInstance();
        HashSet<String> had = new HashSet<String>();
        String climb = host;
        while (climb != null && climb.indexOf('.') > 0) {
            String line = null;
            try {
                line = jar.getCookie("https://" + climb + "/");
            } catch (RuntimeException broken) {
                line = null;
            }
            if (line != null) {
                String[] parts = line.split(";");
                for (int i = 0; i < parts.length; i++) {
                    String one = parts[i].trim();
                    int eq = one.indexOf('=');
                    if (eq <= 0) {
                        continue;
                    }
                    String name = one.substring(0, eq);
                    if (had.add(name)) {
                        out.add(new String[] {name, one.substring(eq + 1), climb});
                    }
                }
            }
            int dot = climb.indexOf('.');
            String up = climb.substring(dot + 1);
            climb = up.indexOf('.') > 0 ? up : null;
        }
        return out;
    }

    /** One cookie by name, wherever it sits, or null. */
    static String[] one(String host, String name) {
        for (String[] cookie : listed(host)) {
            if (cookie[0].equals(name)) {
                return cookie;
            }
        }
        return null;
    }

    /** One cookie taken out, at the host and at the domain it sits on. */
    static void dropOne(String host, String[] cookie) {
        CookieManager jar = CookieManager.getInstance();
        String dead = cookie[0] + "=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/";
        try {
            jar.setCookie("https://" + host + "/", dead);
            jar.setCookie("https://" + cookie[2] + "/", dead);
            jar.setCookie("https://" + cookie[2] + "/", dead + "; Domain=" + cookie[2]);
            jar.setCookie("https://" + cookie[2] + "/", dead + "; Domain=." + cookie[2]);
            jar.flush();
        } catch (RuntimeException broken) {
            Trace.note("cookie not dropped");
        }
    }

    // ------------------------------------------------------------ wiping

    /**
     * The wipe: everything but the kept sites. Runs off the main thread;
     * the hosts it walked are forgotten afterwards, the kept ones stay noted.
     */
    /** Whether a wipe at closing would do anything at all. */
    static boolean wipes(Context context) {
        return wipeOnExit(context) || !session(context).isEmpty();
    }

    static void wipe(final Context context, final Runnable then) {
        load(context);
        final boolean everything = wipeOnExit(context);
        final TreeSet<String> visit = session(context);
        final TreeSet<String> keep = kept(context);
        final ArrayList<String> hosts;
        synchronized (HEARD) {
            hosts = new ArrayList<String>(HEARD);
        }
        /* The store is first reached on the main thread: the engine behind it
           may not be started yet, and it starts only there. */
        final CookieManager jar = CookieManager.getInstance();
        new Thread(new Runnable() {
            public void run() {
                int walked = 0;
                if (everything && keep.isEmpty()) {
                    jar.removeAllCookies(null);
                    forgetStores(context, hosts, keep);
                } else {
                    for (int i = 0; i < hosts.size(); i++) {
                        String host = hosts.get(i);
                        if (covered(host, keep)) {
                            continue;
                        }
                        if (!everything && !covered(host, visit)) {
                            continue;
                        }
                        if (expire(host, null, keep) > 0) {
                            walked++;
                        }
                        forget(context, host);
                    }
                }
                jar.flush();
                synchronized (HEARD) {
                    if (everything) {
                        HEARD.clear();
                        for (int i = 0; i < hosts.size(); i++) {
                            if (covered(hosts.get(i), keep)) {
                                HEARD.add(hosts.get(i));
                            }
                        }
                    }
                }
                keepHeard(context);
                Trace.note("cookies wiped" + (keep.isEmpty() ? ", all" : ", hosts " + walked));
                if (then != null) {
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(then);
                }
            }
        }).start();
    }

    /** One site kept out: its cookies and what it stored go now. */
    static void wipeOne(final Context context, final String host) {
        final TreeSet<String> keep = kept(context);
        final CookieManager jar = CookieManager.getInstance();
        new Thread(new Runnable() {
            public void run() {
                int gone = expire(host, null, keep);
                jar.flush();
                if (gone > 0) {
                    Trace.note("kept out, cookies " + gone);
                }
            }
        }).start();
        forget(context, host);
    }

    /**
     * What a site stored on the phone, for the site and the usual name it
     * also answers to. Asked of the engine, which does this on its own thread.
     */
    static void forget(Context context, String host) {
        try {
            android.webkit.WebStorage store = android.webkit.WebStorage.getInstance();
            store.deleteOrigin("https://" + host);
            store.deleteOrigin("http://" + host);
            store.deleteOrigin("https://www." + host);
        } catch (RuntimeException broken) {
            Trace.note("storage not cleared " + broken.getClass().getSimpleName());
        }
    }

    private static void forgetStores(Context context, java.util.List<String> hosts,
                                     Collection<String> keep) {
        for (int i = 0; i < hosts.size(); i++) {
            if (!covered(hosts.get(i), keep)) {
                forget(context, hosts.get(i));
            }
        }
    }

    /**
     * Expires every cookie a host can see, under the host and its parent
     * domains, at the given page's paths as well as the root. Domains that
     * a kept site sees are skipped. Returns how many names were written over.
     */
    static int expire(String host, String page, Collection<String> keep) {
        CookieManager jar = CookieManager.getInstance();
        ArrayList<String> where = new ArrayList<String>();
        if (page != null) {
            where.add(page);
        }
        where.add("https://" + host + "/");
        where.add("http://" + host + "/");
        LinkedHashSet<String> names = new LinkedHashSet<String>();
        for (int i = 0; i < where.size(); i++) {
            names.addAll(names(jar.getCookie(where.get(i))));
        }
        if (names.isEmpty()) {
            return 0;
        }
        ArrayList<String> domains = new ArrayList<String>();
        domains.add("");
        String[] labels = host.split("\\.");
        for (int i = 0; i < labels.length - 1; i++) {
            StringBuilder d = new StringBuilder();
            for (int j = i; j < labels.length; j++) {
                d.append(j > i ? "." : "").append(labels[j]);
            }
            String domain = d.toString();
            if (!seenByKept(domain, keep)) {
                domains.add(domain);
            }
        }
        List<String> paths = paths(page);
        for (String name : names) {
            for (int w = 0; w < where.size(); w++) {
                boolean secure = where.get(w).startsWith("https:");
                for (int d = 0; d < domains.size(); d++) {
                    for (int q = 0; q < paths.size(); q++) {
                        StringBuilder gone = new StringBuilder();
                        gone.append(name).append("=; Max-Age=0; ")
                            .append("Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=")
                            .append(paths.get(q));
                        if (domains.get(d).length() > 0) {
                            gone.append("; Domain=").append(domains.get(d));
                        }
                        if (secure) {
                            gone.append("; Secure");
                        }
                        jar.setCookie(where.get(w), gone.toString());
                    }
                }
            }
        }
        return names.size();
    }

    /** A domain whose cookies a kept host would also be sent. */
    private static boolean seenByKept(String domain, Collection<String> keep) {
        for (String one : keep) {
            if (one.equals(domain) || one.endsWith("." + domain)) {
                return true;
            }
        }
        return false;
    }

    private static List<String> paths(String page) {
        ArrayList<String> paths = new ArrayList<String>();
        paths.add("/");
        if (page == null) {
            return paths;
        }
        String path = Uri.parse(page).getPath();
        if (path == null) {
            return paths;
        }
        String[] steps = path.split("/");
        StringBuilder p = new StringBuilder();
        for (int i = 1; i < steps.length && paths.size() < 5; i++) {
            if (steps[i].length() == 0) {
                continue;
            }
            p.append('/').append(steps[i]);
            paths.add(p.toString());
        }
        return paths;
    }

    static LinkedHashSet<String> names(String cookies) {
        LinkedHashSet<String> out = new LinkedHashSet<String>();
        if (cookies == null) {
            return out;
        }
        String[] parts = cookies.split(";");
        for (int j = 0; j < parts.length; j++) {
            String part = parts[j].trim();
            int eq = part.indexOf('=');
            String name = eq < 0 ? part : part.substring(0, eq).trim();
            if (name.length() > 0) {
                out.add(name);
            }
        }
        return out;
    }
}
