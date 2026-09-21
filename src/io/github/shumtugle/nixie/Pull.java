package io.github.shumtugle.nixie;

import android.content.Context;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;

/**
 * Reload, as a gesture rather than a button.
 *
 * The page itself does not move — only the mark, which arrives from above the
 * edge, turns with the pull and spins once when it is let go past the point of
 * no return. It is the same mark that used to sit in the row, which is the
 * point: the control did not disappear, it moved into the hand.
 */
public final class Pull extends FrameLayout {

    public interface Ready {
        boolean top();

        void again();
    }

    private final Glyph mark;
    private final Ready ready;
    private final float slop;
    private final float trigger;
    private final float limit;
    private final float size;

    private float began;
    private float shift;
    private boolean dragging;
    private boolean busy;

    public Pull(Context context, Glyph indicator, float markSize, float density, Ready listener) {
        super(context);
        mark = indicator;
        ready = listener;
        size = markSize;
        slop = ViewConfiguration.get(context).getScaledTouchSlop();
        trigger = density * 72f;
        limit = density * 108f;

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
            Math.round(markSize), Math.round(markSize), android.view.Gravity.TOP
                | android.view.Gravity.CENTER_HORIZONTAL);
        addView(mark, params);
        mark.setTranslationY(-markSize);
        mark.setAlpha(0f);
    }

    private boolean free() {
        return !busy && ready != null && ready.top();
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        int what = event.getActionMasked();
        if (what == MotionEvent.ACTION_DOWN) {
            began = event.getY();
            dragging = false;
            return false;
        }
        if (what == MotionEvent.ACTION_MOVE && free()) {
            float moved = event.getY() - began;
            if (moved > slop * 2f) {
                dragging = true;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int what = event.getActionMasked();
        if (what == MotionEvent.ACTION_MOVE && dragging) {
            float moved = event.getY() - began;
            shift = moved * 0.48f;
            if (shift > limit) {
                shift = limit;
            }
            if (shift < 0f) {
                shift = 0f;
            }
            mark.setTranslationY(-size + shift);
            mark.setAlpha(Math.min(1f, shift / trigger));
            mark.setRotation(shift * 2.4f);
            mark.setScaleX(0.7f + 0.3f * Math.min(1f, shift / trigger));
            mark.setScaleY(mark.getScaleX());
            return true;
        }
        if (what == MotionEvent.ACTION_UP || what == MotionEvent.ACTION_CANCEL) {
            boolean enough = dragging && shift >= trigger;
            dragging = false;
            shift = 0f;
            if (enough) {
                spin();
            } else {
                home();
            }
            return true;
        }
        return dragging;
    }

    /** One full turn, then out of the way; the thread below shows the rest. */
    private void spin() {
        busy = true;
        mark.animate().rotationBy(360f).setDuration(520)
            .setInterpolator(new DecelerateInterpolator(1.4f)).start();
        mark.animate().alpha(0f).translationY(-size).setStartDelay(260).setDuration(260).start();
        postDelayed(new Runnable() {
            public void run() {
                busy = false;
                mark.setRotation(0f);
            }
        }, 560);
        if (ready != null) {
            ready.again();
        }
    }

    private void home() {
        mark.animate().translationY(-size).alpha(0f).setDuration(180)
            .setInterpolator(new DecelerateInterpolator(1.6f)).start();
    }
}
