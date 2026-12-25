package io.github.shumtugle.nixie;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;

/**
 * Translation, made on the phone.
 *
 * The engine runs where pages run: in a view of its own that is never shown,
 * on a thread of its own, so it needs no particular processor and no page
 * waits for it. That view reads the application's files through the one
 * door below and is refused everything else: nothing it is given can leave
 * the phone.
 *
 * It is made when a page is first translated and let go a little after the
 * last one, for it holds a good deal of memory while it lives.
 */
final class Tongue {

    interface Done {
        /** Translated lines in the order they were given, or null and the word for what went wrong. */
        void back(String[] lines, String trouble);
    }

    private static final String HALL = "https://nixie.invalid/";
    /** One armful may take this long; the first also waits for the engine and its models. */
    private static final long PATIENCE = 60000L;
    private static final long FIRST = 120000L;
    private static final long REST = 120000L;

    private static final Handler CLOCK = new Handler(Looper.getMainLooper());
    private static final HashMap<Integer, Done> WAITING = new HashMap<Integer, Done>();
    private static WebView hall;
    private static boolean standing;
    private static boolean warm;
    private static String held;
    private static int jobs;

    private Tongue() {
    }

    /** On the main thread: lines through one or two pairs, answered on the main thread, once. */
    static void turn(Context context, List<String> way, JSONArray lines, Done done) {
        CLOCK.removeCallbacks(leave);
        final int job = ++jobs;
        WAITING.put(job, done);
        String call;
        try {
            JSONArray pieces = new JSONArray();
            for (String pair : way) {
                pieces.put(Stock.piece(context, pair));
            }
            call = "turn(" + job + "," + pieces + "," + lines + ")";
        } catch (Exception broken) {
            Trace.note("translation not asked, " + broken.getMessage());
            answer(job, null, "turn_failed");
            return;
        }
        if (hall == null) {
            build(context.getApplicationContext());
        }
        if (standing) {
            hall.evaluateJavascript(call, null);
        } else {
            held = held == null ? call : held + ";" + call;
        }
        CLOCK.postDelayed(new Runnable() {
            public void run() {
                if (WAITING.containsKey(job)) {
                    Trace.note("the translator did not answer in time");
                    answer(job, null, "turn_failed");
                    drop();
                }
            }
        }, warm ? PATIENCE : FIRST);
    }

    private static void rest() {
        CLOCK.removeCallbacks(leave);
        CLOCK.postDelayed(leave, REST);
    }

    private static final Runnable leave = new Runnable() {
        public void run() {
            if (WAITING.isEmpty()) {
                drop();
            }
        }
    };

    static void drop() {
        CLOCK.removeCallbacks(leave);
        if (hall != null) {
            hall.destroy();
            Trace.note("the translator rests");
        }
        hall = null;
        standing = false;
        warm = false;
        held = null;
    }

    private static void answer(int job, String[] lines, String trouble) {
        Done done = WAITING.remove(job);
        if (WAITING.isEmpty()) {
            rest();
        }
        if (done != null) {
            done.back(lines, trouble);
        }
    }

    private static void build(final Context app) {
        final long began = System.currentTimeMillis();
        hall = new WebView(app);
        hall.getSettings().setJavaScriptEnabled(true);
        hall.addJavascriptInterface(new Bridge(began), "bridge");
        hall.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view,
                    WebResourceRequest request) {
                return door(app, request.getUrl());
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (view != hall || standing) {
                    return;
                }
                standing = true;
                if (held != null) {
                    view.evaluateJavascript(held, null);
                    held = null;
                }
            }

            @Override
            public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                if (view == hall) {
                    fell();
                }
                return true;
            }
        });
        hall.loadUrl(HALL);
    }

    /** The engine's process went, most likely for want of memory. */
    static void fell() {
        Trace.note("the translator fell");
        drop();
        for (Integer job : WAITING.keySet().toArray(new Integer[0])) {
            answer(job, null, "turn_failed");
        }
    }

    /** The application's own files and nothing else; whatever else is asked for is not there. */
    private static WebResourceResponse door(Context app, Uri where) {
        try {
            if ("nixie.invalid".equals(where.getHost())) {
                List<String> path = where.getPathSegments();
                if (path.isEmpty()) {
                    return new WebResourceResponse("text/html", "UTF-8", new ByteArrayInputStream(
                        "<!doctype html><script src=/mill/hall.js></script>".getBytes("UTF-8")));
                }
                InputStream in = null;
                if (path.size() == 2 && "mill".equals(path.get(0))
                        && path.get(1).matches("[a-z]+\\.(js|wasm)")) {
                    in = app.getAssets().open("mill/" + path.get(1));
                } else if (path.size() == 3 && "language".equals(path.get(0))) {
                    File f = Stock.file(app, path.get(1), path.get(2));
                    in = f == null ? null : new FileInputStream(f);
                }
                if (in != null) {
                    boolean script = where.getPath().endsWith(".js");
                    return new WebResourceResponse(
                        script ? "text/javascript" : "application/octet-stream",
                        script ? "UTF-8" : null, in);
                }
            }
        } catch (Exception broken) {
            Trace.note("the translator found no file " + broken.getClass().getSimpleName());
        }
        return new WebResourceResponse("text/plain", "UTF-8", 404, "Not here",
            new HashMap<String, String>(), new ByteArrayInputStream(new byte[0]));
    }

    /** What the hidden page may say: answers, and nothing else. */
    private static final class Bridge {
        private final long began;

        Bridge(long began) {
            this.began = began;
        }

        @JavascriptInterface
        public void said(final int job, String text) {
            String[] lines = null;
            try {
                JSONArray all = new JSONArray(text);
                lines = new String[all.length()];
                for (int i = 0; i < lines.length; i++) {
                    lines[i] = all.optString(i, "");
                }
            } catch (Exception broken) {
                Trace.note("the translator's answer is unreadable");
            }
            final String[] got = lines;
            CLOCK.post(new Runnable() {
                public void run() {
                    if (!warm) {
                        warm = true;
                        Trace.note("the translator woke in "
                            + (System.currentTimeMillis() - began) + " ms");
                    }
                    answer(job, got, got == null ? "turn_failed" : null);
                }
            });
        }

        @JavascriptInterface
        public void failed(final int job, final String why) {
            CLOCK.post(new Runnable() {
                public void run() {
                    Trace.note("translation failed, " + why);
                    answer(job, null, why.startsWith("old") ? "turn_old" : "turn_failed");
                    fell();
                }
            });
        }
    }
}
