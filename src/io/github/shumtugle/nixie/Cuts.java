package io.github.shumtugle.nixie;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;

import java.util.ArrayList;

/**
 * The places a long press on the browser's icon offers: the news, the
 * weather, bookmarks, tabs and what was read lately. Their names come from the
 * language in use, so they are written by the browser itself, and written
 * again only when those names change.
 */
final class Cuts {

    static final String MARKS = "io.github.shumtugle.nixie.MARKS";
    static final String TABS = "io.github.shumtugle.nixie.TABS";
    static final String TRAIL = "io.github.shumtugle.nixie.TRAIL";
    static final String NEWS = "io.github.shumtugle.nixie.NEWS";

    private Cuts() {
    }

    static void put(Context context) {
        ShortcutManager keeper = context.getSystemService(ShortcutManager.class);
        if (keeper == null) {
            return;
        }
        String[][] plan = {
            {"news", NEWS, Words.s("news")},
            {"sky", Board.SKY, Words.s("weather")},
            {"marks", MARKS, Words.s("bookmarks")},
            {"tabs", TABS, Words.s("tabs")}
        };
        /* Four: launchers show four, and a fifth would only be the one that
           never appears. What was read lately keeps its door in the settings. */
        int[] icons = {R.drawable.short_news, R.drawable.short_sky, R.drawable.short_marks,
            R.drawable.short_tabs};
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < plan.length; i++) {
            names.append(plan[i][2]).append('\n');
        }
        android.content.SharedPreferences store =
            context.getSharedPreferences("keep", Context.MODE_PRIVATE);
        if (names.toString().equals(store.getString("cuts", ""))
                && !keeper.getDynamicShortcuts().isEmpty()) {
            return;
        }
        ArrayList<ShortcutInfo> made = new ArrayList<ShortcutInfo>();
        int room = Math.max(1, keeper.getMaxShortcutCountPerActivity());
        for (int i = 0; i < plan.length && i < room; i++) {
            Intent go = new Intent(context, Hop.class);
            go.setAction(plan[i][1]);
            made.add(new ShortcutInfo.Builder(context, plan[i][0])
                .setShortLabel(plan[i][2])
                .setLongLabel(plan[i][2])
                .setIcon(Icon.createWithResource(context, icons[i]))
                .setIntent(go)
                .setRank(i)
                .build());
        }
        try {
            keeper.setDynamicShortcuts(made);
            store.edit().putString("cuts", names.toString()).apply();
            Trace.note("shortcuts written");
        } catch (RuntimeException broken) {
            Trace.note("shortcuts not written " + broken.getClass().getSimpleName());
        }
    }
}
