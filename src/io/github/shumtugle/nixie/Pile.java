package io.github.shumtugle.nixie;

import android.app.DownloadManager;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;

/**
 * What the browser has fetched, in one list.
 *
 * Two roads bring a file in. The system's downloader carries everything
 * with an address, and keeps its own record: what, from where, how far it
 * has got. Files without an address are written by the browser itself into
 * the same folders, and the phone's media index knows those. A file can be
 * in both records; it is listed once, under the downloader's record, which
 * knows more about it.
 *
 * Nothing outside the browser's own folders is looked at. This is not a
 * file manager; it is the other half of the download button.
 */
final class Pile {

    static final int READY = 0;
    static final int RUNNING = 1;
    static final int WAITING = 2;
    static final int FAILED = 3;

    /** One file as the catalogue shows it. */
    static final class Got {
        /** "d" and the downloader's number, or "m" and the index address. */
        String key;
        String name = "";
        String kind = "";
        String shelf = Environment.DIRECTORY_DOWNLOADS;
        String from = "";
        long size = -1L;
        long done = 0L;
        long when;
        int state = READY;
        Uri uri;
    }

    private Pile() {
    }

    static ArrayList<Got> list(Context context) {
        ArrayList<Got> out = new ArrayList<Got>();
        HashSet<String> seen = new HashSet<String>();
        managed(context, out, seen);
        indexed(context, out, seen);
        Collections.sort(out, new Comparator<Got>() {
            public int compare(Got a, Got b) {
                return a.when == b.when ? 0 : (a.when > b.when ? -1 : 1);
            }
        });
        return out;
    }

