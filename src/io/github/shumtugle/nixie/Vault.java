package io.github.shumtugle.nixie;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/**
 * The envelope of a visit: what a site asked of the phone, and what it got.
 *
 * Kept per host, on the device, and never sent anywhere. It answers one plain
 * question a browser has never bothered to answer — what did this place want
 * from me, and did it get it.
 */
public final class Vault {

    private static final int KEEP = 40;

    private Vault() {
    }

    private static SharedPreferences store(Context context) {
        return context.getSharedPreferences("vault", Context.MODE_PRIVATE);
    }

    public static void note(Context context, String host, String what, boolean given) {
        if (host == null || host.length() == 0 || what == null) {
            return;
        }
        String when = new SimpleDateFormat("d MMM HH:mm", Locale.US).format(new Date());
        ArrayList<String> lines = read(context, host);
        lines.add(0, when + "\t" + what + "\t" + (given ? "yes" : "no"));
        while (lines.size() > KEEP) {
            lines.remove(lines.size() - 1);
        }
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            b.append(lines.get(i)).append('\n');
        }
        store(context).edit().putString(host, b.toString()).apply();
    }

    public static ArrayList<String> read(Context context, String host) {
        ArrayList<String> out = new ArrayList<String>();
        if (host == null || host.length() == 0) {
            return out;
        }
        String blob = store(context).getString(host, "");
        String[] lines = blob.split("\n");
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().length() > 0) {
                out.add(lines[i]);
            }
        }
        return out;
    }

    /** Everything every site asked for, forgotten at once. */
    public static void wipe(Context context) {
        store(context).edit().clear().apply();
    }

    public static void forget(Context context, String host) {
        store(context).edit().remove(host).apply();
    }
}
