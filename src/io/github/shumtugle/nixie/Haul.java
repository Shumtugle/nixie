package io.github.shumtugle.nixie;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.MimeTypeMap;
import android.webkit.ValueCallback;
import android.webkit.WebView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/**
 * Files that have no address.
 *
 * A blob address is not a place on a server but a handle to bytes the page
 * made for itself, and the system's downloader refuses it. The bytes can be
 * reached only from inside that page. So a small script reads them there and
 * leaves them, as text, where the next script can pick them up; the browser
 * collects them piece by piece and writes the file itself.
 *
 * No bridge is opened into the page for this. A bridge is an object any
 * script on the page can find, keep and call; polling asks the page only
 * questions the browser chose, and a page that meddles with the answer can
 * spoil nothing but its own file.
 *
 * A data address carries its bytes in itself and needs no page at all.
 */
final class Haul {

    /** Where a haul ends; called once, on the main thread. */
    interface Done {
        void landed(String name, boolean ok);
    }

    /** Larger than this is refused rather than carried through script text. */
    private static final long MOST = 48L * 1024L * 1024L;
    private static final int PIECE = 512 * 1024;
    private static final long PATIENCE = 60000L;
    private static final long BEAT = 150L;

    private Haul() {
    }

    // ------------------------------------------------------------ from a page

    /**
     * Takes a blob out of the page that made it. The page must still be the
     * one that made it: a blob lives only as long as its document.
     */
    static void fromPage(final Context context, final WebView page, String url,
                         final String type, final String name, final Done done) {
        final Handler clock = new Handler(Looper.getMainLooper());
        final String key = "k" + Long.toHexString(System.nanoTime());
        final long started = System.currentTimeMillis();
        page.evaluateJavascript(start(url, key), null);

        clock.postDelayed(new Runnable() {
            final StringBuilder body = new StringBuilder();
            long length = -1L;
            String told = "";

            public void run() {
                if (System.currentTimeMillis() - started > PATIENCE) {
                    finish(page, key);
                    Trace.note("blob gave up waiting");
                    done.landed(name, false);
                    return;
                }
                final Runnable again = this;
                if (length < 0) {
                    page.evaluateJavascript(ask(key), new ValueCallback<String>() {
                        public void onReceiveValue(String answer) {
                            String state = plain(answer);
                            if (state.startsWith("ready:")) {
                                int cut = state.lastIndexOf(':');
                                told = state.substring(6, cut);
                                length = Long.parseLong(state.substring(cut + 1));
                                clock.post(again);
                            } else if ("wait".equals(state)) {
                                clock.postDelayed(again, BEAT);
                            } else {
                                finish(page, key);
                                Trace.note("blob " + state);
                                done.landed(name, false);
                            }
                        }
                    });
                    return;
                }
                if (body.length() >= length) {
                    finish(page, key);
                    final String text = body.toString();
                    final String given = type != null && type.length() > 0 ? type : told;
                    new Thread(new Runnable() {
                        public void run() {
                            byte[] bytes = null;
                            try {
                                bytes = Base64.decode(text, Base64.DEFAULT);
                            } catch (IllegalArgumentException broken) {
                                Trace.note("blob was not base64");
                            }
                            final String kind = bytes == null ? given : truly(given, bytes);
                            final String named = bytes == null ? name : fixed(name, kind, bytes);
                            final boolean ok = bytes != null && write(context, named, kind, bytes);
                            clock.post(new Runnable() {
                                public void run() {
                                    done.landed(named, ok);
                                }
                            });
                        }
                    }).start();
                    return;
                }
                page.evaluateJavascript(piece(key, body.length()), new ValueCallback<String>() {
                    public void onReceiveValue(String answer) {
                        String part = plain(answer);
                        if (part.length() == 0) {
                            finish(page, key);
                            done.landed(name, false);
                            return;
                        }
                        body.append(part);
                        clock.post(again);
                    }
                });
            }
        }, BEAT);
    }

    /** Reads the blob in the page and leaves its bytes, as base64, under a key. */
    private static String start(String url, String key) {
        return "(function(){var box=window.__nixieHaul||(window.__nixieHaul={});"
            + "box['" + key + "']={state:'wait'};"
            + "try{fetch(" + quoted(url) + ").then(function(r){return r.blob()})"
            + ".then(function(b){if(b.size>" + MOST + "){box['" + key + "']={state:'large'};"
            + "return}var f=new FileReader();f.onloadend=function(){var s=String(f.result);"
            + "box['" + key + "']={state:'ready',type:b.type||'',"
            + "data:s.substring(s.indexOf(',')+1)}};"
            + "f.onerror=function(){box['" + key + "']={state:'unread'}};"
            + "f.readAsDataURL(b)}).catch(function(){box['" + key + "']={state:'gone'}})"
            + "}catch(e){box['" + key + "']={state:'gone'}}return 1})()";
    }