    /** The downloader's record: only this browser's downloads are ever returned. */
    private static void managed(Context context, ArrayList<Got> out, HashSet<String> seen) {
        DownloadManager keeper = (DownloadManager) context.getSystemService(
            Context.DOWNLOAD_SERVICE);
        if (keeper == null) {
            return;
        }
        Cursor rows = null;
        try {
            rows = keeper.query(new DownloadManager.Query());
            while (rows != null && rows.moveToNext()) {
                Got one = new Got();
                long id = rows.getLong(rows.getColumnIndexOrThrow(DownloadManager.COLUMN_ID));
                one.key = "d" + id;
                one.name = text(rows, DownloadManager.COLUMN_TITLE);
                one.kind = text(rows, DownloadManager.COLUMN_MEDIA_TYPE);
                one.from = text(rows, DownloadManager.COLUMN_URI);
                one.size = rows.getLong(rows.getColumnIndexOrThrow(
                    DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                one.done = rows.getLong(rows.getColumnIndexOrThrow(
                    DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                one.when = rows.getLong(rows.getColumnIndexOrThrow(
                    DownloadManager.COLUMN_LAST_MODIFIED_TIMESTAMP));
                int status = rows.getInt(rows.getColumnIndexOrThrow(
                    DownloadManager.COLUMN_STATUS));
                one.state = status == DownloadManager.STATUS_SUCCESSFUL ? READY
                    : status == DownloadManager.STATUS_RUNNING ? RUNNING
                    : status == DownloadManager.STATUS_FAILED ? FAILED : WAITING;
                String local = text(rows, DownloadManager.COLUMN_LOCAL_URI);
                if (one.state == READY) {
                    one.uri = keeper.getUriForDownloadedFile(id);
                    if (one.uri == null) {
                        /* A record whose file is gone: deleted by hand, or by
                           another application. It is not shown as if it were
                           still there. */
                        continue;
                    }
                }
                one.shelf = Haul.shelf(one.kind, one.name);
                String place = relative(local);
                if (place != null) {
                    seen.add(place);
                }
                out.add(one);
            }
        } catch (RuntimeException broken) {
            Trace.note("downloader record unreadable " + broken.getClass().getSimpleName());
        } finally {
            if (rows != null) {
                rows.close();
            }
        }
    }

    /**
     * The media index, for what the browser wrote itself. Only the
     * browser's own folders are asked for, and from Android 11 only files
     * the index says are the browser's.
     */
    private static void indexed(Context context, ArrayList<Got> out, HashSet<String> seen) {
        if (Build.VERSION.SDK_INT < 29) {
            walked(out, seen);
            return;
        }
        Uri all = MediaStore.Files.getContentUri("external");
        String[] asked = {
            MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.MIME_TYPE, MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED, MediaStore.MediaColumns.RELATIVE_PATH
        };
        /* The bookmarks' own copies live in a folder of their own and are
           not downloads. */
        String where = MediaStore.MediaColumns.RELATIVE_PATH + " LIKE ? AND "
            + MediaStore.MediaColumns.RELATIVE_PATH + " != ?";
        String[] what = {"%/Nixie/%", Carry.SHELF};
        if (Build.VERSION.SDK_INT >= 30) {
            where += " AND " + MediaStore.MediaColumns.OWNER_PACKAGE_NAME + " = ?";
            what = new String[] {"%/Nixie/%", Carry.SHELF, context.getPackageName()};
        }
        Cursor rows = null;
        try {
            rows = context.getContentResolver().query(all, asked, where, what, null);
            while (rows != null && rows.moveToNext()) {
                Got one = new Got();
                long id = rows.getLong(0);
                one.name = rows.getString(1) == null ? "" : rows.getString(1);
                String place = (rows.getString(5) == null ? "" : rows.getString(5)) + one.name;
                if (!seen.add(place)) {
                    continue;
                }
                one.kind = rows.getString(2) == null ? "" : rows.getString(2);
                one.size = rows.getLong(3);
                one.done = one.size;
                one.when = rows.getLong(4) * 1000L;
                one.uri = ContentUris.withAppendedId(all, id);
                one.key = "m" + one.uri;
                one.shelf = Haul.shelf(one.kind, one.name);
                out.add(one);
            }
        } catch (RuntimeException broken) {
            Trace.note("media index unreadable " + broken.getClass().getSimpleName());
        } finally {
            if (rows != null) {
                rows.close();
            }
        }
    }

    /** Before Android 10 the browser's folders are simply read. */
    private static void walked(ArrayList<Got> out, HashSet<String> seen) {
        String[] shelves = {Environment.DIRECTORY_PICTURES, Environment.DIRECTORY_MOVIES,
            Environment.DIRECTORY_MUSIC, Environment.DIRECTORY_DOCUMENTS,
            Environment.DIRECTORY_DOWNLOADS};
        for (int i = 0; i < shelves.length; i++) {
            File folder = new File(Environment.getExternalStoragePublicDirectory(shelves[i]),
                "Nixie");
            File[] files = folder.listFiles();
            for (int j = 0; files != null && j < files.length; j++) {
                File f = files[j];
                String place = shelves[i] + "/Nixie/" + f.getName();
                if (!f.isFile() || !seen.add(place)) {
                    continue;
                }
                Got one = new Got();
                one.name = f.getName();
                one.size = f.length();
                one.done = one.size;
                one.when = f.lastModified();
                one.uri = Uri.fromFile(f);
                one.key = "m" + one.uri;
                one.shelf = shelves[i];
                out.add(one);
            }
        }
    }

    /** A downloader's file address as the index writes it: folder path and name. */
    private static String relative(String local) {
        if (local == null || !local.startsWith("file://")) {
            return null;
        }
        String path = Uri.decode(local.substring(7));
        String root = Environment.getExternalStorageDirectory().getAbsolutePath() + "/";
        return path.startsWith(root) ? path.substring(root.length()) : null;
    }

    private static String text(Cursor rows, String column) {
        int at = rows.getColumnIndex(column);
        String value = at < 0 ? null : rows.getString(at);
        return value == null ? "" : value;
    }

    static Got find(Context context, String key) {
        if (key == null) {
            return null;
        }
        ArrayList<Got> all = list(context);
        for (int i = 0; i < all.size(); i++) {
            if (key.equals(all.get(i).key)) {
                return all.get(i);
            }
        }
        return null;
    }

    /**
     * Takes a file away: from the downloader, which deletes the file with its
     * record and stops it if it is still coming, or from the index.
     */
    static boolean remove(Context context, String key) {
        try {
            if (key.startsWith("d")) {
                DownloadManager keeper = (DownloadManager) context.getSystemService(
                    Context.DOWNLOAD_SERVICE);
                return keeper != null && keeper.remove(Long.parseLong(key.substring(1))) > 0;
            }
            Uri where = Uri.parse(key.substring(1));
            if ("file".equals(where.getScheme())) {
                return new File(where.getPath()).delete();
            }
            return context.getContentResolver().delete(where, null, null) > 0;
        } catch (RuntimeException broken) {
            Trace.note("removing failed " + broken.getClass().getSimpleName());
            return false;
        }
    }
}
