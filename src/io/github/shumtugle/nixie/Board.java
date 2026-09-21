package io.github.shumtugle.nixie;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.provider.AlarmClock;
import android.provider.CalendarContract;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.widget.RemoteViews;

import java.util.HashMap;
import java.util.Map;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * The same head that sits on the settings page, put on the home screen.
 *
 * It says the time, the day, the sky and the charge, and it carries the field:
 * touching it opens the browser with the keyboard already up, which is the one
 * thing a browser widget is actually for.
 */
public final class Board extends AppWidgetProvider {

    public static final String TYPE = "io.github.shumtugle.nixie.TYPE";
    public static final String SKY = "io.github.shumtugle.nixie.SKY";

    /** Push a fresh face to every placed widget: colours, charge, sky. */
    public static void wake(Context context) {
        try {
            AppWidgetManager boards = AppWidgetManager.getInstance(context);
            int[] ids = boards.getAppWidgetIds(new ComponentName(context, Board.class));
            if (ids != null && ids.length > 0) {
                new Board().paint(context, boards, ids);
            }
        } catch (Exception broken) {
            // no widget on the home screen, nothing to tell
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager boards, int[] ids) {
        paint(context, boards, ids);
        String[] here = Keep.here(context);
        Sky.place(here[0]);
        Sky.ask(asset(context, "weather.txt").replace("%lat", here[1])
            .replace("%lon", here[2]), new Runnable() {
            public void run() {
                AppWidgetManager again = AppWidgetManager.getInstance(context);
                paint(context, again, again.getAppWidgetIds(
                    new ComponentName(context, Board.class)));
            }
        });
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager boards,
                                          int id, Bundle sizes) {
        super.onAppWidgetOptionsChanged(context, boards, id, sizes);
        paint(context, boards, new int[] {id});
    }

    /**
     * The same parts, arranged four ways. From Android 12 the launcher is
     * handed all four and picks as you drag the handle; older systems are told
     * which one to use when the cell size changes.
     */
    void paint(Context context, AppWidgetManager boards, int[] ids) {
        Tone.read(context);
        /* The widget is drawn by a process that may have just been started
           for that alone: the reader's language lives in the settings, not
           in whatever the browser happened to load before it was killed. */
        Words.load(context);
        for (int i = 0; i < ids.length; i++) {
            if (Build.VERSION.SDK_INT >= 31) {
                Map<SizeF, RemoteViews> ways = new HashMap<SizeF, RemoteViews>();
                ways.put(new SizeF(90f, 90f),
                    dress(context, R.layout.board_tiny, 160, 160));
                ways.put(new SizeF(170f, 48f),
                    dress(context, R.layout.board_wide, 330, 80));
                ways.put(new SizeF(200f, 108f),
                    dress(context, R.layout.board, 330, 130));
                ways.put(new SizeF(200f, 180f),
                    dress(context, R.layout.board_tall, 330, 200));
                boards.updateAppWidget(ids[i], new RemoteViews(ways));
                continue;
            }
            Bundle sizes = boards.getAppWidgetOptions(ids[i]);
            int wide = sizes == null ? 250
                : sizes.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250);
            int high = sizes == null ? 120
                : sizes.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 120);
            boards.updateAppWidget(ids[i], dress(context, shape(wide, high), wide, high));
        }
    }

    private int shape(int wide, int high) {
        if (high < 108) {
            return wide < 170 ? R.layout.board_tiny : R.layout.board_wide;
        }
        if (wide < 170) {
            return R.layout.board_tiny;
        }
        if (high >= 180) {
            return R.layout.board_tall;
        }
        return R.layout.board;
    }

    /**
     * The light of the colour page, baked into a picture. A widget lives in
     * another process and cannot animate anything, so the room is painted once
     * at the size of the cell and handed over as it is.
     */
    private Bitmap room(Context context, int wide, int high) {
        float density = context.getResources().getDisplayMetrics().density;
        int across = Math.max(120, Math.min(1200, Math.round(wide * density)));
        int down = Math.max(80, Math.min(800, Math.round(high * density)));
        Bitmap sheet = Bitmap.createBitmap(across, down, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(sheet);

        /* The lamps are bright right up to the corners, and a picture is a
           rectangle: left alone, their light falls on the wallpaper past the
           rounded ends. From Android 12 the layout cuts the light by the very
           outline the ground is drawn with, exactly. A second, different cut
           here would leave a dark sliver between the two, widest in the
           corners, so the picture is cut only where the layout cannot, and
           then to the ground's own radius. */
        if (android.os.Build.VERSION.SDK_INT < 31) {
            float round = Math.min(30f * density, Math.min(across, down) / 2f);
            android.graphics.Path outline = new android.graphics.Path();
            outline.addRoundRect(new android.graphics.RectF(0f, 0f, across, down),
                round, round, android.graphics.Path.Direction.CW);
            canvas.clipPath(outline);
        }

        /* Centre, radius as a share of the width, and how bright the lamp is. */
        float[][] lamps = {
            {0.24f, 0.10f, 0.62f, 0.52f, 0.95f},
            {0.76f, 0.04f, 0.54f, 0.42f, 0.80f},
            {0.48f, 0.74f, 0.66f, 0.34f, 0.70f}
        };
        for (int i = 0; i < lamps.length; i++) {
            float cx = across * lamps[i][0];
            float cy = down * lamps[i][1];
            float span = Math.max(across, down) * lamps[i][2];
            int light = Tone.lit(lamps[i][3], lamps[i][4]);
            Paint lamp = new Paint(Paint.ANTI_ALIAS_FLAG);
            lamp.setShader(new RadialGradient(cx, cy, span,
                new int[] {(0x9E << 24) | (light & 0x00FFFFFF),
                    (0x44 << 24) | (light & 0x00FFFFFF), light & 0x00FFFFFF},
                new float[] {0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, span, lamp);
        }
        return sheet;
    }

    private RemoteViews dress(Context context, int plan, int wide, int high) {
        {
            RemoteViews face = new RemoteViews(context.getPackageName(), plan);

            face.setTextColor(R.id.board_clock, Tone.onSurface());
            face.setTextColor(R.id.board_day, Tone.faint());
            face.setTextColor(R.id.board_warm, Tone.primary());
            face.setTextColor(R.id.board_charge, Tone.faint());

            int degrees = Sky.degrees();
            face.setTextViewText(R.id.board_warm,
                degrees == Sky.MISSING ? "" : degrees + "\u00B0");
            face.setImageViewResource(R.id.board_sky, drawn(Sky.sky()));
            face.setInt(R.id.board_sky, "setColorFilter", Tone.primary());

            int charge = Sky.charge(context);
            face.setTextViewText(R.id.board_day, Sky.today());
            face.setTextViewText(R.id.board_charge, charge < 0 ? "" : charge + "%");
            int solid = Math.round(255f * Keep.board(context) / 100f);
            face.setInt(R.id.board_skin, "setColorFilter", Tone.surface());
            face.setInt(R.id.board_skin, "setImageAlpha", solid);
            face.setImageViewBitmap(R.id.board_lamp, room(context, wide, high));
            face.setInt(R.id.board_lamp, "setImageAlpha", solid);
            face.setInt(R.id.board_orb, "setColorFilter", Tone.primary());
            face.setInt(R.id.board_glass, "setColorFilter", Tone.onAccent());

            face.setOnClickPendingIntent(R.id.board_go, typing(context));
            face.setOnClickPendingIntent(R.id.board_clock, out(context, 3,
                new Intent(AlarmClock.ACTION_SHOW_ALARMS)));
            face.setOnClickPendingIntent(R.id.board_day, out(context, 4,
                new Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI
                    .buildUpon().appendPath("time").build())));
            face.setOnClickPendingIntent(R.id.board_charge, out(context, 5,
                new Intent(Intent.ACTION_POWER_USAGE_SUMMARY)));
            face.setOnClickPendingIntent(R.id.board_warm, inside(context, 6, SKY));
            face.setOnClickPendingIntent(R.id.board_sky, inside(context, 7, SKY));

            return face;
        }
    }

    /** A widget cannot draw, so the sky arrives as one of six ready marks. */
    private int drawn(int sky) {
        switch (sky) {
            case 0:
                return R.drawable.sky_clear;
            case 2:
                return R.drawable.sky_fog;
            case 3:
                return R.drawable.sky_rain;
            case 4:
                return R.drawable.sky_snow;
            case 5:
                return R.drawable.sky_storm;
            default:
                return R.drawable.sky_cloud;
        }
    }

    /** Each thing leads where it belongs: the clock to the clock, the day to the calendar. */
    private PendingIntent out(Context context, int mark, Intent way) {
        way.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(context, mark, way,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** The sky opens our own page: we asked the question, we have the answer. */
    private PendingIntent inside(Context context, int mark, String what) {
        Intent way = new Intent(context, Main.class);
        way.setAction(what);
        way.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(context, mark, way,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private PendingIntent typing(Context context) {
        Intent way = new Intent(context, Main.class);
        way.setAction(TYPE);
        way.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(context, 1, way,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private String asset(Context context, String name) {
        try {
            InputStream in = context.getAssets().open(name);
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[2048];
            int read = in.read(chunk);
            while (read > 0) {
                buffer.write(chunk, 0, read);
                read = in.read(chunk);
            }
            in.close();
            return new String(buffer.toByteArray(), "UTF-8").trim();
        } catch (Exception broken) {
            return "";
        }
    }
}