    private static String ask(String key) {
        return "(function(){var b=(window.__nixieHaul||{})['" + key + "'];"
            + "if(!b)return 'gone';if(b.state!=='ready')return b.state;"
            + "return 'ready:'+String(b.type).replace(/:/g,'')+':'+b.data.length})()";
    }

    private static String piece(String key, int from) {
        return "(function(){var b=(window.__nixieHaul||{})['" + key + "'];"
            + "return b&&b.data?b.data.substr(" + from + "," + PIECE + "):''})()";
    }

    private static void finish(WebView page, String key) {
        page.evaluateJavascript("(function(){if(window.__nixieHaul)"
            + "delete window.__nixieHaul['" + key + "']})()", null);
    }

    /** An address made safe as a script string. */
    private static String quoted(String text) {
        StringBuilder out = new StringBuilder("'");
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' || c == '\'') {
                out.append('\\').append(c);
            } else if (c < 0x20 || c == 0x2028 || c == 0x2029 || c == '<' || c == '>') {
                out.append(String.format(java.util.Locale.ROOT, "\\u%04x", (int) c));
            } else {
                out.append(c);
            }
        }
        return out.append('\'').toString();
    }

    /** The engine returns a quoted string; base64 and our short words need no unescaping. */
    private static String plain(String answer) {
        if (answer == null || answer.equals("null")) {
            return "";
        }
        String out = answer;
        if (out.length() >= 2 && out.startsWith("\"") && out.endsWith("\"")) {
            out = out.substring(1, out.length() - 1);
        }
        return out.replace("\\/", "/");
    }

    // ------------------------------------------------------------ from itself

    /** A data address: the bytes are in the address. */
    static void fromItself(final Context context, final String url, final String name,
                           final Done done) {
        final Handler clock = new Handler(Looper.getMainLooper());
        new Thread(new Runnable() {
            public void run() {
                String kind = "";
                byte[] bytes = null;
                try {
                    int comma = url.indexOf(',');
                    String head = url.substring(5, comma);
                    String data = url.substring(comma + 1);
                    boolean packed = head.endsWith(";base64");
                    kind = head.split(";")[0];
                    bytes = packed ? Base64.decode(data, Base64.DEFAULT)
                        : Uri.decode(data).getBytes("UTF-8");
                } catch (Exception broken) {
                    Trace.note("data address unreadable");
                }
                if (bytes != null) {
                    kind = truly(kind, bytes);
                }
                final String named = bytes == null ? name : fixed(name, kind, bytes);
                final boolean ok = bytes != null && bytes.length <= MOST
                    && write(context, named, kind, bytes);
                clock.post(new Runnable() {
                    public void run() {
                        done.landed(named, ok);
                    }
                });
            }
        }).start();
    }

    // ------------------------------------------------------------- the file

    /**
     * Which public folder a file belongs in. The declared type decides; the
     * name settles only what the type leaves open.
     */
    static String shelf(String kind, String name) {
        String type = kind == null ? "" : kind.toLowerCase(java.util.Locale.ROOT);
        String file = name == null ? "" : name.toLowerCase(java.util.Locale.ROOT);
        if (type.startsWith("image/") || ends(file, ".jpg", ".jpeg", ".png", ".gif",
                ".webp", ".heic", ".heif", ".avif", ".svg", ".bmp")) {
            return Environment.DIRECTORY_PICTURES;
        }
        if (type.startsWith("video/") || ends(file, ".mp4", ".mkv", ".webm", ".mov",
                ".avi", ".m4v", ".ogv", ".3gp")) {
            return Environment.DIRECTORY_MOVIES;
        }
        if (type.startsWith("audio/") || ends(file, ".mp3", ".m4a", ".opus", ".ogg",
                ".oga", ".flac", ".wav", ".aac", ".weba")) {
            return Environment.DIRECTORY_MUSIC;
        }
        if (type.startsWith("text/") || type.equals("application/pdf")
                || type.contains("epub") || type.contains("word")
                || type.contains("opendocument") || type.contains("spreadsheet")
                || type.contains("presentation") || type.contains("rtf")
                || ends(file, ".pdf", ".txt", ".md", ".epub", ".fb2", ".djvu", ".doc",
                    ".docx", ".odt", ".ods", ".odp", ".xls", ".xlsx", ".ppt", ".pptx",
                    ".rtf", ".csv")) {
            return Environment.DIRECTORY_DOCUMENTS;
        }
        return Environment.DIRECTORY_DOWNLOADS;
    }

    private static boolean ends(String name, String... tails) {
        for (int i = 0; i < tails.length; i++) {
            if (name.endsWith(tails[i])) {
                return true;
            }
        }
        return false;
    }

    /**
     * The type worth believing. A blob made without one comes back from the
     * page as plain text, and a server that knows nothing says octet-stream;
     * in both cases the first bytes are the better witness.
     */
    static String truly(String kind, byte[] bytes) {
        String type = kind == null ? "" : kind.split(";")[0].trim().toLowerCase(java.util.Locale.ROOT);
        if (type.length() > 0 && !type.equals("text/plain")
                && !type.equals("application/octet-stream")) {
            return kind;
        }
        String seen = sniff(bytes);
        if (seen == null) {
            return kind;
        }
        String found = MimeTypeMap.getSingleton().getMimeTypeFromExtension(seen);
        return found != null ? found : kind;
    }

    /**
     * A name that says what the file is. The guess was made before the bytes
     * came; now the type, or failing that the first bytes, settle the tail.
     */
    static String fixed(String name, String kind, byte[] bytes) {
        String base = name == null || name.length() == 0 ? "file" : name;
        int dot = base.lastIndexOf('.');
        String tail = dot > 0 ? base.substring(dot + 1).toLowerCase(java.util.Locale.ROOT) : "";
        if (tail.length() > 0 && !tail.equals("bin") && !tail.equals("dat")) {
            return base;
        }
        String bare = dot > 0 ? base.substring(0, dot) : base;
        String type = kind == null ? "" : kind.split(";")[0].trim();
        String known = MimeTypeMap.getSingleton().getExtensionFromMimeType(type);
        if (known == null) {
            known = sniff(bytes);
        }
        return known == null ? base : bare + "." + known;
    }

    /** What a file is, read off its first bytes, when nothing else says. */
    static String sniff(byte[] head) {
        if (head == null || head.length < 12) {
            return null;
        }
        if (head[0] == 'I' && head[1] == 'D' && head[2] == '3') {
            return "mp3";
        }
        if (head[4] == 'f' && head[5] == 't' && head[6] == 'y' && head[7] == 'p') {
            return head[8] == 'M' && head[9] == '4' && head[10] == 'A' ? "m4a" : "mp4";
        }
        if (head[0] == 'O' && head[1] == 'g' && head[2] == 'g') {
            return "ogg";
        }
        if (head[0] == 'f' && head[1] == 'L' && head[2] == 'a' && head[3] == 'C') {
            return "flac";
        }
        if (head[0] == 'R' && head[1] == 'I' && head[2] == 'F' && head[3] == 'F') {
            if (head[8] == 'W' && head[9] == 'E' && head[10] == 'B') {
                return "webp";
            }
            return head[8] == 'W' && head[9] == 'A' ? "wav" : "avi";
        }
        if ((head[0] & 0xFF) == 0x1A && (head[1] & 0xFF) == 0x45) {
            return "webm";
        }
        if ((head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8) {
            return "jpg";
        }
        if ((head[0] & 0xFF) == 0x89 && head[1] == 'P' && head[2] == 'N') {
            return "png";
        }
        if (head[0] == 'G' && head[1] == 'I' && head[2] == 'F') {
            return "gif";
        }
        if (head[0] == '%' && head[1] == 'P' && head[2] == 'D' && head[3] == 'F') {
            return "pdf";
        }
        if (head[0] == 'P' && head[1] == 'K') {
            return "zip";
        }
        if ((head[0] & 0xFF) == 0xFF && (head[1] & 0xE0) == 0xE0) {
            return "mp3";
        }
        return null;
    }

    /**
     * Writes the bytes where their kind lives, in the browser's own folder.
     * From Android 10 through the media store, which needs no permission;
     * before that straight into the public folder.
     */
    static boolean write(Context context, String name, String kind, byte[] bytes) {
        String shelf = shelf(kind, name);
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues about = new ContentValues();
                about.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                if (kind != null && kind.length() > 0) {
                    about.put(MediaStore.MediaColumns.MIME_TYPE, kind.split(";")[0].trim());
                }
                about.put(MediaStore.MediaColumns.RELATIVE_PATH, shelf + "/Nixie");
                Uri where;
                if (shelf.equals(Environment.DIRECTORY_PICTURES)) {
                    where = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
                } else if (shelf.equals(Environment.DIRECTORY_MOVIES)) {
                    where = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
                } else if (shelf.equals(Environment.DIRECTORY_MUSIC)) {
                    where = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
                } else if (shelf.equals(Environment.DIRECTORY_DOCUMENTS)) {
                    where = MediaStore.Files.getContentUri("external");
                } else {
                    where = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
                }
                Uri made = context.getContentResolver().insert(where, about);
                if (made == null) {
                    return false;
                }
                OutputStream out = context.getContentResolver().openOutputStream(made);
                if (out == null) {
                    return false;
                }
                out.write(bytes);
                out.close();
            } else {
                File folder = new File(Environment.getExternalStoragePublicDirectory(shelf),
                    "Nixie");
                if (!folder.exists() && !folder.mkdirs()) {
                    return false;
                }
                FileOutputStream out = new FileOutputStream(new File(folder, name));
                out.write(bytes);
                out.close();
            }
            Trace.note("kept " + bytes.length + " bytes into " + shelf);
            return true;
        } catch (Exception broken) {
            Trace.note("keeping failed " + broken.getClass().getSimpleName());
            return false;
        }
    }
}
