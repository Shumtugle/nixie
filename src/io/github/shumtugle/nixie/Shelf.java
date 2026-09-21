package io.github.shumtugle.nixie;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;

/**
 * Shelves the owner builds himself.
 *
 * A shelf is a name and a handful of words. A mark stands on it when any of
 * those words is found in its host, its title, or in the word the page used
 * about itself. Nothing is guessed on the owner's behalf: the words are his,
 * in his language, and one shelf comes ready only so that he sees the thing
 * exists at all.
 */
public final class Shelf {

    private static final String SPLIT = "\t";

    private Shelf() {
    }

    private static SharedPreferences store(Context context) {
        return context.getSharedPreferences("shelves", Context.MODE_PRIVATE);
    }

    /** Name, then the words, one shelf to a line. */
    public static ArrayList<String[]> all(Context context) {
        String blob = store(context).getString("shelves", "");
        if (blob.length() == 0) {
            blob = "news" + SPLIT + "news, article, newsarticle, uutiset";
        }
        ArrayList<String[]> out = new ArrayList<String[]>();
        String[] lines = blob.split("\n");
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().length() == 0) {
                continue;
            }
            int cut = lines[i].indexOf(SPLIT);
            out.add(cut < 0 ? new String[] {lines[i].trim(), ""}
                : new String[] {lines[i].substring(0, cut).trim(),
                    lines[i].substring(cut + 1).trim()});
        }
        return out;
    }

    public static void save(Context context, ArrayList<String[]> shelves) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < shelves.size(); i++) {
            b.append(shelves.get(i)[0]).append(SPLIT).append(shelves.get(i)[1]).append('\n');
        }
        store(context).edit().putString("shelves", b.toString()).apply();
        Carry.soon(context);
    }

    public static void put(Context context, String name, String words) {
        if (name == null || name.trim().length() == 0) {
            return;
        }
        ArrayList<String[]> shelves = all(context);
        for (int i = 0; i < shelves.size(); i++) {
            if (shelves.get(i)[0].equalsIgnoreCase(name.trim())) {
                shelves.set(i, new String[] {name.trim(), words == null ? "" : words.trim()});
                save(context, shelves);
                return;
            }
        }
        shelves.add(new String[] {name.trim(), words == null ? "" : words.trim()});
        save(context, shelves);
    }

    public static void drop(Context context, String name) {
        ArrayList<String[]> shelves = all(context);
        for (int i = 0; i < shelves.size(); i++) {
            if (shelves.get(i)[0].equals(name)) {
                shelves.remove(i);
                break;
            }
        }
        save(context, shelves);
    }

    /** Does this mark belong on that shelf? Only the owner's words decide. */
    public static boolean holds(String words, String url, String title, String said) {
        if (words == null || words.trim().length() == 0) {
            return false;
        }
        String hay = ((url == null ? "" : url) + " " + (title == null ? "" : title)
            + " " + (said == null ? "" : said)).toLowerCase(java.util.Locale.US);
        String[] parts = words.toLowerCase(java.util.Locale.US).split(",");
        for (int i = 0; i < parts.length; i++) {
            String one = parts[i].trim();
            if (one.length() > 1 && hay.indexOf(one) >= 0) {
                return true;
            }
        }
        return false;
    }
}
