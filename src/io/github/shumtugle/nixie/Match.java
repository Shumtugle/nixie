package io.github.shumtugle.nixie;

import java.text.Normalizer;
import java.util.Collection;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Words compared the forgiving way: case, the two spellings of one letter,
 * accents and punctuation set aside, and a word taken by its stem, so a
 * topic named in one grammatical case still finds the others.
 */
final class Match {

    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern NOT_WORD = Pattern.compile("[^\\p{L}\\p{N}]+");

    private Match() {
    }

    static String norm(String text) {
        if (text == null) {
            return "";
        }
        String t = text.toLowerCase(Locale.ROOT).replace('\u0451', '\u0435');
        t = MARKS.matcher(Normalizer.normalize(t, Normalizer.Form.NFD)).replaceAll("");
        return NOT_WORD.matcher(t).replaceAll(" ").trim();
    }

    /** The part of a word its other forms share. */
    static String stem(String word) {
        int n = word.length();
        if (n >= 6) {
            return word.substring(0, n - 2);
        }
        if (n == 5) {
            return word.substring(0, n - 1);
        }
        return word;
    }

    /** Several words in a row, each met by its stem. */
    private static boolean phrase(String[] parts, String[] words) {
        for (int i = 0; i + words.length <= parts.length; i++) {
            boolean all = true;
            for (int k = 0; k < words.length && all; k++) {
                String w = words[k];
                all = w.length() <= 3 ? parts[i + k].equals(w) : parts[i + k].startsWith(stem(w));
            }
            if (all) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether any of the words is in the text. Short words must stand whole;
     * longer ones by their stem; several words together as a phrase.
     */
    static boolean any(String text, Collection<String> words) {
        String t = " " + norm(text) + " ";
        if (t.trim().length() == 0) {
            return false;
        }
        String[] parts = t.trim().split(" ");
        for (String raw : words) {
            String w = norm(raw);
            if (w.length() == 0) {
                continue;
            }
            if (w.indexOf(' ') >= 0) {
                if (phrase(parts, w.split(" "))) {
                    return true;
                }
                continue;
            }
            if (w.length() <= 3) {
                if (t.contains(" " + w + " ")) {
                    return true;
                }
                continue;
            }
            String s = stem(w);
            for (String p : parts) {
                if (p.startsWith(s)) {
                    return true;
                }
            }
        }
        return false;
    }
}
