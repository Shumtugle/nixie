package io.github.shumtugle.nixie;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The string table.
 *
 * English lives in the source, keyed by a stable id. Every other tongue lives
 * outside the source, in a module the user writes with a form and can hand to
 * a stranger. A missing key falls back to English silently, so a module is
 * useful from its first line.
 */
public final class Words {

    public static final String[] IDS = {
        "new_tab", "add_bookmark", "share", "copy", "all_text", "look_up", "read", "no_words", "slower", "faster", "find_page", "desktop", "mobile", "text_size", "retry", "home", "lost", "unsafe", "settings",
        "bookmarks", "shelves", "all", "new_shelf", "name", "words", "recent", "search", "clear", "look", "accent", "hue", "richness", "brightness", "solidity", "ground", "sample", "widget", "bench", "bench_what", "calm", "calm_what", "site_what", "look_what", "on", "off", "wait", "source", "as_sent", "site", "asked", "weather", "feels", "wind", "wet", "sun", "uv_low", "uv_mid", "uv_high", "press", "light", "air", "aurora", "place", "find", "standing", "here", "no_pollen", "alder", "birch", "grass", "mugwort", "dry", "raining", "snowing", "rain_in", "snow_in", "maybe", "quiet", "today", "language", "inside", "inside_what", "licenses",
        "untitled", "no_file", "close", "close_all", "log", "none", "save", "export", "import",
        "use_english", "of", "module_name", "search_or_address", "done", "min", "ok", "cancel", "leave_page", "open_new_tab", "open_image", "copy_link", "save_image",
        "media", "media_what", "video", "audio", "stream", "playlist", "player", "on_page", "asked_net", "linked", "described", "fleeting", "no_address", "live", "guarded", "playing", "subtitles", "other_versions", "versions_n", "entries_n", "open", "open_app", "nothing_plays", "no_app", "cert_expired", "cert_elsewhere", "cert_unknown", "cert_early", "cert_refused", "stored", "cookies", "storage", "cache_shared", "forget_site", "forget_sure", "forgotten", "kb", "mb", "print", "camera", "microphone", "files",
        "help", "help_what", "help_bar_h", "help_bar", "help_tabs_h", "help_tabs", "help_page_h", "help_page", "help_menu_h", "help_menu", "help_marks_h", "help_marks", "help_look_h", "help_look", "help_weather_h", "help_weather", "help_bench_h", "help_bench", "help_lang_h", "help_lang", "help_log_h", "help_log",
        "downloads", "downloads_what", "pictures", "music", "documents", "other_files", "delete", "delete_sure", "running", "queued", "failed", "no_downloads", "help_files_h", "help_files", "unreadable",
        "jar_what", "as_usual", "kept_site", "out_site", "usual_what", "kept_what", "out_what", "wipe_exit", "wipe_what", "kept_list", "out_list",
        "session_site", "session_what", "session_list", "every_site", "wipe_never",
        "veiled", "veiled_tab", "open_veiled", "to_home",
        "home_pages", "home_what", "page_address", "add_page", "first_page", "make_first", "help_home_h", "help_home", "others_cookies", "others_out", "others_in", "others_what",
        "site_cookies", "cookie_tap", "no_cookies",
        "translate_page", "own_words", "no_translator", "translation", "translator_here", "translator_none", "proving_what", "remove_bookmark", "last_fall", "take_language",
        "carry", "carry_what", "carry_save", "carry_load", "carry_note", "carry_take", "carry_bad", "carry_auto", "tabs", "unfilled",
        "news", "news_what", "feeds", "feeds_n", "my_feeds", "catalogue", "add_feed", "feed_address", "site_feed", "no_feed", "add_all", "drop_all", "refresh", "updated", "no_feeds", "no_news", "search_news", "hide_topics", "topic_politics", "topic_conflicts", "topic_health", "topic_violence", "topic_tabloid", "topic_crypto", "topic_celebrities", "topic_sports", "topic_ai", "topic_climate", "topic_misconduct", "help_news_h", "help_news",
        "full_screen", "full_what",
        "at_night", "night_by_site", "night_by_us", "night_what", "reset", "reset_sure", "reset_what", "geomagnetic", "sky_sources", "carry_send", "help_carry_h", "help_carry",
        "sunday", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december", "date_form",
    };

