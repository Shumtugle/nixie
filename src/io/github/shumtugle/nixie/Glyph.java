package io.github.shumtugle.nixie;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * The marks the native strips wear, drawn rather than imported.
 *
 * Each one is built on the same square of twenty four units with the same two
 * unit stroke, so they carry equal optical weight side by side. Where shapes
 * overlap the upper one is knocked out of the lower with the disc colour
 * instead of being drawn across it: crossed strokes read as a mistake.
 */
public final class Glyph extends View {

    public static final int MARK = 0;
    public static final int RELOAD = 1;
    public static final int SETTINGS = 2;
    public static final int BACK = 3;
    public static final int UP = 4;
    public static final int DOWN = 5;
    public static final int DESK = 6;
    public static final int VOICE = 7;
    public static final int HOLD = 8;
    public static final int NEW_TAB = 9;

    private final Paint disc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cut = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint solid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float size;
    private final float unit;
    private int kind;

    public Glyph(Context context, int which, float sizePx, int fill, int line, int ink) {
        super(context);
        kind = which;
        size = sizePx;
        unit = sizePx * 0.46f / 24f;

        disc.setColor(fill);
        cut.setColor(fill);
        cut.setStyle(Paint.Style.FILL);

        edge.setColor(line);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(Math.max(1f, sizePx * 0.012f));

        pen.setColor(ink);
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(unit * 2f);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);

        solid.setColor(ink);
        solid.setStyle(Paint.Style.FILL);
    }

    /** New colours for the same mark, when the accent changes under it. */
    public void tint(int fill, int line, int ink) {
        disc.setColor(fill);
        cut.setColor(fill);
        edge.setColor(line);
        pen.setColor(ink);
        solid.setColor(ink);
        invalidate();
    }

    /** The same circle can change what is drawn inside it. */
    public void kind(int what) {
        if (kind != what) {
            kind = what;
            invalidate();
        }
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(Math.round(size), Math.round(size));
    }

    /** Grid units, counted from the centre of the disc. */
    private float at(float units) {
        return size / 2f + unit * units;
    }

    private RectF box(float left, float top, float right, float bottom) {
        return new RectF(at(left), at(top), at(right), at(bottom));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float middle = size / 2f;
        canvas.drawCircle(middle, middle, middle, disc);
        canvas.drawCircle(middle, middle, middle - edge.getStrokeWidth(), edge);

        float round = unit * 2.5f;
        switch (kind) {
            case NEW_TAB:
                canvas.drawLine(at(-7.5f), at(0f), at(7.5f), at(0f), pen);
                canvas.drawLine(at(0f), at(-7.5f), at(0f), at(7.5f), pen);
                break;

            case MARK: {
                Path flag = new Path();
                flag.moveTo(at(-6f), at(-8f));
                flag.lineTo(at(6f), at(-8f));
                flag.lineTo(at(6f), at(8f));
                flag.lineTo(at(0f), at(2.5f));
                flag.lineTo(at(-6f), at(8f));
                flag.close();
                canvas.drawPath(flag, pen);
                break;
            }

            case RELOAD: {
                float ring = 7.5f;
                float start = -55f;
                canvas.drawArc(box(-ring, -ring, ring, ring), start, 285f, false, pen);
                double turn = Math.toRadians(start);
                float tipX = (float) (ring * Math.cos(turn));
                float tipY = (float) (ring * Math.sin(turn));
                float alongX = (float) -Math.sin(turn);
                float alongY = (float) Math.cos(turn);
                float acrossX = -alongY;
                float acrossY = alongX;
                Path head = new Path();
                head.moveTo(at(tipX + alongX * 3.6f), at(tipY + alongY * 3.6f));
                head.lineTo(at(tipX + acrossX * 2.5f), at(tipY + acrossY * 2.5f));
                head.lineTo(at(tipX - acrossX * 2.5f), at(tipY - acrossY * 2.5f));
                head.close();
                canvas.drawPath(head, solid);
                break;
            }

            case UP:
                canvas.drawLine(at(-6f), at(3f), at(0f), at(-3.5f), pen);
                canvas.drawLine(at(0f), at(-3.5f), at(6f), at(3f), pen);
                break;

            case DOWN:
                canvas.drawLine(at(-6f), at(-3.5f), at(0f), at(3f), pen);
                canvas.drawLine(at(0f), at(3f), at(6f), at(-3.5f), pen);
                break;

            case DESK:
                canvas.drawRoundRect(box(-9f, -7f, 9f, 5f), unit * 1.6f, unit * 1.6f, pen);
                canvas.drawLine(at(-4.5f), at(9f), at(4.5f), at(9f), pen);
                canvas.drawLine(at(0f), at(5f), at(0f), at(9f), pen);
                break;

            case VOICE: {
                /* A mouth, and the sound leaving it. */
                canvas.drawLine(at(-8f), at(-3.5f), at(-8f), at(3.5f), pen);
                canvas.drawLine(at(-4.5f), at(-7f), at(-4.5f), at(7f), pen);
                canvas.drawLine(at(-1f), at(-4.5f), at(-1f), at(4.5f), pen);
                android.graphics.RectF near = new android.graphics.RectF(
                    at(0f), at(-6f), at(8f), at(6f));
                canvas.drawArc(near, -52f, 104f, false, pen);
                android.graphics.RectF far = new android.graphics.RectF(
                    at(2f), at(-10f), at(14f), at(10f));
                canvas.drawArc(far, -46f, 92f, false, pen);
                break;
            }

            case HOLD:
                canvas.drawLine(at(-3.5f), at(-7f), at(-3.5f), at(7f), pen);
                canvas.drawLine(at(3.5f), at(-7f), at(3.5f), at(7f), pen);
                break;

            case BACK:
                canvas.drawLine(at(3.5f), at(-7f), at(-3.5f), at(0f), pen);
                canvas.drawLine(at(-3.5f), at(0f), at(3.5f), at(7f), pen);
                break;

            default: {
                float knob = 2.4f;
                float[] rows = {-6.5f, 0f, 6.5f};
                float[] stops = {3.5f, -3f, 2f};
                for (int i = 0; i < rows.length; i++) {
                    canvas.drawLine(at(-8f), at(rows[i]), at(8f), at(rows[i]), pen);
                    canvas.drawCircle(at(stops[i]), at(rows[i]), unit * knob, cut);
                    canvas.drawCircle(at(stops[i]), at(rows[i]), unit * knob, pen);
                }
                break;
            }
        }
    }
}
