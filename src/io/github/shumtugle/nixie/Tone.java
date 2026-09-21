package io.github.shumtugle.nixie;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;

/**
 * Colour as roles, not as a palette.
 *
 * Depth comes from neighbouring tones of the same surface rather than from
 * shadows. One accent carries the current thing and nothing else. From
 * Android 12 the accent is taken from the platform, which derives it from the
 * wallpaper; older systems get the fallback below. No library is involved:
 * the system tones are ordinary platform resources.
 */
public final class Tone {

    private static boolean dark;
    private static int accent;

    private Tone() {
    }

    private static int veil = 255;
    private static float hue = 38f;
    private static float rich = 0.58f;
    /** How coloured the ground is: zero is the old near black, one a deep colour. */
    private static float earth;

    /**
     * One ground, one accent, no light mode. Everything else is derived from
     * the same hue: surfaces carry a trace of it at very low saturation, so
     * the whole application drifts with the slider instead of leaving grey
     * furniture around a coloured button.
     */
    public static void read(Context context) {
        dark = true;
        float[] look = Keep.look(context);
        hue = look[0];
        rich = look[1];
        accent = shade(rich, look[2]);
        veil = Math.round(255f * Math.min(100f, Math.max(55f, look[3])) / 100f);
        earth = Keep.ground(context) / 100f;
    }

    private static int shade(float sat, float val) {
        return android.graphics.Color.HSVToColor(new float[] {hue, sat, val});
    }

    private static int veiled(int colour) {
        return (veil << 24) | (colour & 0x00FFFFFF);
    }

    public static boolean night() {
        return dark;
    }

    private static float mix(float from, float to) {
        return from + (to - from) * earth;
    }

    /**
     * The ground. At rest it is near black, carrying the hue: on an unlit
     * screen it is still black. Given colour, it deepens into the accent's
     * own hue but stays dark enough for light words and a lit accent; the
     * containers climb with it, a step lighter each, so depth is still told
     * by tone and not by shadow.
     */
    public static int surface() {
        float sat = mix(Math.min(0.30f, rich * 0.4f), Math.min(0.80f, 0.30f + rich * 0.6f));
        return shade(sat, mix(0.035f, 0.19f));
    }

    public static int container() {
        float sat = mix(Math.min(0.26f, rich * 0.34f), Math.min(0.70f, 0.26f + rich * 0.5f));
        return veiled(shade(sat, mix(0.095f, 0.26f)));
    }

    public static int containerHigh() {
        float sat = mix(Math.min(0.24f, rich * 0.30f), Math.min(0.60f, 0.24f + rich * 0.42f));
        return veiled(shade(sat, mix(0.14f, 0.33f)));
    }

    public static int onSurface() {
        return shade(rich * 0.07f, 0.96f);
    }

    public static int onVariant() {
        return shade(rich * 0.12f, mix(0.66f, 0.80f));
    }

    /** Quiet words; on a coloured ground they need more light to be read at all. */
    public static int faint() {
        return shade(rich * 0.14f, mix(0.42f, 0.64f));
    }

    public static int outline() {
        return (0x26 << 24) | (shade(rich * 0.2f, 0.85f) & 0x00FFFFFF);
    }

    public static int scrim() {
        return (0xB3 << 24) | (shade(rich * 0.3f, 0.02f) & 0x00FFFFFF);
    }

    public static int primary() {
        return accent;
    }

    /** Dark ink on a light accent, light ink on a dark one. */
    public static int onAccent() {
        int red = (accent >> 16) & 0xFF;
        int green = (accent >> 8) & 0xFF;
        int blue = accent & 0xFF;
        int light = (red * 299 + green * 587 + blue * 114) / 1000;
        return light > 140 ? shade(0.9f, 0.09f) : shade(rich * 0.05f, 0.97f);
    }

    /** A lamp of the chosen hue: the light the colour page fills a room with. */
    public static int lit(float weight, float richness) {
        return shade(Math.min(1f, rich * richness), Math.min(1f, weight));
    }

    /** A colour with a given opacity, for the pages the browser draws itself. */
    public static String rgba(int colour, float alpha) {
        return "rgba(" + ((colour >> 16) & 0xFF) + "," + ((colour >> 8) & 0xFF) + ","
            + (colour & 0xFF) + "," + alpha + ")";
    }

    /** For the pages the browser draws itself. */
    public static String hex(int colour) {
        return String.format("#%06X", colour & 0x00FFFFFF);
    }

    /** A container: one tone, one radius, one hairline. */
    public static GradientDrawable box(int fill, float radius, float stroke) {
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setColor(fill);
        shape.setCornerRadius(radius);
        if (stroke > 0f) {
            shape.setStroke(Math.max(1, Math.round(stroke)), outline());
        }
        return shape;
    }

    /** The same box, outlined in a colour of its own. */
    public static GradientDrawable box(int fill, float radius, float stroke, int edge) {
        GradientDrawable made = box(fill, radius, stroke);
        made.setStroke(Math.round(stroke), edge);
        return made;
    }

    /** A sheet rising from the bottom edge keeps its lower corners square. */
    public static GradientDrawable sheet(int fill, float radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setColor(fill);
        shape.setCornerRadii(new float[] {radius, radius, radius, radius, 0f, 0f, 0f, 0f});
        return shape;
    }

    /** The accent thinned for a press: seen, not shouted. */
    public static int wash() {
        return (0x47 << 24) | (accent & 0x00FFFFFF);
    }

    /**
     * Press feedback in the accent, over whatever the control already wears
     * and clipped to its shape. A control that draws itself gets a round
     * mask instead, since every control of ours that draws itself is round.
     */
    public static RippleDrawable touch(Drawable under) {
        GradientDrawable mask = null;
        if (under == null) {
            mask = new GradientDrawable();
            mask.setShape(GradientDrawable.OVAL);
            mask.setColor(0xFFFFFFFF);
        }
        return new RippleDrawable(ColorStateList.valueOf(wash()), under, mask);
    }

    /** The same colour with nothing showing through: for what floats over a page. */
    public static int solid(int colour) {
        return 0xFF000000 | (colour & 0x00FFFFFF);
    }

    /** Press feedback for a control with no fill of its own, in the shape given. */
    public static RippleDrawable touchShape(float radius) {
        GradientDrawable mask = new GradientDrawable();
        mask.setShape(GradientDrawable.RECTANGLE);
        mask.setCornerRadius(radius);
        mask.setColor(0xFFFFFFFF);
        return new RippleDrawable(ColorStateList.valueOf(wash()), null, mask);
    }
}