    private static final String[] EN = {
        "new tab", "add bookmark", "share", "copy", "select all", "look it up", "read aloud", "nothing to read here", "slower", "faster", "find on page", "desktop version", "mobile version", "text size", "try again", "home", "cannot reach it", "not a safe connection", "settings",
        "bookmarks", "shelves", "all", "new shelf", "name", "words", "recent", "search", "clear", "look", "the accent", "hue", "richness", "brightness", "how solid the bar is", "the ground", "the quick brown fox jumps over the lazy dog", "widget", "the bench", "for taking a page apart", "pages without hooks", "no autoplay and no bars that follow you", "what it keeps and what it asked for", "colour and size", "on", "off", "one moment", "source", "as the server sent it", "this site", "asked for", "weather", "feels", "wind", "wet", "sunburn", "easy", "take care", "hide", "pressure", "light", "air", "aurora", "place", "find", "where I stand", "here", "nothing in the air today", "alder", "birch", "grass", "mugwort", "dry", "raining", "snowing", "rain in", "snow in", "maybe", "quiet", "today", "language", "inside", "what it is made of and what it did", "licences",
        "untitled", "this one cannot be saved", "close", "close all", "log", "none yet", "save", "export", "import",
        "use english", "of", "module name", "search or address", "done", "min", "ok", "cancel", "leave this page?", "open in a new tab", "open image", "copy address", "save image",
        "media", "video, sound and lists on this page", "video", "audio", "stream", "playlist", "player", "on the page", "asked for by the page", "linked from the page", "named in the page description", "its address lives only in this tab", "a live connection with no address", "live", "protected", "playing", "subtitles", "other versions", "versions:", "entries:", "open", "open in an app", "nothing to play here", "no application opens this",
        "its certificate has expired", "its certificate belongs to another site", "its certificate is signed by someone unknown", "its certificate is not valid yet", "its certificate was refused",
        "what it keeps here", "cookies", "storage", "the page cache is shared by every site and is not cleared here", "forget this site", "press again to forget", "the site is forgotten", "KB", "MB", "print", "camera", "microphone", "files",
        "help",
        "how it all works",
        "the bar",
        "The field takes an address or words to look up. While you type, the round button sends them; otherwise it opens the menu. On a screen of ours it takes you back, and so does the system back. The small arrow beside it walks back through the page's history. A long press on the browser's icon on the home screen opens the news, the weather, the bookmarks or the tabs straight away.",
        "tabs",
        "The number at the left of the bar is how many tabs are open. Tap it to see them; tap a tab to go there, tap its cross or hold it to close it. A link opened in a new tab loads behind the one you are reading. After a restart the tabs come back with their history, so back still goes back. A private tab, from the menu, is left out of all that: what it reads is not written down, cookies from other sites are never taken in it, and when it closes the cookies and stored data of the sites it spoke to go with it — unless another tab still has them open, or you keep them on purpose.",
        "on a page",
        "Pull the page down from the very top to load it again. Hold a link or a picture to open it in a new tab or in a private one, copy its address, share it or save the picture. Hold words to pick them: the bar above them copies, looks up, finds on the page and shares, and a link keeps its own actions there. A question from a site comes up from below and always names the site. A saved file goes to the phone's folder for its kind — pictures, music, films, documents, everything else to downloads — into a folder named after the browser.",
        "the menu",
        "New tab and private tab, add or remove a bookmark, read aloud with its own speed, find on page, the desktop version of the page, share, put the site on the home screen — its own mark, opening straight into a tab — print — keeping the page as a document is one of the printers — translate the page, when a translator is installed, and settings.",
        "bookmarks and shelves",
        "A shelf is a name and a few words separated by commas. A bookmark stands on every shelf whose words appear in its address, its title or the page's own description; the chips above the list switch shelves. Recent keeps the last pages you opened.",
        "look",
        "The accent with its hue, richness and brightness, how solid the bar is, the size of the text, day or night for the pages and, at night, whether a site shows its own dark face or its light one darkened by the engine, whether the browser takes the whole screen, and how much of the wallpaper shows through the home screen widget.",
        "weather",
        "The card at the top of the settings opens the weather: the moment on one card, then the hours, then the days. A capsule turns to the accent only when its number asks something of you. No town is shipped with the browser: the first time, it asks the phone where it stands, and the place can be chosen by name at any time.",
        "the bench",
        "This site shows what the site keeps on the phone and what it asked for, and forgets it with two presses. Media lists what plays on the page and hands it to a player. Calm pages stop video that starts by itself and pin bars that follow you back into the page. Cookies gives each site a state of its own — kept whatever happens, forgotten when the browser closes, or never taken at all — and can wipe every other site's cookies at closing; cookies meant for other sites are refused there by default, which is what stops one shelf you looked at from following you across the web. The same page opens the jar of the site in front: every cookie it can be sent, by name, value and domain, to search, copy whole or take out one by one. Translation says whether a translator is installed and can prove the taking apart of a page without one. All of it is off until you switch it on, and one press at the foot of the bench puts all of it back as it was.",
        "language",
        "The browser speaks English; every other language is a module. Open a module file from any page and the browser offers to take it; or fill in the words right here, or export the module, fill it in any text editor and import it back. A word left empty stays English.",
        "when something goes wrong",
        "Inside keeps the log of what the browser has been doing, and the licences. If the browser ever fell, the last fall is kept there too, with what led to it, until you clear it. Copy the log or save it, and send it along with a few words about what happened.",
        "downloads",
        "what the browser has fetched",
        "pictures",
        "music",
        "documents",
        "everything else",
        "delete",
        "press again to delete",
        "downloading",
        "waiting",
        "did not arrive",
        "nothing downloaded yet",
        "downloads",
        "Downloads, in the settings, lists everything the browser has fetched, by kind. A file still coming shows how far it has got and can be stopped; one that failed can be tried again; a finished one opens — a PDF page under page, markdown, text and word processor files as a page to read, all right here, anything else in the application the phone offers — goes to someone, or is deleted after a second press. A link to such a document is fetched and opened here at once, and so is a file handed over by another application — the file manager, the mail, a chat.",
        "this document cannot be read here",
        "what stays and what goes",
        "as usual",
        "keep",
        "keep out",
        "its cookies follow the choice below",
        "its cookies survive every wipe, and so do those of its subdomains",
        "its cookies are wiped after each of its pages, so it never remembers you",
        "wipe at closing",
        "cookies and stored data of every site not kept are wiped when the browser is closed, and again at the next start before any page is shown; the history of pages read is not touched by any of this",
        "kept",
        "kept out",
        "forget at closing",
        "its cookies and what it stored go when the browser closes, even if nothing else is wiped: next time the site meets you as a stranger and asks its questions again",
        "forgotten at closing",
        "every other site",
        "keep at closing",
        "private",
        "private tab",
        "open in a private tab",
        "put on the home screen",
        "home pages",
        "what a start opens, the first of them where a new tab goes",
        "address of a page",
        "add this page",
        "first",
        "make it first",
        "home pages",
        "Home pages, in the settings, are what a start opens when there is nothing to bring back: one page, or several at once, each in its own tab. The first of them is also where a new tab goes; any other becomes the first in one press. The page in front can be added as it is.",
        "cookies for other sites",
        "keep out",
        "as the page asks",
        "a page hands cookies to whoever it borrowed a picture or a button from, and one shelf you looked at once follows you across the web for weeks; kept out by default",
        "what this site keeps here",
        "a press copies the whole value; the cross takes the cookie out",
        "nothing from this site is in the jar",
        "translate the page",
        "the page in its own words",
        "the translator did not answer",
        "translation",
        "a translator is installed; the page menu can hand it the words of a page",
        "no translator is installed, and the browser does not translate by itself",
        "proving mode marks every line instead of translating it, to see how a page comes apart and goes back together",
        "remove bookmark", "the last fall", "use this language?",
        "carry over",
        "settings, language and bookmarks in one file",
        "save a copy",
        "load a copy",
        "the file is not encrypted, only unreadable at a glance; there are no passwords, history, cookies or open tabs in it",
        "take this copy?",
        "this is not a copy of this browser",
        "the bookmarks also copy themselves after every change, the last five versions, into",
        "tabs",
        "empty ones",
        "news",
        "your own feeds, read on the phone",
        "feeds",
        "feeds:",
        "my feeds",
        "catalogue",
        "add",
        "address of a site or a feed",
        "this site's feed",
        "no feed was found there",
        "add all",
        "remove all",
        "read again",
        "read at",
        "no feeds yet: choose some in the catalogue, or add any site by its address",
        "nothing in the last three days",
        "search the news",
        "hide topics",
        "politics",
        "conflicts",
        "health",
        "violence",
        "gossip",
        "crypto",
        "celebrities",
        "sports",
        "artificial intelligence",
        "climate",
        "sexual misconduct",
        "news",
        "News, in the settings and on the icon, reads the feeds you chose, on the phone, newest first and three days back; a tap opens the article in the tab. Choose feeds from the catalogue by subject or place, or add any site by its address or the site in front. The search forgives typos, grammatical endings, the wrong keyboard layout and Latin for Cyrillic. Topics you hide are taken out before you see them. Your feeds are kept and copied like the bookmarks.",
        "the whole screen",
        "on, the phone's clock and gestures are hidden and come back on a swipe; off, they keep their place",
        "at night",
        "the site's own dark",
        "darken it ourselves",
        "a site that has a dark face of its own shows it, and words too dark to read on it are lifted until they can be; when the whole face is that badly made, ask for the light one instead and let the engine darken it evenly",
        "reset",
        "press again to reset",
        "both switches off, the cookie lists emptied, and the record of what sites asked for forgotten",
        "geomagnetic activity",
        "Weather and air from Open-Meteo, CC BY 4.0. The geomagnetic index from NOAA SWPC, public domain.",
        "send",
        "carrying over",
        "Carry over, in the settings, saves the settings, the language and the bookmarks with their shelves as one file, to keep or to send straight from here by mail or chat. On another phone, load it there: the browser says what is in the copy and takes it when you agree. The open tabs stay as they are. The bookmarks also copy themselves after every change, keeping the last five versions in a folder of the browser that stays even if the browser is removed; the settings are copied only by hand, so trying a colour costs nothing.",



        "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December", "{w}, {d} {m}",
    };

