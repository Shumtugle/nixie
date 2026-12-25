package io.github.shumtugle.nixie;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/**
 * The little faces of sites, kept by host.
 *
 * They are saved as the engine hands them over and read back into the pages
 * the browser draws for itself, inlined as data. Nothing is fetched from the
 * network to decorate a list: a settings page that quietly pings every host
 * you have ever visited would be a fine way to leak a history.
 */
public final class Faces {

    private Faces() {
    }

    private static File nest(Context context) {
        File nest = new File(context.getFilesDir(), "faces");
        if (!nest.exists()) {
            nest.mkdirs();
        }
        return nest;
    }

    private static String slug(String host) {
        if (host == null) {
            return "";
        }
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < host.length(); i++) {
            char letter = host.charAt(i);
            b.append(Character.isLetterOrDigit(letter) || letter == '.' ? letter : '_');
        }
        return b.toString();
    }

    public static void keep(Context context, String host, Bitmap face) {
        if (host == null || host.length() == 0 || face == null) {
            return;
        }
        try {
            File where = new File(nest(context), slug(host) + ".png");
            if (where.exists() && face.getWidth() <= 32) {
                return;
            }
            Bitmap small = face.getWidth() > 64
                ? Bitmap.createScaledBitmap(face, 64, 64, true) : face;
            FileOutputStream out = new FileOutputStream(where);
            small.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.close();
        } catch (Exception broken) {
            // a face is a nicety, never a reason to stop
        }
    }

    /** The face itself, or nothing. */
    public static Bitmap face(Context context, String host) {
        try {
            File where = new File(nest(context), slug(host) + ".png");
            return where.exists()
                ? android.graphics.BitmapFactory.decodeFile(where.getPath()) : null;
        } catch (RuntimeException broken) {
            return null;
        }
    }

    /** The face as data, ready to drop straight into a page, or nothing. */
    public static String data(Context context, String host) {
        try {
            File where = new File(nest(context), slug(host) + ".png");
            if (!where.exists()) {
                return "";
            }
            FileInputStream in = new FileInputStream(where);
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int read = in.read(chunk);
            while (read > 0) {
                buffer.write(chunk, 0, read);
                read = in.read(chunk);
            }
            in.close();
            return "data:image/png;base64,"
                + Base64.encodeToString(buffer.toByteArray(), Base64.NO_WRAP);
        } catch (Exception broken) {
            return "";
        }
    }
}
