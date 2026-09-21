package io.github.shumtugle.nixie;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.ByteArrayOutputStream;

/**
 * A document held open for reading.
 *
 * The phone draws PDF pages itself; there is no library here and none is
 * needed. What the platform does not do is lay pages out for reading, so
 * the pages are asked for one by one, as the reader scrolls to them, at the
 * width they will be shown, and handed over as pictures.
 *
 * The platform's drawer opens one page at a time and belongs to one thread
 * at a time, so every use of it waits its turn. A closed document answers
 * nothing rather than failing.
 */
final class Leaf {

    /** A page is never drawn wider than this, however far the reader zooms. */
    private static final int WIDEST = 2048;

    private final Object turn = new Object();
    private ParcelFileDescriptor file;
    private PdfRenderer doc;
    private int[] wide;
    private int[] tall;

    /** Changes with every opening, so a page asked for a closed document is refused. */
    final String token;
    final String name;
    final Uri uri;
    /** The catalogue's key for the file, when it came through the catalogue. */
    final String key;

    private Leaf(String name, Uri uri, String key) {
        this.name = name;
        this.uri = uri;
        this.key = key;
        this.token = Long.toHexString(System.nanoTime());
    }

    /**
     * Opens a document and reads every page's size, so the column can be
     * laid out before any page is drawn. Slow for long documents; called
     * off the main thread.
     */
    static Leaf open(Context context, Uri uri, String name, String key) throws Exception {
        Leaf leaf = new Leaf(name, uri, key);
        leaf.file = context.getContentResolver().openFileDescriptor(uri, "r");
        if (leaf.file == null) {
            throw new java.io.FileNotFoundException();
        }
        try {
            leaf.doc = new PdfRenderer(leaf.file);
        } catch (Exception broken) {
            leaf.close();
            throw broken;
        }
        int count = leaf.doc.getPageCount();
        leaf.wide = new int[count];
        leaf.tall = new int[count];
        for (int i = 0; i < count; i++) {
            PdfRenderer.Page page = leaf.doc.openPage(i);
            leaf.wide[i] = Math.max(1, page.getWidth());
            leaf.tall[i] = Math.max(1, page.getHeight());
            page.close();
        }
        return leaf;
    }

    int count() {
        return wide == null ? 0 : wide.length;
    }

    int wide(int page) {
        return wide[page];
    }

    int tall(int page) {
        return tall[page];
    }

    /**
     * One page as a picture of the given width, on white, as the paper it
     * was meant for. Null when the document is closed or the page is not
     * there.
     */
    byte[] shot(int page, int width) {
        synchronized (turn) {
            if (doc == null || page < 0 || page >= count()) {
                return null;
            }
            int w = Math.max(200, Math.min(WIDEST, width));
            int h = Math.max(1, Math.round(w * (tall[page] / (float) wide[page])));
            Bitmap sheet = null;
            PdfRenderer.Page open = null;
            try {
                sheet = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                sheet.eraseColor(Color.WHITE);
                open = doc.openPage(page);
                open.render(sheet, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                sheet.compress(Bitmap.CompressFormat.JPEG, 88, out);
                return out.toByteArray();
            } catch (RuntimeException broken) {
                Trace.note("page not drawn " + broken.getClass().getSimpleName());
                return null;
            } catch (OutOfMemoryError full) {
                Trace.note("page too large to draw");
                return null;
            } finally {
                if (open != null) {
                    open.close();
                }
                if (sheet != null) {
                    sheet.recycle();
                }
            }
        }
    }

    void close() {
        synchronized (turn) {
            try {
                if (doc != null) {
                    doc.close();
                }
            } catch (RuntimeException ignored) {
                // closing twice is not worth a word
            }
            try {
                if (file != null) {
                    file.close();
                }
            } catch (Exception ignored) {
                // the descriptor is gone either way
            }
            doc = null;
            file = null;
        }
    }
}