    private static final Map<String, String> TABLE = new LinkedHashMap<String, String>();
    private static final Map<String, String> MINE = new LinkedHashMap<String, String>();
    private static String moduleName = "";

    static {
        for (int i = 0; i < IDS.length; i++) {
            TABLE.put(IDS[i], EN[i]);
        }
    }

    private Words() {
    }

    public static String en(String id) {
        String s = TABLE.get(id);
        return s == null ? id : s;
    }

    /**
     * A word kept in English on the phone, shown in the reader's language.
     * Records written earlier hold the English word itself; it is matched
     * back to its key here, and left as it is if nothing matches.
     */
    public static String again(String english) {
        for (int i = 0; i < IDS.length; i++) {
            if (EN[i].equals(english)) {
                return s(IDS[i]);
            }
        }
        return english;
    }

    /** The word as the user should see it: their module first, English behind it. */
    public static String s(String id) {
        String s = MINE.get(id);
        if (s != null && s.length() > 0) {
            return s;
        }
        return en(id);
    }

    public static String mine(String id) {
        String s = MINE.get(id);
        return s == null ? "" : s;
    }

    public static void put(String id, String value) {
        if (value == null || value.trim().length() == 0) {
            MINE.remove(id);
        } else {
            MINE.put(id, value.trim());
        }
    }

