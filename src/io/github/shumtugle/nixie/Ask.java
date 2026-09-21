package io.github.shumtugle.nixie;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.text.method.ScrollingMovementMethod;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * A page's own question — a notice, a yes or no, a line to fill in — asked
 * in our hand instead of the engine's. It rises from under the page like the
 * other strips and keeps to their shapes: one container, full capsules.
 *
 * Two promises hold whatever happens. The sheet names the site that asks,
 * because a sheet in the browser's own colours must never let a page pass
 * itself off as the browser. And the page always gets its answer, however
 * the sheet goes away: a page left waiting stops dead and stays that way.
 */
public final class Ask extends LinearLayout {

    /** Where the answer goes; called exactly once for every question raised. */
    public interface Reply {
        void give(boolean yes, String typed);
    }

    private static final long RISE = 170L;
    private static final long FADE = 140L;

    private final float density;
    private final TextView from;
    private final TextView text;
    private final EditText line;
    private final TextView no;
    private final TextView yes;
    private Reply waiting;
    private boolean filling;

    public Ask(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        setOrientation(VERTICAL);
        setPadding(dp(20), dp(14), dp(12), dp(12));
        setVisibility(GONE);

        from = new TextView(context);
        from.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        from.setSingleLine(true);
        from.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        from.setPadding(0, 0, dp(8), dp(4));
        addView(from);

        /* A page may say a great deal; the sheet stays a sheet and the
           words scroll inside it. */
        text = new TextView(context);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        text.setMaxLines(9);
        text.setVerticalScrollBarEnabled(true);
        text.setMovementMethod(new ScrollingMovementMethod());
        text.setPadding(0, 0, dp(8), dp(4));
        addView(text);

        line = new EditText(context);
        line.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        line.setSingleLine(true);
        line.setPadding(dp(18), dp(10), dp(18), dp(10));
        line.setImeOptions(EditorInfo.IME_ACTION_DONE);
        line.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int action, KeyEvent event) {
                answer(true);
                return true;
            }
        });
        LayoutParams lineParams = new LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lineParams.setMargins(0, dp(8), dp(8), 0);
        addView(line, lineParams);

        LinearLayout acts = new LinearLayout(context);
        acts.setOrientation(HORIZONTAL);
        acts.setGravity(Gravity.END);
        no = capsule(context, false);
        yes = capsule(context, true);
        acts.addView(no);
        acts.addView(yes);
        LayoutParams actsParams = new LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actsParams.topMargin = dp(12);
        addView(acts, actsParams);

        tint();
    }

    private TextView capsule(Context context, final boolean agree) {
        TextView pill = new TextView(context);
        pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        pill.setGravity(Gravity.CENTER);
        pill.setMinWidth(dp(88));
        pill.setHeight(dp(44));
        pill.setPadding(dp(22), 0, dp(22), 0);
        pill.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                answer(agree);
            }
        });
        LayoutParams params = new LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.leftMargin = dp(8);
        pill.setLayoutParams(params);
        return pill;
    }

    /** Colours are read at the moment of asking, so a new accent is always the one worn. */
    public void tint() {
        setBackground(Tone.box(Tone.container(), dp(30), dp(0.5f)));
        from.setTextColor(Tone.faint());
        text.setTextColor(Tone.onSurface());
        line.setTextColor(Tone.onSurface());
        line.setHighlightColor((0x59 << 24) | (Tone.primary() & 0x00FFFFFF));
        line.setBackground(Tone.box(Tone.containerHigh(), dp(22), 0f));
        if (Build.VERSION.SDK_INT >= 29) {
            GradientDrawable caret = new GradientDrawable();
            caret.setColor(Tone.primary());
            caret.setCornerRadius(dp(1.5f));
            caret.setSize(dp(2), 0);
            line.setTextCursorDrawable(caret);
        }
        no.setTextColor(Tone.onSurface());
        no.setBackground(Tone.touch(Tone.box(Tone.containerHigh(), dp(22), dp(0.5f))));
        yes.setTextColor(Tone.onAccent());
        yes.setBackground(Tone.touch(Tone.box(Tone.primary(), dp(22), 0f)));
    }

    /** True while the line of a question has the keyboard. */
    public boolean typing() {
        return line.hasFocus();
    }

    public boolean up() {
        return waiting != null;
    }

    /**
     * Raises the sheet. A notice has one capsule; a choice has two; a line to
     * fill in has two and the line. The site's own words are shown as they
     * came, never as markup.
     */
    public void raise(String host, String message, String typed, boolean choice, Reply reply) {
        if (waiting != null) {
            answer(false);
        }
        waiting = reply;
        filling = typed != null;
        tint();
        from.setText(host == null ? "" : host);
        text.setText(message == null ? "" : message);
        text.scrollTo(0, 0);
        text.setVisibility(message == null || message.length() == 0 ? GONE : VISIBLE);
        no.setText(Words.s("cancel"));
        yes.setText(Words.s("ok"));
        no.setVisibility(choice ? VISIBLE : GONE);
        line.setVisibility(filling ? VISIBLE : GONE);
        line.setText(filling ? typed : "");

        animate().cancel();
        setVisibility(VISIBLE);
        setAlpha(0f);
        setTranslationY(dp(12));
        animate().alpha(1f).translationY(0f).setDuration(RISE)
            .setInterpolator(new DecelerateInterpolator(1.6f)).start();

        if (filling) {
            line.requestFocus();
            line.setSelection(line.getText().length());
            InputMethodManager keys = (InputMethodManager)
                getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (keys != null) {
                keys.showSoftInput(line, InputMethodManager.SHOW_IMPLICIT);
            }
        }
    }

    /** Gives the answer and lets the sheet go. Safe to call when nothing is asked. */
    public void answer(boolean agree) {
        Reply reply = waiting;
        if (reply == null) {
            return;
        }
        waiting = null;
        String typed = line.getText().toString();
        if (filling) {
            InputMethodManager keys = (InputMethodManager)
                getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (keys != null) {
                keys.hideSoftInputFromWindow(line.getWindowToken(), 0);
            }
            line.clearFocus();
        }
        animate().cancel();
        animate().alpha(0f).setDuration(FADE).withEndAction(new Runnable() {
            public void run() {
                if (waiting == null) {
                    setVisibility(GONE);
                }
            }
        }).start();
        reply.give(agree, typed);
    }

    private int dp(float value) {
        return Math.round(value * density);
    }
}