    public static String name() {
        return moduleName;
    }

    public static void name(String value) {
        moduleName = value == null ? "" : value.trim();
    }

    public static boolean active() {
        return MINE.size() > 0;
    }

    public static int filled() {
        return MINE.size();
    }

    public static int total() {
        return IDS.length;
    }

    public static void forget() {
        MINE.clear();
        moduleName = "";
    }

    // ---------------------------------------------------------------- storage

    public static void load(Context context) {
        SharedPreferences p = context.getSharedPreferences("words", Context.MODE_PRIVATE);
        moduleName = p.getString("!name", "");
        MINE.clear();
        for (int i = 0; i < IDS.length; i++) {
            String v = p.getString(IDS[i], "");
            if (v.length() > 0) {
                MINE.put(IDS[i], v);
            }
        }
    }

    public static void save(Context context) {
        SharedPreferences.Editor e =
            context.getSharedPreferences("words", Context.MODE_PRIVATE).edit();
        e.clear();
        e.putString("!name", moduleName);
        for (Map.Entry<String, String> entry : MINE.entrySet()) {
            e.putString(entry.getKey(), entry.getValue());
        }
        e.apply();
    }

    // ----------------------------------------------------------------- module

    /**
     * A module is plain text, and it carries every line whether filled or not:
     * the English above as a comment, the key and your word below. Written out
     * whole, it can be finished in any editor by someone who has never seen
     * the application, and brought back in.
     */
    public static String write() {
        StringBuilder b = new StringBuilder();
        b.append("# a language for this browser\n");
        b.append("# fill the empty lines and load the file back\n\n");
        b.append("module ").append(moduleName.length() > 0 ? moduleName : "untitled")
            .append("\n\n");
        for (int i = 0; i < IDS.length; i++) {
            String mine = MINE.get(IDS[i]);
            b.append("# ").append(en(IDS[i])).append('\n');
            b.append(IDS[i]).append('\t').append(mine == null ? "" : mine).append("\n\n");
        }
        return b.toString();
    }

    public static void read(String text) {
        if (text == null) {
            return;
        }
        MINE.clear();
        String[] lines = text.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.length() == 0 || line.charAt(0) == '#') {
                continue;
            }
            int cut = line.indexOf('\t');
            if (cut < 0) {
                cut = line.indexOf(' ');
            }
            if (cut <= 0) {
                continue;
            }
            String key = line.substring(0, cut).trim();
            String value = line.substring(cut + 1).trim();
            /* The word for the module is asked for under its own key: "name"
               is also a string of the interface, and one line cannot mean two
               things at once. */
            if (key.equals("module")) {
                moduleName = value;
            } else if (TABLE.containsKey(key) && value.length() > 0) {
                MINE.put(key, value);
            }
        }
    }
}
