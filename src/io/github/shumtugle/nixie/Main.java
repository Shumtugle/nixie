package io.github.shumtugle.nixie;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.app.DownloadManager;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.PermissionRequest;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebBackForwardList;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.MimeTypeMap;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * One field and one button.
 *
 * The field at the bottom is both the address and the search — there is no
 * second place to type. The round button at its right end is the only way
 * into everything else, and everything else arrives as capsules rising out
 * of it. Black ground, one accent, no second colour.
 */
public final class Main extends Activity {

    private static final int EXPORT = 11;
    private static final int IMPORT = 12;
    private static final int LOG = 13;
    private static final int CARRY_OUT = 14;
    private static final int CARRY_IN = 15;
    private static final int FILES = 14;

    private float density;
    private float scaled;

    private LinearLayout root;
    private FrameLayout stage;
    private Pull pages;
    private WebView panel;
    private final ArrayList<String> trail = new ArrayList<String>();
    private int kept;
    private LinearLayout bar;
    private EditText field;
    private Ask ask;
    /** When the last page question was answered, and how many came hard on each other. */
    private long answeredAt;
    private int streak;
    /**
     * Chrome that lives as long as the window, each piece with the role it
     * plays. The role decides what it wears, so a new accent reaches every
     * piece the same way instead of only the ones someone remembered.
     */
    private final ArrayList<View> worn = new ArrayList<View>();
    private final ArrayList<Integer> roles = new ArrayList<Integer>();
    /** A drawn round control: a container disc, a hairline, the accent mark. */
    private static final int DISC = 0;
    /** A strip that rises over the bar. */
    private static final int STRIP = 1;
    /** A small capsule with a word on it. */
    private static final int CAPSULE = 2;
    /** A bare cross that closes a strip. */
    private static final int CROSS = 3;
    /** Quiet words inside a strip. */
    private static final int WORDS = 4;
    /** A count or a hint, fainter still. */
    private static final int FAINT = 5;
    /** A line to type in. */
    private static final int LINE = 6;
    /** A drawn mark nobody presses: it only shows. */
    private static final int MARK = 7;
    /** The link a finger was last held on, while its words may be being picked. */
    private String heldLink;
    /** The floating bar being started was asked for by words picked in the page. */
    private boolean pageSelecting;
    /** Which reading of the media page is the latest; older answers are dropped. */
    private int reelTurn;
    /** Which drawing of the site page is the latest; a late answer draws nothing. */
    private int siteTurn;
    /** Which drawing of the catalogue is the latest; older refreshes stop. */
    private int grabTurn;
    /** The document open for reading, and what it takes to open it again. */
    private Leaf leaf;
    private Uri leafAt;
    private String leafName = "";
    private String leafKey;
    private int leafTurn;
    /** The text open for reading, and what it takes to open it again. */
    private Uri textAt;
    private String textName = "";
    private String textKind;
    private String textKey;
    private int textTurn;
    /** The wrapper site left to read its article; the next other page is read aloud. */
    private String readWhenLoaded;
    /** Tabs that leave nothing behind, and the hosts each of them spoke to. */
    private final java.util.Map<WebView, java.util.HashSet<String>> veiled =
        new java.util.WeakHashMap<WebView, java.util.HashSet<String>>();
    /** Downloads that are documents asked for by a link: read them when they land. */
    private final java.util.HashSet<Long> readWhenDone = new java.util.HashSet<Long>();
    private android.content.BroadcastReceiver landed;
    private long heldAt;
    private Blob blob;
    private Glyph backMark;
    private View progress;
    private View shade;
    private LinearLayout pills;

    private final ArrayList<WebView> tabs = new ArrayList<WebView>();
    private int live = 0;
    private String search = "";
    private String home = "";
    private boolean spread;
    private boolean night;
    private boolean calm;
    private boolean asked;
    private String[][] finds;
    private String asking = "";
    private String said = "";
    private String shelf = "";
    private static final int WHERE = 21;
    private android.view.ActionMode picking;
    private android.webkit.GeolocationPermissions.Callback waiting;
    private String waitingFor;
    private ValueCallback<Uri[]> handing;
    private PermissionRequest begging;
    private LinearLayout note;
    private LinearLayout hunt;
    private LinearLayout aloud;
    private Glyph holdMark;
    private android.speech.tts.TextToSpeech mouth;
    private boolean speaking;
    private float pace = 1f;
    private EditText needle;
    private TextView tally;
    private String deskAgent = "";
    private int zoom = 100;
    private TextView countPill;
    private View countLine;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Trace.watch(getApplicationContext());
        density = getResources().getDisplayMetrics().density;
        scaled = getResources().getDisplayMetrics().scaledDensity;
        Tone.read(this);
        Words.load(this);
        Cuts.put(this);
        listenForLandings();
        search = Keep.search(this, asset("search.txt"));
        night = Keep.night(this);
        calm = Keep.calm(this);
        zoom = Keep.zoom(this);
        deskAgent = asset("desktop.txt").trim();
        home = homes().isEmpty() ? Keep.home(this, asset("home.txt")) : homes().get(0);
        build();
        final Intent intent = getIntent();
        /* A fresh start is a closed browser opened again: with the wipe on,
           the cookies of the last visit go before any page can send them. */
        if (Jar.freshStart() && Jar.wipes(this)) {
            Jar.wipe(this, new Runnable() {
                public void run() {
                    begin(intent);
                }
            });
        } else {
            begin(intent);
        }
    }

    private void begin(Intent intent) {
        if (intent != null && intent.getData() != null) {
            handed(intent);
        } else if (!reopen()) {
            openHomes();
        }
        if (intent != null && Board.TYPE.equals(intent.getAction())) {
            asked = true;
        }
        arrive(intent);
    }

    /** A shortcut or the widget asked for one of our screens. */
    private boolean arrive(Intent intent) {
        String action = intent == null ? null : intent.getAction();
        if (Board.SKY.equals(action)) {
            calm();
            skyPage();
        } else if (Cuts.MARKS.equals(action)) {
            calm();
            marksPage();
        } else if (Cuts.TABS.equals(action)) {
            shut();
            listTabs();
        } else if (Cuts.TRAIL.equals(action)) {
            calm();
            trailPage();
        } else {
            return false;
        }
        Trace.note("arrived for " + action.substring(action.lastIndexOf('.') + 1));
        return true;
    }

    private int dp(float value) {
        return Math.round(density * value);
    }

    private float sp(float value) {
        return scaled * value;
    }

    /**
     * The whole screen, or the phone's own bars left where they are. Taking
     * the screen is a choice now, not a habit: by default the clock and the
     * gestures stay visible, and the browser keeps its content clear of them.
     */
    private void immerse() {
        boolean full = Keep.full(this);
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController bars = getWindow().getInsetsController();
            if (bars != null) {
                if (full) {
                    bars.hide(WindowInsets.Type.statusBars()
                        | WindowInsets.Type.navigationBars());
                    bars.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                } else {
                    bars.show(WindowInsets.Type.statusBars()
                        | WindowInsets.Type.navigationBars());
                }
            }
            return;
        }
        getWindow().getDecorView().setSystemUiVisibility(full
            ? View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            : View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    /** Keeps the browser's own edges clear of the phone's bars when they show. */
    private void fitBars(final View root) {
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            public WindowInsets onApplyWindowInsets(View view, WindowInsets insets) {
                int top = 0;
                int bottom = 0;
                if (!Keep.full(Main.this)) {
                    if (Build.VERSION.SDK_INT >= 30) {
                        android.graphics.Insets bars = insets.getInsets(
                            WindowInsets.Type.systemBars());
                        top = bars.top;
                        bottom = bars.bottom;
                    } else {
                        top = insets.getSystemWindowInsetTop();
                        bottom = insets.getSystemWindowInsetBottom();
                    }
                }
                view.setPadding(0, top, 0, bottom);
                return insets;
            }
        });
        root.requestApplyInsets();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent == null) {
            return;
        }
        if (intent.getData() != null) {
            shut();
            handed(intent);
            return;
        }
        if (Board.TYPE.equals(intent.getAction())) {
            shut();
            calm();
            asked = true;
            typing();
            return;
        }
        arrive(intent);
    }

    @Override
    public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused) {
            immerse();
            if (asked) {
                typing();
            }
        }
    }

    // ------------------------------------------------------------------ build

    private void build() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Tone.surface());

        stage = new FrameLayout(this);
        stage.setOutlineProvider(new ViewOutlineProvider() {
            public void getOutline(View view, Outline shape) {
                shape.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(24));
            }
        });
        stage.setClipToOutline(true);
        root.addView(stage, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        Glyph turning = wear(new Glyph(this, Glyph.RELOAD, dp(46),
            Tone.containerHigh(), Tone.outline(), Tone.primary()), MARK);
        pages = new Pull(this, turning, dp(46), density, new Pull.Ready() {
            public boolean top() {
                WebView view = web();
                return !open() && view != null && view.getScrollY() == 0;
            }

            public void again() {
                WebView view = web();
                if (view != null) {
                    view.reload();
                }
            }
        });
        stage.addView(pages, cover());

        /* A number, not a third button. The bar already carries two circles;
           the count of tabs is a fact about the browser, so it is written
           like one and only wears a ring when the tab is a private one. */
        countPill = new TextView(this);
        countPill.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(15f));
        countPill.setTextColor(Tone.onVariant());
        countPill.setGravity(Gravity.CENTER);
        countPill.setBackground(Tone.touch(Tone.box(0x00000000, dp(19), 0f)));
        countPill.setWidth(dp(38));
        countPill.setHeight(dp(38));
        countPill.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                listTabs();
            }
        });
        /* The counter used to float over the corner of every page, and every
           site that keeps a menu there lost it behind our circle. It belongs
           on our own surface: the bar already holds everything else of ours. */

        shade = new View(this);
        shade.setBackgroundColor(Tone.scrim());
        shade.setVisibility(View.GONE);
        shade.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                calm();
            }
        });
        stage.addView(shade, cover());

        pills = new LinearLayout(this);
        pills.setOrientation(LinearLayout.VERTICAL);
        pills.setGravity(Gravity.END);
        pills.setPadding(dp(16), dp(16), dp(16), dp(10));
        pills.setVisibility(View.GONE);
        stage.addView(pills, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM | Gravity.END));

        hunt = new LinearLayout(this);
        hunt.setOrientation(LinearLayout.HORIZONTAL);
        hunt.setGravity(Gravity.CENTER_VERTICAL);
        wear(hunt, STRIP);
        hunt.setPadding(dp(20), dp(6), dp(10), dp(6));
        hunt.setVisibility(View.GONE);

        needle = new EditText(this);
        needle.setBackground(null);
        needle.setPadding(0, dp(8), dp(8), dp(8));
        needle.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(16f));
        wear(needle, LINE);
        needle.setHint(Words.s("find_page"));
        needle.setSingleLine(true);
        needle.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        caret(needle);
        needle.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence t, int a, int b, int c) {
            }

            public void onTextChanged(CharSequence t, int a, int b, int c) {
            }

            public void afterTextChanged(Editable t) {
                WebView view = web();
                if (view == null) {
                    return;
                }
                if (t.length() == 0) {
                    view.clearMatches();
                    tally.setText("");
                } else {
                    view.findAllAsync(t.toString());
                }
            }
        });
        hunt.addView(needle, new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        tally = new TextView(this);
        tally.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(13f));
        wear(tally, FAINT);
        tally.setPadding(0, 0, dp(8), 0);
        hunt.addView(tally);

        Glyph upward = new Glyph(this, Glyph.UP, dp(38),
            Tone.containerHigh(), Tone.outline(), Tone.primary());
        upward.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                WebView view = web();
                if (view != null) {
                    view.findNext(false);
                }
            }
        });
        hunt.addView(wear(upward, DISC), step());

        Glyph downward = new Glyph(this, Glyph.DOWN, dp(38),
            Tone.containerHigh(), Tone.outline(), Tone.primary());
        downward.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                WebView view = web();
                if (view != null) {
                    view.findNext(true);
                }
            }
        });
        hunt.addView(wear(downward, DISC), step());

        TextView shutHunt = new TextView(this);
        shutHunt.setText("\u00D7");
        shutHunt.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(20f));
        shutHunt.setGravity(Gravity.CENTER);
        shutHunt.setWidth(dp(38));
        shutHunt.setHeight(dp(38));
        shutHunt.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                stopHunt();
            }
        });
        hunt.addView(wear(shutHunt, CROSS), step());

        LinearLayout.LayoutParams huntParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        huntParams.setMargins(dp(8), dp(6), dp(8), 0);
        root.addView(hunt, huntParams);

        aloud = new LinearLayout(this);
        aloud.setOrientation(LinearLayout.HORIZONTAL);
        aloud.setGravity(Gravity.CENTER_VERTICAL);
        wear(aloud, STRIP);
        aloud.setPadding(dp(10), dp(6), dp(10), dp(6));
        aloud.setVisibility(View.GONE);

        holdMark = new Glyph(this, Glyph.HOLD, dp(40),
            Tone.containerHigh(), Tone.outline(), Tone.primary());
        holdMark.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                hold();
            }
        });
        aloud.addView(wear(holdMark, DISC), step());

        TextView saying = new TextView(this);
        saying.setText(Words.s("read"));
        saying.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(15f));
        wear(saying, WORDS);
        saying.setPadding(dp(12), 0, dp(8), 0);
        aloud.addView(saying, new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        /* The speed of a voice is adjusted while listening to it, not on a
           page of settings two rooms away. */
        aloud.addView(speedPill("\u2212", -0.15f), step());
        aloud.addView(speedPill("+", 0.15f), step());

        TextView shutVoice = new TextView(this);
        shutVoice.setText("\u00D7");
        shutVoice.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(20f));
        shutVoice.setGravity(Gravity.CENTER);
        shutVoice.setWidth(dp(40));
        shutVoice.setHeight(dp(40));
        shutVoice.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                hush();
            }
        });
        aloud.addView(wear(shutVoice, CROSS), step());

        LinearLayout.LayoutParams aloudParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        aloudParams.setMargins(dp(8), dp(6), dp(8), 0);
        root.addView(aloud, aloudParams);

        ask = new Ask(this);
        LinearLayout.LayoutParams askParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        askParams.setMargins(dp(8), dp(6), dp(8), 0);
        root.addView(ask, askParams);

        bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(Tone.box(Tone.container(), dp(40), dp(0.5f)));
        bar.setPadding(dp(14), dp(14), dp(12), dp(14));

        field = new EditText(this);
        field.setBackground(null);
        field.setPadding(0, dp(6), dp(10), dp(6));
        field.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(17f));
        field.setTextColor(Tone.onSurface());
        field.setHintTextColor(Tone.faint());
        field.setHint(Words.s("search_or_address"));
        field.setSingleLine(true);
        field.setEllipsize(TextUtils.TruncateAt.END);
        field.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        field.setImeOptions(EditorInfo.IME_ACTION_GO);
        caret(field);
        field.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int action, KeyEvent event) {
                if (action == EditorInfo.IME_ACTION_GO || action == EditorInfo.IME_ACTION_DONE) {
                    shut();
                    go(field.getText().toString());
                    hideKeys();
                    return true;
                }
                return false;
            }
        });
        field.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            public void onFocusChange(View v, boolean has) {
                if (has) {
                    calm();
                    WebView view = web();
                    String url = view == null ? null : view.getUrl();
                    field.setText(url == null ? "" : url);
                    field.selectAll();
                }
                blob.forward(has);
                backMark.setVisibility(has ? View.GONE : backMark.getVisibility());
            }
        });
        LinearLayout.LayoutParams countParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bar.addView(countPill, countParams);

        /* A hairline between what is counted and what is typed. */
        countLine = new View(this);
        countLine.setBackgroundColor(Tone.outline());
        LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(
            Math.max(1, dp(0.5f)), dp(20));
        lineParams.setMargins(dp(4), 0, dp(14), 0);
        bar.addView(countLine, lineParams);

        bar.addView(field, new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        backMark = new Glyph(this, Glyph.BACK, dp(44),
            Tone.containerHigh(), Tone.outline(), Tone.primary());
        backMark.setVisibility(View.GONE);
        backMark.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                retreat();
            }
        });
        LinearLayout.LayoutParams backParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        backParams.rightMargin = dp(8);
        bar.addView(wear(backMark, DISC), backParams);

        blob = new Blob(this, dp(56), Tone.primary(), Tone.onAccent());
        blob.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                /* While a word is being written, the round button is the way
                   to send it: one thing is being done, and the menu is not it. */
                if (field.hasFocus()) {
                    go(field.getText().toString());
                    hideKeys();
                    field.clearFocus();
                    return;
                }
                if (spread) {
                    calm();
                    return;
                }
                /* The words of the menu act on the page, and on a screen of ours the
                   page is out of sight — sharing it would send something the
                   eye cannot see. So here the button only leaves. */
                if (open()) {
                    blob.depart();
                    retreat();
                    return;
                }
                listMenu();
            }
        });
        bar.addView(blob);

        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barParams.setMargins(dp(8), dp(6), dp(8), dp(10));
        root.addView(bar, barParams);

        progress = new View(this);
        progress.setBackgroundColor(Tone.primary());
        progress.setVisibility(View.GONE);
        FrameLayout.LayoutParams progressParams = new FrameLayout.LayoutParams(
            0, Math.max(dp(2), 2), Gravity.BOTTOM | Gravity.START);
        stage.addView(progress, progressParams);

        setContentView(root);
        fitBars(root);
        immerse();
    }

    private TextView speedPill(String face, final float by) {
        TextView pill = new TextView(this);
        pill.setText(face);
        pill.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(17f));
        pill.setTextColor(Tone.onSurface());
        pill.setGravity(Gravity.CENTER);
        pill.setWidth(dp(40));
        pill.setHeight(dp(40));
        wear(pill, CAPSULE);
        pill.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pace = Math.max(0.5f, Math.min(2.2f, pace + by));
                if (mouth != null) {
                    mouth.setSpeechRate(pace);
                }
                Trace.note("pace " + pace);
                if (speaking) {
                    readPage();
                }
            }
        });
        return pill;
    }

    /**
     * Reading a page aloud. The words are asked of the page itself, in the
     * order a reader would take them, and handed to the voice the phone
     * already has: the languages are the system's to install, not ours to
     * carry.
     */
    private void readPage() {
        final WebView view = web();
        if (view == null || view.getUrl() == null || view.getUrl().startsWith("nixie:")) {
            return;
        }
        view.evaluateJavascript(
            "(function(){var out='';var t=document.querySelector('h1');"
            + "if(t)out+=t.innerText+'. ';"
            + "var box=document.querySelector('article')||document.body;"
            + "var p=box.querySelectorAll('h2,h3,p,li');"
            + "for(var i=0;i<p.length&&out.length<18000;i++){"
            + "var s=(p[i].innerText||'').trim();"
            + "if(s.length>1&&p[i].offsetParent!==null)out+=s+'\\n'}"
            /* A page that is only a wrapper around another site's article
               has almost no words of its own; the article sits in a frame
               the browser may not read into. Its address is handed back. */
            + "if(out.replace(/\\s+/g,'').length<200){var best='',area=0,"
            + "f=document.querySelectorAll('iframe');for(var j=0;j<f.length;j++){"
            + "var r=f[j].getBoundingClientRect(),a=r.width*r.height;"
            + "if(a>area&&/^https?:/.test(f[j].src)){area=a;best=f[j].src}}"
            + "if(best&&area>window.innerWidth*window.innerHeight*0.4)"
            + "return 'frame::'+best}"
            + "return out})()",
            new ValueCallback<String>() {
                public void onReceiveValue(String answer) {
                    String text = unquote(answer);
                    if (text.startsWith("frame::") && reachable(text.substring(7))) {
                        /* The article is opened in the tab itself, without
                           the wrapper, and read as soon as it has arrived. */
                        String article = text.substring(7);
                        readWhenLoaded = String.valueOf(Uri.parse(view.getUrl()).getHost());
                        Trace.note("reading through a wrapper: opening the article");
                        view.loadUrl(article);
                        return;
                    }
                    speak(text);
                }
            });
    }

    /**
     * A page may be a language for the browser: a module file opened from
     * wherever it is published. It is recognised by its first line, and
     * taken only when the reader agrees; the sheet names the site it came
     * from, since a language changes every word the browser shows.
     */
    private void offerTongue(final WebView view, final String url) {
        view.evaluateJavascript("(function(){var t=document.body?document.body.innerText:'';"
            + "return t.length>1048576?'':t})()",
            new ValueCallback<String>() {
                public void onReceiveValue(String answer) {
                    final String text = unquote(answer).replace("\r\n", "\n");
                    if (!text.startsWith("# a language for this browser")) {
                        return;
                    }
                    String name = "";
                    java.util.regex.Matcher m = java.util.regex.Pattern
                        .compile("(?m)^module[ \\t]+(.+)$").matcher(text);
                    if (m.find()) {
                        name = m.group(1).trim();
                    }
                    Trace.note("a language offered by a page");
                    ask.raise(shortOf(url), Words.s("take_language") + " " + name, null, true,
                        new Ask.Reply() {
                            public void give(boolean yes, String line) {
                                if (!yes) {
                                    return;
                                }
                                Words.read(text);
                                Words.save(Main.this);
                                Cuts.put(Main.this);
                                Board.wake(Main.this);
                                Trace.note("language taken, " + Words.filled() + " words");
                                wordsPage();
                            }
                        });
                }
            });
    }

    private void speak(String text) {
        if (text == null || text.trim().length() < 2) {
            flash(Glyph.VOICE, Words.s("no_words"));
            return;
        }
        final String said = text;
        if (mouth == null) {
            mouth = new android.speech.tts.TextToSpeech(this,
                new android.speech.tts.TextToSpeech.OnInitListener() {
                    public void onInit(int how) {
                        if (how != android.speech.tts.TextToSpeech.SUCCESS) {
                            Trace.note("no voice on this phone");
                            flash(Glyph.VOICE, Words.s("no_words"));
                            return;
                        }
                        mouth.setLanguage(java.util.Locale.getDefault());
                        mouth.setSpeechRate(pace);
                        pour(said);
                    }
                });
            return;
        }
        mouth.setSpeechRate(pace);
        pour(said);
    }

    /** A long page is given to the voice in pieces; a whole one chokes it. */
    private void pour(String text) {
        mouth.stop();
        String[] parts = text.split("\n");
        int spoken = 0;
        for (int i = 0; i < parts.length; i++) {
            String piece = parts[i].trim();
            while (piece.length() > 3500) {
                mouth.speak(piece.substring(0, 3500),
                    android.speech.tts.TextToSpeech.QUEUE_ADD, null, "x" + spoken++);
                piece = piece.substring(3500);
            }
            if (piece.length() > 0) {
                mouth.speak(piece, android.speech.tts.TextToSpeech.QUEUE_ADD,
                    null, "x" + spoken++);
            }
        }
        speaking = true;
        Trace.note("reading " + spoken + " pieces");
        runOnUiThread(new Runnable() {
            public void run() {
                holdMark.kind(Glyph.HOLD);
                aloud.setVisibility(View.VISIBLE);
                aloud.setAlpha(0f);
                aloud.setTranslationY(dp(12));
                aloud.animate().alpha(1f).translationY(0f).setDuration(170)
                    .setInterpolator(new DecelerateInterpolator(1.6f)).start();
            }
        });
    }

    private void hold() {
        if (mouth == null) {
            return;
        }
        if (speaking) {
            mouth.stop();
            speaking = false;
            holdMark.kind(Glyph.VOICE);
        } else {
            readPage();
        }
    }

    private void hush() {
        if (mouth != null) {
            mouth.stop();
        }
        speaking = false;
        aloud.setVisibility(View.GONE);
    }

    private LinearLayout.LayoutParams step() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.leftMargin = dp(2);
        return params;
    }

    /** Looking inside a page is not the same as going somewhere: its own strip. */
    private void startHunt() {
        calm();
        hunt.setVisibility(View.VISIBLE);
        hunt.setAlpha(0f);
        hunt.setTranslationY(dp(12));
        hunt.animate().alpha(1f).translationY(0f).setDuration(170)
            .setInterpolator(new DecelerateInterpolator(1.6f)).start();
        needle.setText("");
        needle.requestFocus();
        InputMethodManager typing =
            (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (typing != null) {
            typing.showSoftInput(needle, InputMethodManager.SHOW_IMPLICIT);
        }
    }

    private void stopHunt() {
        WebView view = web();
        if (view != null) {
            view.clearMatches();
        }
        InputMethodManager typing =
            (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (typing != null) {
            typing.hideSoftInputFromWindow(needle.getWindowToken(), 0);
        }
        needle.setText("");
        needle.clearFocus();
        tally.setText("");
        hunt.setVisibility(View.GONE);
    }

    private boolean hunting() {
        return hunt != null && hunt.getVisibility() == View.VISIBLE;
    }

    /** Why a certificate was refused, in words rather than a number. */
    private String certWord(int why) {
        switch (why) {
            case android.net.http.SslError.SSL_EXPIRED:
                return Words.s("cert_expired");
            case android.net.http.SslError.SSL_IDMISMATCH:
                return Words.s("cert_elsewhere");
            case android.net.http.SslError.SSL_UNTRUSTED:
                return Words.s("cert_unknown");
            case android.net.http.SslError.SSL_NOTYETVALID:
                return Words.s("cert_early");
            default:
                return Words.s("cert_refused");
        }
    }

    /**
     * Where each tab was last sent without the reader asking: a redirect, or
     * a page moving itself on. Kept for a short while only.
     */
    private final java.util.Map<WebView, String[]> sentOn =
        new java.util.WeakHashMap<WebView, String[]>();

    private void unasked(WebView view, String url) {
        synchronized (sentOn) {
            sentOn.put(view, new String[] {url, String.valueOf(SystemClock.uptimeMillis())});
        }
    }

    /**
     * A page that sends the reader on — the last step of signing in is the
     * usual one — sometimes names as the destination an address that answers
     * with data meant for a script, not with a page. The engine then turns
     * the arrival into a download, the reader gets a small text file, and the
     * tab stays where it was, as if nothing had worked. When the reader did
     * not ask for it and what arrives is script data, the browser goes to the
     * site itself instead: whatever the sign-in set up is already in place
     * there. A file the reader asked for is always a download.
     */
    private boolean landing(WebView view, String url, String kind, long size) {
        String[] last;
        synchronized (sentOn) {
            last = sentOn.get(view);
        }
        if (last == null || url == null || !url.equals(last[0])
                || SystemClock.uptimeMillis() - Long.parseLong(last[1]) > 30000L) {
            return false;
        }
        String type = kind == null ? "" : kind.split(";")[0].trim().toLowerCase(java.util.Locale.ROOT);
        boolean data = type.equals("text/plain") || type.equals("application/json")
            || type.equals("text/javascript") || type.equals("application/javascript")
            || type.equals("application/x-javascript");
        if (!data || size > 1024L * 1024L) {
            return false;
        }
        Uri at = Uri.parse(url);
        if (at.getHost() == null || !reachable(url)) {
            return false;
        }
        String site = at.getScheme() + "://" + at.getHost() + "/";
        Trace.note("sent on to script data, going to the site instead");
        view.loadUrl(site);
        return true;
    }

    /** The last few addresses each tab's page itself was sent to, redirects included. */
    private final java.util.Map<WebView, ArrayList<String>> aims =
        new java.util.WeakHashMap<WebView, ArrayList<String>>();

    /** Notes where a tab's page is going. Called from the network thread as well. */
    private void aimed(WebView view, String url) {
        synchronized (aims) {
            ArrayList<String> list = aims.get(view);
            if (list == null) {
                list = new ArrayList<String>();
                aims.put(view, list);
            }
            list.remove(url);
            list.add(url);
            while (list.size() > 8) {
                list.remove(0);
            }
        }
    }

    private boolean wasAimed(WebView view, String url) {
        synchronized (aims) {
            ArrayList<String> list = aims.get(view);
            return list != null && list.contains(url);
        }
    }

    /**
     * The signature the browser puts on its requests decides what a site
     * sends back, so it belongs to the tab and not to the whole application:
     * one page in a desktop shape, the rest as they were.
     */
    private void desk(WebView view) {
        if (view == null) {
            return;
        }
        boolean was = Boolean.TRUE.equals(view.getTag());
        WebSettings settings = view.getSettings();
        settings.setUserAgentString(was ? null : deskAgent);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        view.setTag(was ? Boolean.FALSE : Boolean.TRUE);
        Trace.note("desktop " + !was);
        view.reload();
    }

    private void sized() {
        for (int i = 0; i < tabs.size(); i++) {
            tabs.get(i).getSettings().setTextZoom(zoom);
        }
    }

    private FrameLayout.LayoutParams cover() {
        return new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    // ------------------------------------------------------------------- tabs

    private WebView web() {
        if (tabs.isEmpty()) {
            return null;
        }
        if (live < 0 || live >= tabs.size()) {
            live = tabs.size() - 1;
        }
        return tabs.get(live);
    }

    /**
     * The skin a page is shown through.
     *
     * A site asks the system, not us, whether it is night, and the answer
     * it gets is the one written in the settings of the phone — so with the
     * phone in its dark theme every site drew its own dark face, however
     * badly, even with our day chosen. The answer is written here instead:
     * the page is built in a context whose night is ours, and a theme to
     * match. The chrome around it stays black either way.
     */
    private Context skin() {
        Context ground = this;
        try {
            android.content.res.Configuration told =
                new android.content.res.Configuration(getResources().getConfiguration());
            /* Darkening the site ourselves means asking it for its light
               face first: the engine turns that one dark, evenly. */
            boolean askDark = night && !Keep.dim(this);
            told.uiMode = (told.uiMode & ~android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                | (askDark ? android.content.res.Configuration.UI_MODE_NIGHT_YES
                    : android.content.res.Configuration.UI_MODE_NIGHT_NO);
            ground = createConfigurationContext(told);
        } catch (RuntimeException broken) {
            Trace.note("the page keeps the phone's own night");
        }
        return new ContextThemeWrapper(ground, night ? R.style.Night : R.style.Day);
    }

    private WebView make() {
        WebView view = new WebView(skin());
        WebSettings settings = view.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setSupportMultipleWindows(true);
        settings.setTextZoom(zoom);
        settings.setAllowFileAccess(true);
        /* Behind a page that draws no background of its own: paper in the day,
           plain black at night. Our own ground belongs to our own screens —
           seeing a site tinted with the reader's accent is not a feature. */
        view.setBackgroundColor(night ? 0xFF0B0B0B : 0xFFFFFFFF);
        CookieManager.getInstance().setAcceptThirdPartyCookies(view, !Jar.blockOthers(this));
        final WebView tab = view;
        view.setDownloadListener(new DownloadListener() {
            public void onDownloadStart(String url, String agent, String shape,
                    String kind, long size) {
                if (landing(tab, url, kind, size)) {
                    return;
                }
                fetchFile(url, agent, shape, kind);
            }
        });
        darken(settings);
        view.setFindListener(new WebView.FindListener() {
            public void onFindResultReceived(int at, int total, boolean done) {
                if (!done) {
                    return;
                }
                tally.setText(total == 0 ? "0" : (at + 1) + " / " + total);
            }
        });
        thumb(view);
        view.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                return held((WebView) v);
            }
        });
        view.setWebViewClient(new Pilot());
        view.setWebChromeClient(new Watch());
        CookieManager.getInstance().setAcceptThirdPartyCookies(view, false);
        pages.addView(view, 0, cover());
        return view;
    }

    /**
     * Day is the default: a site is shown the way its author made it. At
     * night the reader chooses between the site's own dark face and its
     * light one darkened by the engine — the second for sites whose dark
     * theme their author never read.
     */
    private void darken(WebSettings settings) {
        boolean ours = night && Keep.dim(this);
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                settings.setAlgorithmicDarkeningAllowed(ours);
            } else if (Build.VERSION.SDK_INT >= 29) {
                settings.setForceDark(ours
                    ? WebSettings.FORCE_DARK_ON : WebSettings.FORCE_DARK_OFF);
            }
        } catch (Exception broken) {
            // an engine that cannot darken simply does not
        }
    }

    /**
     * What was open when you last put the phone down. Addresses only: the
     * history of each tab and where you had scrolled it belong to the engine
     * and do not survive the process, and pretending otherwise would be worse
     * than saying so.
     */
    private boolean reopen() {
        String blob = Keep.tabs(this);
        if (blob.trim().length() == 0) {
            return false;
        }
        String[] where = blob.split("\n");
        int count = 0;
        int back = 0;
        for (int i = 0; i < where.length; i++) {
            String url = where[i].trim();
            if (url.length() == 0 || url.startsWith("nixie:") || url.startsWith("about:")) {
                continue;
            }
            WebView view = make();
            tabs.add(view);
            live = tabs.size() - 1;
            /* The engine's own record brings the history back with the page;
               without it, or if the engine refuses it, the address alone. */
            android.os.Bundle kept = Keep.state(this, count);
            if (kept != null && view.restoreState(kept) != null) {
                back++;
            } else {
                go(url);
            }
            count++;
        }
        if (count == 0) {
            return false;
        }
        int was = Keep.live(this);
        live = was >= 0 && was < tabs.size() ? was : tabs.size() - 1;
        face();
        Trace.note("reopened " + count + " tabs, " + back + " with history, live " + live);
        return true;
    }

    /**
     * The tabs, as addresses and as the engine's record of each. A tab with
     * nothing worth coming back to is left out, and the tab in front is
     * counted among the ones kept, so a left-out tab before it does not
     * shift the choice onto its neighbour.
     */
    private void keepTabs() {
        StringBuilder b = new StringBuilder();
        ArrayList<android.os.Bundle> states = new ArrayList<android.os.Bundle>();
        int front = 0;
        for (int i = 0; i < tabs.size(); i++) {
            String url = tabs.get(i).getUrl();
            if (url == null || url.startsWith("nixie:") || url.startsWith("about:")
                    || isVeiled(tabs.get(i))) {
                continue;
            }
            if (i == live) {
                front = states.size();
            } else if (i < live) {
                front = states.size() + 1;
            }
            b.append(url).append('\n');
            android.os.Bundle state = new android.os.Bundle();
            try {
                if (tabs.get(i).saveState(state) == null) {
                    state = null;
                }
            } catch (RuntimeException broken) {
                state = null;
            }
            states.add(state);
        }
        Keep.saveTabs(this, b.toString(), front);
        Keep.saveStates(this, states);
    }

    @Override
    protected void onResume() {
        super.onResume();
        awake = true;
        rouse();
    }

    @Override
    protected void onPause() {
        super.onPause();
        awake = false;
        keepTabs();
        Jar.keepHeard(this);
    }

    private void remake() {
        ArrayList<String> where = new ArrayList<String>();
        ArrayList<android.os.Bundle> states = new ArrayList<android.os.Bundle>();
        ArrayList<String> tongues = new ArrayList<String>();
        stopTurning(null);
        for (int i = 0; i < tabs.size(); i++) {
            tongues.add(readIn.remove(tabs.get(i)));
            String url = tabs.get(i).getUrl();
            where.add(url == null ? home : url);
            android.os.Bundle state = new android.os.Bundle();
            try {
                states.add(tabs.get(i).saveState(state) == null ? null : state);
            } catch (RuntimeException broken) {
                states.add(null);
            }
        }
        int was = live;
        while (!tabs.isEmpty()) {
            WebView old = tabs.remove(0);
            pages.removeView(old);
            old.destroy();
        }
        for (int i = 0; i < where.size(); i++) {
            WebView view = make();
            tabs.add(view);
            live = tabs.size() - 1;
            if (tongues.get(i) != null) {
                readIn.put(view, tongues.get(i));
            }
            /* A tab made again keeps its history, not only its address. */
            if (states.get(i) == null || view.restoreState(states.get(i)) == null) {
                go(where.get(i));
            }
        }
        live = was < tabs.size() ? was : tabs.size() - 1;
        face();
    }

    private void open(String url) {
        WebView view = make();
        tabs.add(view);
        live = tabs.size() - 1;
        face();
        go(url);
    }

    /**
     * A tab that leaves nothing behind: what it reads is not written into
     * what was read lately, cookies from other sites are never taken in it
     * whatever the setting says, and when it closes — or the browser does —
     * the cookies and stored data of the sites it spoke to are wiped, except
     * the sites kept on purpose and the ones another tab still has open.
     */
    /**
     * A link taken into a tab of its own that leaves nothing behind. Unlike
     * an ordinary new tab, which loads behind the page being read, this one
     * comes to the front: choosing it is a deliberate act, and the bar has
     * to say where you now are.
     */
    private void veiledWith(String url) {
        openVeiled();
        go(url);
    }

    private void openVeiled() {
        WebView view = make();
        CookieManager.getInstance().setAcceptThirdPartyCookies(view, false);
        view.getSettings().setCacheMode(WebSettings.LOAD_NO_CACHE);
        veiled.put(view, new java.util.HashSet<String>());
        tabs.add(view);
        live = tabs.size() - 1;
        face();
        go(home);
        Trace.note("a veiled tab opened");
    }

    /** The eye with a stroke through it, in the accent, or nothing. */
    private void veilMark(TextView on, boolean veiled) {
        android.graphics.drawable.Drawable mark = null;
        if (veiled) {
            mark = getDrawable(R.drawable.ic_veiled);
            if (mark != null) {
                mark = mark.mutate();
                mark.setTint(Tone.primary());
            }
        }
        on.setCompoundDrawablesRelativeWithIntrinsicBounds(mark, null, null, null);
        on.setCompoundDrawablePadding(veiled ? dp(8) : 0);
        on.setContentDescription(veiled ? Words.s("veiled") : null);
    }

    private boolean isVeiled(WebView view) {
        return view != null && veiled.containsKey(view);
    }

    private void noted(WebView view, String url) {
        java.util.HashSet<String> hosts = veiled.get(view);
        String host = shortOf(url);
        if (hosts != null && host.length() > 0 && url != null && url.startsWith("http")) {
            hosts.add(host);
        }
    }

    /** What a veiled tab touched, wiped, sparing what other tabs still hold. */
    private void unveil(WebView view) {
        java.util.HashSet<String> hosts = veiled.remove(view);
        if (hosts == null || hosts.isEmpty()) {
            return;
        }
        java.util.TreeSet<String> spare = Jar.kept(this);
        for (int i = 0; i < tabs.size(); i++) {
            WebView other = tabs.get(i);
            if (other == view) {
                continue;
            }
            if (isVeiled(other)) {
                java.util.HashSet<String> theirs = veiled.get(other);
                if (theirs != null) {
                    spare.addAll(theirs);
                }
            } else {
                String host = hostOf(other);
                if (host.length() > 0) {
                    spare.add(host);
                }
            }
        }
        int wiped = 0;
        for (String host : hosts) {
            if (Jar.covered(host, spare)) {
                continue;
            }
            Jar.expire(host, null, spare);
            Jar.forget(this, host);
            wiped++;
        }
        CookieManager.getInstance().flush();
        Trace.note("veiled tab closed, hosts wiped " + wiped);
    }

    private void drop(int index) {
        if (index < 0 || index >= tabs.size()) {
            return;
        }
        ask.answer(false);
        WebView view = tabs.remove(index);
        stopTurning(view);
        readIn.remove(view);
        unveil(view);
        Reel.forget(view);
        pages.removeView(view);
        view.destroy();
        if (tabs.isEmpty()) {
            open(home);
            return;
        }
        if (live >= tabs.size()) {
            live = tabs.size() - 1;
        }
        face();
    }

    private void face() {
        ask.answer(false);
        for (int i = 0; i < tabs.size(); i++) {
            tabs.get(i).setVisibility(i == live ? View.VISIBLE : View.GONE);
        }
        paint();
        rouse();
    }

    private String hostOf(WebView view) {
        String url = view == null ? null : view.getUrl();
        return shortOf(url);
    }

    private String shortOf(String url) {
        if (url == null) {
            return "";
        }
        try {
            String found = Uri.parse(url).getHost();
            if (found == null) {
                return url;
            }
            return found.startsWith("www.") ? found.substring(4) : found;
        } catch (Exception broken) {
            return url;
        }
    }

    private String titleOf(WebView view) {
        if (view == null) {
            return Words.s("untitled");
        }
        String title = view.getTitle();
        if (title == null || title.trim().length() == 0) {
            return Words.s("untitled");
        }
        return title.trim();
    }

    /**
     * How far back the nearest real page lies. Screens the browser drew for
     * itself are stepped over in one move: loading the old address again would
     * add a third entry and turn back into a pendulum.
     */
    private void retreat() {
        if (open()) {
            Trace.note("done, trail " + trail);
            if (trail.size() > 1) {
                trail.remove(trail.size() - 1);
                String back = trail.remove(trail.size() - 1);
                draw(back);
            } else {
                shut();
            }
            return;
        }
        WebView view = web();
        if (view != null && view.canGoBack()) {
            view.goBack();
        }
    }

    /**
     * A page asks something. It is shown only when the page is the one in
     * front and nothing else is being asked; otherwise it is answered at once
     * without being shown. So is a page that asks again and again the moment
     * it is answered, which is how a loop of notices would otherwise hold the
     * browser. A refused question about leaving lets the page go: a refusal
     * must never become a trap.
     */
    private boolean question(WebView view, String url, String message, String typed,
            boolean choice, final boolean leaving, final JsResult plain,
            final JsPromptResult filled) {
        long now = SystemClock.uptimeMillis();
        streak = now - answeredAt < 700 ? streak + 1 : 0;
        if (view != web() || open() || ask.up() || streak >= 3) {
            Trace.note("page question answered unseen, streak " + streak);
            if (filled != null) {
                filled.cancel();
            } else if (leaving) {
                plain.confirm();
            } else {
                plain.cancel();
            }
            return true;
        }
        calm();
        if (hunting()) {
            stopHunt();
        }
        Trace.note("page question " + (filled != null ? "line" : choice ? "choice" : "notice"));
        ask.raise(shortOf(url), message, typed, choice, new Ask.Reply() {
            public void give(boolean yes, String line) {
                answeredAt = SystemClock.uptimeMillis();
                if (filled != null) {
                    if (yes) {
                        filled.confirm(line);
                    } else {
                        filled.cancel();
                    }
                } else if (yes) {
                    plain.confirm();
                } else {
                    plain.cancel();
                }
            }
        });
        return true;
    }

    /**
     * Two different jobs: the chevron walks the history of a page, the round
     * mark finishes a screen of ours. So the chevron hides while a screen is
     * open — there is nothing there for it to walk.
     */
    private boolean canRetreat() {
        if (open()) {
            return false;
        }
        WebView view = web();
        return view != null && view.canGoBack();
    }

    private void paint() {
        if (!field.hasFocus()) {
            if (open()) {
                field.setText(named(trail.isEmpty() ? "settings"
                    : trail.get(trail.size() - 1)));
            } else {
                field.setText(hostOf(web()));
            }
            /* A veiled tab is told by a mark before the address, not by a
               word taking up the line. */
            veilMark(field, !open() && isVeiled(web()));
        }
        countPill.setText(String.valueOf(tabs.size()));
        boolean veil = isVeiled(web());
        countPill.setBackground(Tone.touch(veil
            ? Tone.box(0x00000000, dp(19), dp(1.5f), Tone.primary())
            : Tone.box(0x00000000, dp(19), 0f)));
        countPill.setTextColor(veil ? Tone.primary() : Tone.onVariant());
        blob.open(spread ? 1f : 0f);
        blob.forward(field.hasFocus());
        blob.leaving(open() && !field.hasFocus());
        backMark.setVisibility(canRetreat() ? View.VISIBLE : View.GONE);
    }

    private void bead(int value) {
        if (value >= 100) {
            progress.setVisibility(View.GONE);
            return;
        }
        progress.setVisibility(View.VISIBLE);
        ViewGroup.LayoutParams params = progress.getLayoutParams();
        params.width = Math.round(stage.getWidth() * value / 100f);
        progress.setLayoutParams(params);
    }

    // ------------------------------------------------------------------ pills

    private TextView pill(String top, String under, int face, boolean wide,
                          View.OnClickListener click, View.OnLongClickListener hold) {
        TextView view = new TextView(this);
        if (under != null && under.length() > 0) {
            view.setText(top + "  ·  " + under);
        } else {
            view.setText(top);
        }
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(wide ? 18f : 16f));
        view.setTextColor(face);
        view.setSingleLine(true);
        view.setEllipsize(TextUtils.TruncateAt.END);
        view.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        view.setBackground(Tone.box(Tone.containerHigh(), dp(24), dp(0.5f)));
        touch(view);
        view.setPadding(dp(24), dp(17), dp(24), dp(17));
        view.setOnClickListener(click);
        if (hold != null) {
            view.setOnLongClickListener(hold);
        }
        return view;
    }

    /** Capsules arrive one after another, each from under the one before it. */
    private void spread(ArrayList<View> made) {
        pills.removeAllViews();
        pills.setOrientation(LinearLayout.VERTICAL);
        pills.setGravity(Gravity.END);
        shade.setVisibility(View.VISIBLE);
        pills.setVisibility(View.VISIBLE);
        spread = true;
        blob.open(1f);
        for (int i = 0; i < made.size(); i++) {
            View one = made.get(i);
            LinearLayout.LayoutParams params = one.getLayoutParams() == null
                ? new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT)
                : (LinearLayout.LayoutParams) one.getLayoutParams();
            params.topMargin = dp(7);
            pills.addView(one, params);
            one.setAlpha(0f);
            one.setTranslationY(dp(26));
            one.setScaleX(0.9f);
            one.animate().alpha(1f).translationY(0f).scaleX(1f)
                .setStartDelay((made.size() - 1 - i) * 26)
                .setDuration(190)
                .setInterpolator(new DecelerateInterpolator(1.8f)).start();
        }
    }

    private void calm() {
        spread = false;
        blob.open(0f);
        pills.setVisibility(View.GONE);
        pills.removeAllViews();
        shade.setVisibility(View.GONE);
    }

    private void listMenu() {
        dropPick();
        ArrayList<View> made = new ArrayList<View>();
        made.add(pill(Words.s("new_tab"), null, Tone.onSurface(), true,
            new View.OnClickListener() {
                public void onClick(View v) {
                    calm();
                    shut();
                    open(home);
                    field.requestFocus();
                    showKeys();
                }
            }, null));
        made.add(pill(Words.s("veiled_tab"), null, Tone.onSurface(), true,
            new View.OnClickListener() {
                public void onClick(View v) {
                    calm();
                    shut();
                    openVeiled();
                    field.requestFocus();
                    showKeys();
                }
            }, null));
        /* The tabs have their door already: the counter in the corner. */
        WebView front = web();
        boolean already = front != null && front.getUrl() != null
            && Marks.marked(this, front.getUrl());
        made.add(pill(Words.s(already ? "remove_bookmark" : "add_bookmark"), null,
            Tone.onSurface(), true,
            new View.OnClickListener() {
                public void onClick(View v) {
                    WebView view = web();
                    if (view != null && view.getUrl() != null) {
                        Marks.mark(Main.this, view.getUrl(), titleOf(view), said);
                    }
                    calm();
                }
            }, null));
        made.add(pill(Words.s("read"), null, Tone.onSurface(), true,
            new View.OnClickListener() {
                public void onClick(View v) {
                    calm();
                    readPage();
                }
            }, null));
        made.add(pill(Words.s("find_page"), null, Tone.onSurface(), true,
            new View.OnClickListener() {
                public void onClick(View v) {
                    startHunt();
                }
            }, null));
        made.add(pill(web() != null && Boolean.TRUE.equals(web().getTag())
            ? Words.s("mobile") : Words.s("desktop"), null, Tone.onSurface(), true,
            new View.OnClickListener() {
                public void onClick(View v) {
                    calm();
                    desk(web());
                }
            }, null));
        made.add(pill(Words.s("share"), null, Tone.onSurface(), true,
            new View.OnClickListener() {
                public void onClick(View v) {
                    share();
                }
            }, null));
        made.add(pill(Words.s(turnings.containsKey(web()) ? "own_words" : "translate_page"),
            null, Tone.onSurface(), true,
            new View.OnClickListener() {
                public void onClick(View v) {
                    calm();
                    shut();
                    turnPage(null);
                }
            }, null));
        made.add(pill(Words.s("to_home"), null, Tone.onSurface(), true,
            new View.OnClickListener() {
                public void onClick(View v) {
                    calm();
                    shut();
                    toHome(web());
                }
            }, null));
        made.add(pill(Words.s("print"), null, Tone.onSurface(), true,
            new View.OnClickListener() {
                public void onClick(View v) {
                    calm();
                    print();
                }
            }, null));
        made.add(pill(Words.s("settings"), null, Tone.onSurface(), true,
            new View.OnClickListener() {
                public void onClick(View v) {
                    calm();
                    settings();
                }
            }, null));
        spread(made);
    }

    /**
     * A finger held on a link or a picture. The engine says what lies under
     * it; anything else — words, a field, bare page — is left to the engine,
     * which picks words out there. A picture inside a link carries two
     * addresses, and the engine hands over the link's one only on request.
     *
     * A link keeps the gesture for the engine, because its words are words
     * like any others and must be pickable. The link's own actions ride in
     * the menu of picked words instead. A link with nothing to pick — a
     * drawn button, an icon, words the page forbids picking — never raises
     * that menu, so after a beat the list of the link comes up in its place.
     */
    private boolean held(WebView view) {
        if (view != web() || open() || spread) {
            return false;
        }
        WebView.HitTestResult under = view.getHitTestResult();
        if (under == null) {
            return false;
        }
        final String extra = under.getExtra();
        switch (under.getType()) {
            case WebView.HitTestResult.SRC_ANCHOR_TYPE:
                if (!reachable(extra)) {
                    return false;
                }
                heldLink = extra;
                heldAt = SystemClock.uptimeMillis();
                view.postDelayed(new Runnable() {
                    public void run() {
                        if (picking == null && !spread && extra.equals(heldLink)) {
                            heldLink = null;
                            heldMenu(extra, null);
                        }
                    }
                }, 500);
                return false;
            case WebView.HitTestResult.IMAGE_TYPE:
                if (extra == null || extra.length() == 0) {
                    return false;
                }
                heldMenu(null, extra);
                return true;
            case WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE: {
                Message question = new Handler(Looper.getMainLooper()) {
                    @Override
                    public void handleMessage(Message answer) {
                        String link = answer.getData().getString("url");
                        heldMenu(reachable(link) ? link : null, extra);
                    }
                }.obtainMessage();
                view.requestFocusNodeHref(question);
                return true;
            }
            default:
                return false;
        }
    }

    /** An address a tab can go to. A script dressed as a link is not one. */
    private boolean reachable(String url) {
        return url != null && (url.startsWith("http://") || url.startsWith("https://"));
    }

    /**
     * What can be done with what is held, in the words of the menu. The
     * address stands on top, unpressable: before anything is opened, copied
     * or sent, you see where it leads.
     */
    private void heldMenu(final String link, final String image) {
        if (link == null && image == null) {
            return;
        }
        final String shown = link != null ? link : image;
        ArrayList<View> made = new ArrayList<View>();
        TextView where = pill(bare(shown), null, Tone.faint(), false, null, null);
        where.setClickable(false);
        where.setLongClickable(false);
        where.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        made.add(where);

        if (link != null) {
            made.add(pill(Words.s("open_new_tab"), null, Tone.onSurface(), true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        calm();
                        behind(link);
                    }
                }, null));
            made.add(pill(Words.s("open_veiled"), null, Tone.onSurface(), true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        calm();
                        veiledWith(link);
                    }
                }, null));
        } else if (reachable(image)) {
            made.add(pill(Words.s("open_image"), null, Tone.onSurface(), true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        calm();
                        open(image);
                    }
                }, null));
        }
        made.add(pill(Words.s("copy_link"), null, Tone.onSurface(), true,
            new View.OnClickListener() {
                public void onClick(View v) {
                    calm();
                    clip(shown);
                }
            }, null));
        made.add(pill(Words.s("share"), null, Tone.onSurface(), true,
            new View.OnClickListener() {
                public void onClick(View v) {
                    calm();
                    send(shown);
                }
            }, null));
        if (image != null) {
            made.add(pill(Words.s("save_image"), null, Tone.onSurface(), true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        calm();
                        keepImage(image);
                    }
                }, null));
        }
        Trace.note("held " + (link != null ? "link" : "") + (image != null ? " picture" : ""));
        spread(made);
    }

    /** An address as a person reads it: no scheme, no leading www. */
    private String bare(String url) {
        String out = url;
        int cut = out.indexOf("://");
        if (cut > 0 && cut < 8) {
            out = out.substring(cut + 3);
        }
        if (out.startsWith("www.")) {
            out = out.substring(4);
        }
        return out;
    }

    /**
     * A new tab that loads behind the one you are reading, so the reading is
     * not broken off; the counter in the corner and a short flash say it is
     * there.
     */
    private void behind(String url) {
        WebView view = make();
        view.setVisibility(View.GONE);
        /* A link out of a translated page is read in translation too. */
        if (readIn.containsKey(web())) {
            readIn.put(view, readIn.get(web()));
        }
        tabs.add(view);
        view.loadUrl(url);
        Trace.note("tab behind, tabs " + tabs.size());
        paint();
    }

    private void clip(String text) {
        android.content.ClipboardManager board =
            (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (board != null) {
            board.setPrimaryClip(android.content.ClipData.newPlainText("text", text));
            if (Build.VERSION.SDK_INT < 33) {
                flash(Glyph.SETTINGS, Words.s("copy"));
            }
        }
    }

    private void send(String text) {
        Intent out = new Intent(Intent.ACTION_SEND);
        out.setType("text/plain");
        out.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(out, Words.s("share")));
    }

    /**
     * A picture goes the way any download goes, with the page's own cookies.
     * Its type is guessed from the address; an address that names none is
     * taken for a photograph, which is what a nameless picture on a page
     * almost always is, and what a gallery reads regardless.
     */
    private void keepImage(String url) {
        if (url.startsWith("blob:") || url.startsWith("data:")) {
            unaddressed(url, null, "");
            return;
        }
        if (!reachable(url)) {
            flash(Glyph.SETTINGS, Words.s("no_file"));
            return;
        }
        String ending = MimeTypeMap.getFileExtensionFromUrl(url);
        String kind = ending == null || ending.length() == 0 ? null
            : MimeTypeMap.getSingleton().getMimeTypeFromExtension(
                ending.toLowerCase(java.util.Locale.ROOT));
        WebView view = web();
        String agent = view == null ? "" : view.getSettings().getUserAgentString();
        fetchFile(url, agent, null, kind != null ? kind : "image/jpeg");
    }

    private void listTabs() {
        ArrayList<View> made = new ArrayList<View>();
        for (int i = 0; i < tabs.size(); i++) {
            made.add(card(i));
        }
        if (tabs.size() > 1) {
            made.add(pill(Words.s("close_all"), null, Tone.faint(), true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        while (tabs.size() > 1) {
                            drop(tabs.size() - 1);
                        }
                        drop(0);
                        calm();
                    }
                }, null));
        }
        spread(made);
    }

    /** One open tab: its face, its title, its host — in the shape of the field. */
    private View card(final int index) {
        WebView view = tabs.get(index);
        boolean here = index == live;

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        boolean veil = isVeiled(view);
        /* A veiled tab wears the accent as an outline instead of a filled
           face: the same shape, said more quietly. */
        row.setBackground(veil
            ? Tone.box(here ? Tone.containerHigh() : Tone.surface(), dp(32), dp(1.5f),
                Tone.primary())
            : Tone.box(here ? Tone.containerHigh() : Tone.container(), dp(32), dp(0.5f)));
        touch(row);
        row.setPadding(dp(16), dp(12), dp(22), dp(12));
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                live = index;
                face();
                shut();
                calm();
            }
        });
        row.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                drop(index);
                listTabs();
                return true;
            }
        });
        row.setOnTouchListener(new View.OnTouchListener() {
            private float began;
            private boolean moving;

            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        began = event.getRawX();
                        moving = false;
                        return false;
                    case MotionEvent.ACTION_MOVE: {
                        float moved = event.getRawX() - began;
                        if (!moving && Math.abs(moved) < dp(12)) {
                            return false;
                        }
                        moving = true;
                        v.getParent().requestDisallowInterceptTouchEvent(true);
                        v.setTranslationX(moved);
                        float wide = Math.max(1, v.getWidth());
                        v.setAlpha(Math.max(0.15f, 1f - Math.abs(moved) / wide));
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL: {
                        if (!moving) {
                            return false;
                        }
                        float gone = v.getTranslationX();
                        float wide = Math.max(1, v.getWidth());
                        if (Math.abs(gone) > wide * 0.32f) {
                            v.animate().translationX(gone > 0 ? wide : -wide)
                                .alpha(0f).setDuration(150).start();
                            v.postDelayed(new Runnable() {
                                public void run() {
                                    drop(index);
                                    listTabs();
                                }
                            }, 150);
                        } else {
                            v.animate().translationX(0f).alpha(1f).setDuration(150).start();
                        }
                        moving = false;
                        return true;
                    }
                    default:
                        return false;
                }
            }
        });

        android.graphics.Bitmap icon = view.getFavicon();
        if (icon != null) {
            ImageView face = new ImageView(this);
            face.setImageBitmap(icon);
            if (veil) {
                face.setAlpha(0.35f);
            }
            LinearLayout.LayoutParams iconParams =
                new LinearLayout.LayoutParams(dp(26), dp(26));
            iconParams.rightMargin = dp(14);
            row.addView(face, iconParams);
        } else {
            String where = hostOf(view);
            TextView plate = new TextView(this);
            plate.setText(veil ? "" : (where.length() > 0
                ? where.substring(0, 1).toUpperCase() : "?"));
            if (veil) {
                veilMark(plate, true);
                plate.setCompoundDrawablePadding(0);
                plate.setPadding(dp(3), dp(3), 0, 0);
            }
            plate.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(14f));
            plate.setTextColor(Tone.onAccent());
            plate.setGravity(Gravity.CENTER);
            plate.setBackground(veil
                ? Tone.box(Tone.surface(), dp(13), dp(1.5f), Tone.primary())
                : Tone.box(Tone.primary(), dp(13), 0f));
            LinearLayout.LayoutParams plateParams =
                new LinearLayout.LayoutParams(dp(26), dp(26));
            plateParams.rightMargin = dp(14);
            row.addView(plate, plateParams);
        }

        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(0, 0, dp(10), 0);

        TextView title = new TextView(this);
        title.setText(titleOf(view));
        title.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(17f));
        title.setTextColor(here ? Tone.primary() : Tone.onSurface());
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        words.addView(title);

        TextView where = new TextView(this);
        where.setText(hostOf(view));
        where.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(12f));
        where.setTextColor(Tone.faint());
        where.setSingleLine(true);
        where.setEllipsize(TextUtils.TruncateAt.END);
        words.addView(where);

        row.addView(words, new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView shut = new TextView(this);
        shut.setText("\u00D7");
        shut.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(20f));
        shut.setTextColor(Tone.onVariant());
        shut.setGravity(Gravity.CENTER);
        shut.setBackground(Tone.box(Tone.containerHigh(), dp(22), dp(0.5f)));
        touch(shut);
        shut.setWidth(dp(44));
        shut.setHeight(dp(44));
        shut.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                drop(index);
                listTabs();
            }
        });
        row.addView(shut);

        row.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private void share() {
        WebView view = web();
        String url = view == null ? null : view.getUrl();
        if (url == null) {
            return;
        }
        Intent out = new Intent(Intent.ACTION_SEND);
        out.setType("text/plain");
        out.putExtra(Intent.EXTRA_TEXT, url);
        calm();
        startActivity(Intent.createChooser(out, Words.s("share")));
    }

    // --------------------------------------------------------------- settings

    /** Drawn on the next turn of the loop: never from inside a navigation call. */
    /**
     * A screen the browser draws for itself is not a place you travelled to,
     * so it is kept out of the tab entirely: its own surface, its own short
     * history, and the page underneath is left exactly where it was.
     */
    private WebView panel() {
        if (panel != null) {
            return panel;
        }
        /* Our night skin, not the platform's bare theme: the bare one hands
           the fields on our screens its own teal handles. */
        panel = new WebView(new ContextThemeWrapper(this, R.style.Night));
        thumb(panel);
        WebSettings settings = panel.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(false);
        panel.setBackgroundColor(Tone.surface());
        panel.setWebViewClient(new WebViewClient() {
        @Override
        public boolean onRenderProcessGone(WebView view,
                android.webkit.RenderProcessGoneDetail detail) {
            fallen();
            return true;
        }

            @Override
            public void onPageFinished(WebView view, String url) {
                final int back = kept;
                kept = 0;
                if (back > 0) {
                    view.postDelayed(new Runnable() {
                        public void run() {
                            view.scrollTo(0, back);
                        }
                    }, 40);
                }
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri where = request.getUrl();
                if ("nixie".equals(where.getScheme())) {
                    return spoken(where);
                }
                shut();
                go(where.toString());
                return true;
            }

            /** Pages of the open document, drawn when the reader asks for them. */
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view,
                    WebResourceRequest request) {
                Uri where = request.getUrl();
                if (!"https".equals(where.getScheme())
                    || !"nixie.invalid".equals(where.getHost())) {
                    return null;
                }
                return leafShot(where);
            }
        });
        stage.addView(panel, stage.indexOfChild(shade), cover());
        return panel;
    }

    /**
     * A screen of ours never stacks. Walking to one already visited cuts the
     * trail back to it instead of laying another copy on top — which is what
     * made going back land on yesterday's colours.
     */
    private void show(final String html, final String at) {
        ask.answer(false);
        String key = at.replace("nixie://", "").replace("/", "");
        Trace.note("screen " + key + "  trail " + trail);
        if (!"leaf".equals(key)) {
            closeLeaf();
        }
        dropPick();
        /* Drawing the same screen again keeps the place you had scrolled to. */
        kept = panel != null && !trail.isEmpty()
            && trail.get(trail.size() - 1).equals(key) ? panel.getScrollY() : 0;
        int seen = trail.indexOf(key);
        if (seen >= 0) {
            while (trail.size() > seen + 1) {
                trail.remove(trail.size() - 1);
            }
        } else {
            trail.add(key);
        }
        final WebView sheet = panel();
        /* Only a document may be pinched larger; our own screens keep their size. */
        WebSettings pinch = sheet.getSettings();
        boolean reading = "leaf".equals(key) || "text".equals(key);
        pinch.setSupportZoom(reading);
        pinch.setBuiltInZoomControls(reading);
        pinch.setDisplayZoomControls(false);
        sheet.post(new Runnable() {
            public void run() {
                sheet.loadDataWithBaseURL(at, html, "text/html", "UTF-8", at);
                sheet.clearHistory();
            }
        });
        if (sheet.getVisibility() != View.VISIBLE) {
            sheet.setVisibility(View.VISIBLE);
            sheet.setAlpha(0f);
            sheet.animate().alpha(1f).setDuration(140).start();
        }
        paint();
    }

    /** Choosing who answers also moves the house a new tab opens at. */
    private void choose(String template) {
        search = template.trim();
        Keep.saveSearch(this, search);
        Trace.note("saved engine " + search);
        Board.wake(this);
        try {
            Uri where = Uri.parse(search);
            String at = where.getScheme() + "://" + where.getHost() + "/";
            home = at;
            Keep.saveHome(this, at);
        } catch (Exception broken) {
            // a pattern without a host leaves the old house standing
        }
    }

    /** Every screen is drawn afresh, so it always wears today's palette. */
    private void draw(String key) {
        if ("look".equals(key)) {
            look();
        } else if ("engines".equals(key)) {
            engineList();
        } else if ("shelves".equals(key)) {
            shelvesPage();
        } else if ("marks".equals(key)) {
            marksPage();
        } else if ("trail".equals(key)) {
            trailPage();
        } else if ("tongue".equals(key)) {
            wordsPage();
        } else if ("place".equals(key)) {
            placePage();
        } else if ("bench".equals(key)) {
            benchPage();
        } else if ("source".equals(key)) {
            sourcePage();
        } else if ("site".equals(key)) {
            sitePage();
        } else if ("media".equals(key)) {
            mediaPage();
        } else if ("help".equals(key)) {
            helpPage();
        } else if ("grabs".equals(key)) {
            grabsPage();
        } else if ("jar".equals(key)) {
            jarPage();
        } else if ("carry".equals(key)) {
            carryPage();
        } else if ("homes".equals(key)) {
            homesPage();
        } else if ("turn".equals(key)) {
            turnScreen("");
        } else if ("leaf".equals(key) && leafAt != null) {
            readLeaf(leafAt, leafName, leafKey);
        } else if ("text".equals(key) && textAt != null) {
            readText(textAt, textName, textKind, textKey);
        } else if ("weather".equals(key)) {
            skyPage();
        } else if ("skin".equals(key)) {
            skinPage();
        } else if ("trace".equals(key)) {
            logPage();
        } else if ("notes".equals(key)) {
            show(Page.notice(asset("notices.txt").trim(), Trace.write(), Trace.fall(this)),
                "nixie://notes/");
        } else {
            settings();
        }
    }

    private void shut() {
        closeLeaf();
        trail.clear();
        if (panel != null) {
            panel.setVisibility(View.GONE);
        }
        paint();
    }

    private boolean open() {
        return panel != null && panel.getVisibility() == View.VISIBLE;
    }

    /** Name, pattern — one engine to a line, all of them in the package. */
    private ArrayList<String[]> engines() {
        ArrayList<String[]> list = new ArrayList<String[]>();
        String[] lines = asset("engines.txt").split("\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            int cut = line.indexOf('\t');
            if (cut > 0) {
                list.add(new String[] {line.substring(0, cut).trim(),
                    line.substring(cut + 1).trim()});
            }
        }
        return list;
    }

    /** What to call the screen that is in front of you. */
    private String named(String key) {
        if ("look".equals(key)) {
            return Words.s("look");
        }
        if ("engines".equals(key)) {
            return Words.s("search");
        }
        if ("marks".equals(key)) {
            return Words.s("bookmarks");
        }
        if ("shelves".equals(key)) {
            return Words.s("shelves");
        }
        if ("trail".equals(key)) {
            return Words.s("recent");
        }
        if ("tongue".equals(key)) {
            return Words.s("language");
        }
        if ("skin".equals(key)) {
            return Words.s("widget");
        }
        if ("weather".equals(key)) {
            return Words.s("weather");
        }
        if ("source".equals(key)) {
            return Words.s("source");
        }
        if ("bench".equals(key)) {
            return Words.s("bench");
        }
        if ("media".equals(key)) {
            return Words.s("media");
        }
        if ("help".equals(key)) {
            return Words.s("help");
        }
        if ("grabs".equals(key)) {
            return Words.s("downloads");
        }
        if ("jar".equals(key)) {
            return Words.s("cookies");
        }
        if ("carry".equals(key)) {
            return Words.s("carry");
        }
        if ("homes".equals(key)) {
            return Words.s("home_pages");
        }
        if ("turn".equals(key)) {
            return Words.s("translation");
        }
        if ("leaf".equals(key)) {
            return leafName;
        }
        if ("text".equals(key)) {
            return textName;
        }
        if ("site".equals(key)) {
            return Words.s("site");
        }
        if ("place".equals(key)) {
            return Words.s("place");
        }
        if ("notes".equals(key)) {
            return Words.s("inside");
        }
        if ("trace".equals(key)) {
            return Words.s("log");
        }
        return Words.s("settings");
    }

    private String named() {
        ArrayList<String[]> list = engines();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i)[1].equals(search)) {
                return list.get(i)[0];
            }
        }
        return shortOf(search);
    }

    private void engineList() {
        show(Page.engines(engines(), search, search), "nixie://engines/");
    }

    private void settings() {
        ArrayList<String> pages = homes();
        String homeLine = pages.isEmpty() ? Words.s("home_what")
            : (pages.size() > 1 ? pages.size() + " \u00B7 " + shortOf(pages.get(0))
                : shortOf(pages.get(0)));
        show(Page.settings(named(), homeLine, Marks.marks(this).size(), seen().size(),
            Pile.list(this).size(),
            Sky.clock(), Sky.today(), Sky.charge(this), Sky.degrees(), Sky.sky(),
            Trace.size(), Words.s("turn_what")),
            "nixie://settings/");
        /* The sky is asked for, but the page is not drawn again when the
           answer lands: a list that jumps back to the top under the thumb is
           worse than a temperature a minute old. */
        Sky.ask(aimed("weather.txt"), null);
    }

    private void marksPage() {
        ArrayList<String[]> all = Marks.marks(this);
        ArrayList<String[]> shown = new ArrayList<String[]>();
        ArrayList<String[]> shelves = Shelf.all(this);
        String words = "";
        for (int i = 0; i < shelves.size(); i++) {
            if (shelves.get(i)[0].equals(shelf)) {
                words = shelves.get(i)[1];
            }
        }
        for (int i = 0; i < all.size(); i++) {
            String[] row = all.get(i);
            if (shelf.length() == 0
                || Shelf.holds(words, row[0], row[1], row.length > 2 ? row[2] : "")) {
                shown.add(row);
            }
        }
        show(Page.marks(faced(shown), shelves, shelf, Marks.marks(this).size()),
            "nixie://marks/");
    }

    private void shelvesPage() {
        show(Page.shelves(Shelf.all(this)), "nixie://shelves/");
    }

    /** The template with the place put in: one file, any number of places. */
    private String aimed(String file) {
        String[] here = Keep.here(this);
        Sky.place(here[0]);
        if (here[0].length() == 0 || here[1].length() == 0) {
            return "";
        }
        return asset(file).trim().replace("%lat", here[1]).replace("%lon", here[2]);
    }

    private boolean placed() {
        return Keep.here(this)[0].length() > 0;
    }

    /**
     * The first time the weather is opened without a place, the phone is
     * asked where it stands; nothing is looked up until it answers, and
     * nothing is assumed about which town that might be.
     */
    private void needPlace() {
        if (placed()) {
            return;
        }
        if (allowed()) {
            standing();
        } else {
            requestPermissions(new String[] {
                android.Manifest.permission.ACCESS_COARSE_LOCATION}, WHERE);
        }
    }

    /**
     * The word a page uses about itself: the section of an article, the type
     * it declares. Asked of the page directly, answered back to us, and never
     * handed to anyone: no object is exposed to the web for this.
     */
    /**
     * A file the page offers. The system's own downloader carries it: it
     * survives the application being closed, shows its own progress, and puts
     * the file where the phone keeps files.
     */
    private void fetchFile(String url, String agent, String shape, String kind) {
        Trace.note("download " + url);
        Vault.note(this, shortOf(url), Words.en("save"), true);
        if (url != null && (url.startsWith("blob:") || url.startsWith("data:"))) {
            unaddressed(url, shape, kind);
            return;
        }
        try {
            DownloadManager.Request ask = new DownloadManager.Request(Uri.parse(url));
            String name = URLUtil.guessFileName(url, shape, kind);
            ask.setMimeType(kind);
            ask.addRequestHeader("User-Agent", agent);
            String biscuits = CookieManager.getInstance().getCookie(url);
            if (biscuits != null) {
                ask.addRequestHeader("Cookie", biscuits);
            }
            ask.setTitle(name);
            ask.setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            String shelf = Haul.shelf(kind, name);
            ask.setDestinationInExternalPublicDir(shelf, "Nixie/" + name);
            DownloadManager keeper = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            long id = keeper.enqueue(ask);
            if (isPdf(kind, name) || readable(kind, name)) {
                readWhenDone.add(id);
            }
            Trace.note("download into " + shelf);
        } catch (Exception broken) {
            Trace.note("download failed " + broken);
            flash(Glyph.SETTINGS, Words.s("no_file"));
        }
    }

    /**
     * A file with no address of its own: bytes the page made, or bytes the
     * address carries. The downloader cannot take them, so they are taken
     * by hand and written to the same folders the downloader would use.
     */
    private void unaddressed(String url, String shape, String kind) {
        String name;
        boolean named = shape != null && shape.toLowerCase(java.util.Locale.ROOT)
            .contains("filename");
        if (named) {
            name = URLUtil.guessFileName(url, shape, kind);
        } else {
            name = "nixie-" + new java.text.SimpleDateFormat("yyyyMMdd-HHmmss",
                java.util.Locale.ROOT).format(new java.util.Date());
        }
        Haul.Done after = new Haul.Done() {
            public void landed(String file, boolean ok) {
                flash(Glyph.SETTINGS, ok ? file : Words.s("no_file"));
            }
        };
        if (url.startsWith("data:")) {
            Haul.fromItself(this, url, name, after);
            return;
        }
        WebView page = web();
        if (page == null) {
            flash(Glyph.SETTINGS, Words.s("no_file"));
            return;
        }
        Trace.note("taking a file out of the page");
        Haul.fromPage(this, page, url, kind, name, after);
    }

    /**
     * The friction switch. Not an ad blocker: it takes away the hooks a page
     * uses to keep you — video that starts itself, bars that follow the eye,
     * motion that never settles. The script decides for itself whether the
     * document in front has already been calmed, so the many finished-page
     * reports one document produces act only once.
     */
    private void settle(WebView view) {
        if (!calm) {
            return;
        }
        view.evaluateJavascript(asset("calm.js"), new ValueCallback<String>() {
            public void onReceiveValue(String pinned) {
                /* Only what was done is worth a line; a quiet page is not news. */
                if (pinned != null && !"-1".equals(pinned) && !"0".equals(pinned)) {
                    Trace.note("calm, bars pinned " + pinned);
                }
            }
        });
    }

    /**
     * The window is asked for a floating bar. When the words were picked in
     * the page in front, our own bar answers; a field of ours, a screen of
     * ours, or a field inside the page keeps the system's bar, which alone
     * knows how to cut and paste there. If our bar cannot be set up, or has
     * failed once, the system's bar answers from then on.
     */
    @Override
    public android.view.ActionMode onWindowStartingActionMode(
            android.view.ActionMode.Callback callback, int type) {
        pageSelecting = type == android.view.ActionMode.TYPE_FLOATING && selectingPage();
        if (!pageSelecting || Grip.failed()
            || !(callback instanceof android.view.ActionMode.Callback2)) {
            return super.onWindowStartingActionMode(callback, type);
        }
        try {
            Grip grip = new Grip(this, web(), (android.view.ActionMode.Callback2) callback,
                stage);
            if (grip.begin()) {
                return grip;
            }
            Trace.note("engine declined a bar");
        } catch (RuntimeException broken) {
            Grip.fail();
            Trace.note("own selection bar failed, system bar from now on "
                + broken.getClass().getSimpleName());
        }
        return super.onWindowStartingActionMode(callback, type);
    }

    /** Words are being picked in the page itself, not in a field or a screen of ours. */
    private boolean selectingPage() {
        WebView page = web();
        if (page == null || open()) {
            return false;
        }
        if (field.hasFocus() || needle.hasFocus() || ask.typing()) {
            return false;
        }
        WebView.HitTestResult under = page.getHitTestResult();
        return under == null || under.getType() != WebView.HitTestResult.EDIT_TEXT_TYPE;
    }

    /**
     * What you can do with words you have picked out of a page. The words
     * come from the dictionary and translate with everything else; our own
     * bar shows them in our capsules, and the system's bar, when it has to
     * stand in, carries the same words in the same order. Anywhere else —
     * our fields, fields in the page — the system's menu is left whole.
     */
    @Override
    public void onActionModeStarted(android.view.ActionMode mode) {
        picking = mode;
        if (pageSelecting) {
            ArrayList<String> words = new ArrayList<String>();
            ArrayList<Runnable> acts = new ArrayList<Runnable>();
            int ours = picks(mode, words, acts);
            if (mode instanceof Grip) {
                try {
                    ((Grip) mode).show(words, acts, ours);
                } catch (RuntimeException broken) {
                    /* The words are still picked; the next picking gets the
                       system's bar. */
                    Grip.fail();
                    Trace.note("own selection bar would not show "
                        + broken.getClass().getSimpleName());
                    mode.finish();
                }
            } else if (mode.getMenu() != null) {
                android.view.Menu menu = mode.getMenu();
                menu.clear();
                for (int i = 0; i < words.size(); i++) {
                    final Runnable act = acts.get(i);
                    menu.add(0, 200 + i, i, words.get(i)).setOnMenuItemClickListener(
                        new android.view.MenuItem.OnMenuItemClickListener() {
                            public boolean onMenuItemClick(android.view.MenuItem one) {
                                act.run();
                                return true;
                            }
                        });
                }
            }
        }
        super.onActionModeStarted(mode);
    }

    /** The words of the bar and what each one does, in the order they stand. */
    private int picks(final android.view.ActionMode mode, ArrayList<String> words,
                      ArrayList<Runnable> acts) {
        if (heldLink != null && SystemClock.uptimeMillis() - heldAt > 1500) {
            heldLink = null;
        }
        final String link = heldLink;
        words.add(Words.s("copy"));
        acts.add(picker(1, mode));
        if (link != null) {
            words.add(Words.s("open_new_tab"));
            acts.add(new Runnable() {
                public void run() {
                    behind(link);
                    mode.finish();
                }
            });
            words.add(Words.s("open_veiled"));
            acts.add(new Runnable() {
                public void run() {
                    veiledWith(link);
                    mode.finish();
                }
            });
            words.add(Words.s("copy_link"));
            acts.add(new Runnable() {
                public void run() {
                    clip(link);
                    mode.finish();
                }
            });
        }
        words.add(Words.s("all_text"));
        acts.add(picker(2, mode));
        words.add(Words.s("look_up"));
        acts.add(picker(4, mode));
        words.add(Words.s("find_page"));
        acts.add(picker(5, mode));
        words.add(Words.s("share"));
        acts.add(picker(3, mode));
        int ours = words.size();
        others(mode, words, acts);
        return ours;
    }

    /**
     * The applications that asked the system to be offered picked text.
     *
     * They are not ours and not the engine's: a reader, a translator, an
     * assistant. Clearing the menu wiped them out, which is why they were
     * missing. Now they are asked for by name and put back.
     */
    private void others(final android.view.ActionMode mode, ArrayList<String> words,
                        ArrayList<Runnable> acts) {
        try {
            android.content.pm.PackageManager known = getPackageManager();
            Intent probe = new Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain");
            java.util.List<android.content.pm.ResolveInfo> apps =
                known.queryIntentActivities(probe, 0);
            for (int i = 0; i < apps.size(); i++) {
                final android.content.pm.ResolveInfo one = apps.get(i);
                if (getPackageName().equals(one.activityInfo.packageName)) {
                    continue;
                }
                words.add(String.valueOf(one.loadLabel(known)));
                acts.add(new Runnable() {
                    public void run() {
                        handOver(one, mode);
                    }
                });
            }
            Trace.note("selection helpers " + apps.size());
        } catch (Exception broken) {
            Trace.note("no selection helpers " + broken);
        }
    }

    private void handOver(final android.content.pm.ResolveInfo who,
                          final android.view.ActionMode mode) {
        WebView page = web();
        if (page == null) {
            return;
        }
        page.evaluateJavascript("window.getSelection().toString()",
            new ValueCallback<String>() {
                public void onReceiveValue(String answer) {
                    String text = unquote(answer);
                    if (text.length() > 0) {
                        try {
                            Intent out = new Intent(Intent.ACTION_PROCESS_TEXT);
                            out.setType("text/plain");
                            out.setClassName(who.activityInfo.packageName,
                                who.activityInfo.name);
                            out.putExtra(Intent.EXTRA_PROCESS_TEXT, text);
                            out.putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true);
                            startActivity(out);
                        } catch (Exception broken) {
                            Trace.note("hand over failed " + broken);
                        }
                    }
                    mode.finish();
                }
            });
    }

    @Override
    public void onActionModeFinished(android.view.ActionMode mode) {
        super.onActionModeFinished(mode);
        picking = null;
        heldLink = null;
    }

    /**
     * Words picked in a page belong to that page. When a screen of ours comes
     * over it, the bar and the handles have nothing left to point at, and they
     * hang there as somebody else's furniture.
     */
    private void dropPick() {
        if (picking != null) {
            try {
                picking.finish();
            } catch (Exception broken) {
                Trace.note("selection will not end");
            }
            picking = null;
        }
        WebView view = web();
        if (view != null) {
            view.clearFocus();
            view.evaluateJavascript("(function(){try{window.getSelection()"
                + ".removeAllRanges()}catch(e){}})()", null);
        }
    }

    /** One of the page's own actions on picked words: copy, all, look up, find, share. */
    private Runnable picker(final int what, final android.view.ActionMode mode) {
        return new Runnable() {
            public void run() {
                final WebView page = web();
                if (page == null) {
                    mode.finish();
                    return;
                }
                if (what == 2) {
                    page.evaluateJavascript("window.getSelection()"
                        + ".selectAllChildren(document.body)", null);
                    return;
                }
                page.evaluateJavascript("window.getSelection().toString()",
                    new ValueCallback<String>() {
                        public void onReceiveValue(String answer) {
                            picked(what, unquote(answer));
                            mode.finish();
                        }
                    });
            }
        };
    }

    /** The engine hands back a quoted, escaped string; this is the text itself. */
    private String unquote(String answer) {
        if (answer == null) {
            return "";
        }
        String text = answer.trim();
        /* The engine answers in JSON; a real reader decodes every escape,
           including the ones it uses for angle brackets. */
        try {
            return new org.json.JSONArray("[" + text + "]").optString(0, "");
        } catch (org.json.JSONException broken) {
            // not a JSON string after all: fall through to the plain way
        }
        if (text.startsWith("\"") && text.endsWith("\"") && text.length() > 1) {
            text = text.substring(1, text.length() - 1);
        }
        return text.replace("\\n", "\n").replace("\\t", " ")
            .replace("\\\"", "\"").replace("\\\\", "\\");
    }

    private void picked(int what, String text) {
        if (text.length() == 0) {
            return;
        }
        Trace.note("picked " + what + " " + text.length() + " chars");
        if (what == 1) {
            clip(text);
        } else if (what == 3) {
            send(text);
        } else if (what == 4) {
            calm();
            open(home);
            go(text);
        } else if (what == 5) {
            startHunt();
            needle.setText(text.length() > 60 ? text.substring(0, 60) : text);
        }
    }

    /**
     * The colour behind picked words. No call hands it out, so it is asked of
     * the page: a rule added at the end of the document, without force, so a
     * site that chose its own colour keeps it. Almost none did.
     */
    /**
     * The page told which side it is being read on, for the parts the engine
     * draws itself. Only pages that offer both sides are told anything.
     */
    /**
     * At night, on a site showing its own dark face, the words that cannot
     * be read on it are lifted until they can. Only text on a dark ground,
     * only where the contrast is short, and only the colour of the letters.
     */
    private void legible(final WebView view) {
        if (!night || Keep.dim(this)) {
            return;
        }
        view.evaluateJavascript("(" + asset("legible.js") + ")(4.0)",
            new ValueCallback<String>() {
                public void onReceiveValue(String answer) {
                    String lifted = unquote(answer);
                    if (!"0".equals(lifted) && !"-1".equals(lifted)) {
                        Trace.note("lines lifted to be read " + lifted);
                    }
                }
            });
    }

    private void sided(final WebView view) {
        boolean ask = night && !Keep.dim(this) ? true : false;
        view.evaluateJavascript("(" + asset("scheme.js") + ")('"
            + (ask ? "dark" : "light") + "')", null);
        /* What the engine tells the page about the hour, in the page's own
           words: the one number that says whether our choice reached it. */
        view.evaluateJavascript("(function(){try{return (matchMedia("
            + "'(prefers-color-scheme: dark)').matches?'dark':'light')+' '+"
            + "(getComputedStyle(document.documentElement).colorScheme||'?')}"
            + "catch(e){return '?'}})()", new ValueCallback<String>() {
                public void onReceiveValue(String answer) {
                    Trace.note("the page is told " + unquote(answer));
                }
            });
    }

    private void tint(WebView view) {
        int accent = Tone.primary();
        String wash = "rgba(" + ((accent >> 16) & 0xFF) + "," + ((accent >> 8) & 0xFF)
            + "," + (accent & 0xFF) + ",0.35)";
        view.evaluateJavascript(
            "(function(){try{var d=document;if(!d.documentElement)return;"
            + "var s=d.getElementById('xe-pick');"
            + "if(!s){s=d.createElement('style');s.id='xe-pick';"
            + "d.documentElement.appendChild(s)}"
            + "s.textContent='::selection{background:" + wash + "}"
            + "::-moz-selection{background:" + wash + "}'}catch(e){}})()", null);
    }

    /**
     * The colour words turn when you pick them. The engine draws the web's
     * selection itself and answers to no theme, but the page will take a rule
     * from us — and a page that set its own keeps it, because that is its
     * author's business.
     */
    private void paintPick(WebView view) {
        int accent = Tone.primary();
        String rgba = "rgba(" + ((accent >> 16) & 0xFF) + "," + ((accent >> 8) & 0xFF)
            + "," + (accent & 0xFF) + ",0.38)";
        view.evaluateJavascript(
            "(function(){try{var d=document;if(!d.documentElement)return;"
            + "var s=d.getElementById('xe-pick');"
            + "if(!s){s=d.createElement('style');s.id='xe-pick';"
            + "d.documentElement.appendChild(s)}"
            + "s.textContent='::selection{background:" + rgba + ";color:inherit}"
            + "::-moz-selection{background:" + rgba + ";color:inherit}'}catch(e){}})()",
            null);
    }

    private void listen(WebView view) {
        said = "";
        view.evaluateJavascript(
            "(function(){var o='';"
            + "var m=document.querySelector('meta[property=\"article:section\"]')"
            + "||document.querySelector('meta[name=\"section\"]');if(m)o+=m.content+' ';"
            + "var t=document.querySelector('meta[property=\"og:type\"]');"
            + "if(t)o+=t.content+' ';"
            + "var l=document.querySelector('script[type=\"application/ld+json\"]');"
            + "if(l){try{var j=JSON.parse(l.textContent);"
            + "if(j['@type'])o+=j['@type']+' ';"
            + "if(j.articleSection)o+=j.articleSection+' '}catch(e){}}"
            + "return o.trim()})()",
            new android.webkit.ValueCallback<String>() {
                public void onReceiveValue(String answer) {
                    if (answer == null) {
                        return;
                    }
                    said = answer.replace("\"", "").trim();
                    if (said.length() > 0) {
                        Trace.note("page says " + said);
                    }
                }
            });
    }

    private boolean allowed() {
        return checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)
            == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int mark, String[] asked, int[] answers) {
        super.onRequestPermissionsResult(mark, asked, answers);
        boolean yes = answers.length > 0 && answers[0] == PackageManager.PERMISSION_GRANTED;
        Trace.note("granted " + yes);
        if (begging != null) {
            begging.grant(yes ? begging.getResources() : new String[0]);
            begging = null;
            return;
        }
        if (waiting != null) {
            waiting.invoke(waitingFor, yes, false);
            waiting = null;
            waitingFor = null;
            return;
        }
        if (yes) {
            standing();
        }
    }

    /**
     * Where the phone last knew itself to be. One reading of what the system
     * already has, no stream of updates: the sky does not move that fast.
     */
    private void standing() {
        if (!allowed()) {
            requestPermissions(new String[] {
                android.Manifest.permission.ACCESS_COARSE_LOCATION}, WHERE);
            return;
        }
        try {
            LocationManager maps = (LocationManager) getSystemService(LOCATION_SERVICE);
            Location spot = null;
            String[] ways = {LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER,
                LocationManager.PASSIVE_PROVIDER};
            for (int i = 0; i < ways.length && spot == null; i++) {
                try {
                    spot = maps.getLastKnownLocation(ways[i]);
                } catch (Exception broken) {
                    spot = null;
                }
            }
            if (spot == null) {
                flash(Glyph.SETTINGS, Words.s("none"));
                return;
            }
            String lat = String.valueOf(Math.round(spot.getLatitude() * 100.0) / 100.0);
            String lon = String.valueOf(Math.round(spot.getLongitude() * 100.0) / 100.0);
            String name = called(spot);
            Keep.saveHere(this, name, lat, lon);
            Sky.place(name);
            Trace.note("standing at " + name + " " + lat + " " + lon);
            Board.wake(this);
            skyPage();
        } catch (Exception broken) {
            Trace.note("standing failed " + broken);
        }
    }

    /** The name of a spot, when the system can put one to it. */
    private String called(Location spot) {
        try {
            Geocoder names = new Geocoder(this, java.util.Locale.US);
            java.util.List<Address> found =
                names.getFromLocation(spot.getLatitude(), spot.getLongitude(), 1);
            if (found != null && !found.isEmpty()) {
                Address one = found.get(0);
                if (one.getLocality() != null) {
                    return one.getLocality();
                }
                if (one.getSubAdminArea() != null) {
                    return one.getSubAdminArea();
                }
                if (one.getAdminArea() != null) {
                    return one.getAdminArea();
                }
            }
        } catch (Exception broken) {
            Trace.note("no name for the spot");
        }
        return Words.s("here");
    }

    private void placePage() {
        show(Page.places(Sky.place(), finds, asking), "nixie://place/");
    }

    /**
     * The page as the server sent it, asked for again with your cookies and
     * your signature, not the shape the scripts left behind in the window.
     */
    private void sourcePage() {
        WebView view = web();
        final String url = view == null ? null : view.getUrl();
        if (url == null || url.startsWith("nixie:")) {
            return;
        }
        final String agent = view.getSettings().getUserAgentString();
        show(Page.waiting(Words.s("source")), "nixie://source/");
        new Thread(new Runnable() {
            public void run() {
                String body;
                try {
                    java.net.HttpURLConnection line =
                        (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
                    line.setConnectTimeout(8000);
                    line.setReadTimeout(8000);
                    line.setRequestProperty("User-Agent", agent);
                    String biscuits = CookieManager.getInstance().getCookie(url);
                    if (biscuits != null) {
                        line.setRequestProperty("Cookie", biscuits);
                    }
                    java.io.InputStream from = line.getInputStream();
                    java.io.ByteArrayOutputStream buffer =
                        new java.io.ByteArrayOutputStream();
                    byte[] chunk = new byte[8192];
                    int read = from.read(chunk);
                    while (read > 0 && buffer.size() < 400000) {
                        buffer.write(chunk, 0, read);
                        read = from.read(chunk);
                    }
                    from.close();
                    line.disconnect();
                    body = new String(buffer.toByteArray(), "UTF-8");
                } catch (Exception broken) {
                    body = String.valueOf(broken);
                }
                final String text = body;
                runOnUiThread(new Runnable() {
                    public void run() {
                        show(Page.source(shortOf(url), text), "nixie://source/");
                    }
                });
            }
        }).start();
    }

    /**
     * What plays on the page in front. The page is asked what it holds now,
     * and what the tab asked the network for is added, since streams show up
     * only there. Lists and stream descriptions are then read once each, off
     * the main thread, and the page is drawn again with what they said.
     */
    private void mediaPage() {
        final WebView view = web();
        final String url = view == null ? null : view.getUrl();
        final int turn = ++reelTurn;
        if (url == null || url.startsWith("nixie:") || url.startsWith("about:")) {
            show(Page.media("", new ArrayList<Reel.Find>(), false), "nixie://media/");
            return;
        }
        final String host = hostOf(view);
        final String agent = view.getSettings().getUserAgentString();
        show(Page.waiting(Words.s("media")), "nixie://media/");
        view.evaluateJavascript(asset("media.js"), new ValueCallback<String>() {
            public void onReceiveValue(String answer) {
                if (turn != reelTurn) {
                    return;
                }
                final ArrayList<Reel.Find> finds = Reel.sort(answer, Reel.heardOf(view));
                final boolean reading = Reel.unread(finds);
                Trace.note("media finds " + finds.size() + (reading ? ", reading" : ""));
                show(Page.media(host, finds, reading), "nixie://media/");
                if (!reading) {
                    return;
                }
                new Thread(new Runnable() {
                    public void run() {
                        Reel.read(finds, agent);
                        runOnUiThread(new Runnable() {
                            public void run() {
                                if (turn == reelTurn && open() && !trail.isEmpty()
                                    && "media".equals(trail.get(trail.size() - 1))) {
                                    show(Page.media(host, finds, false), "nixie://media/");
                                }
                            }
                        });
                    }
                }).start();
            }
        });
    }

    /**
     * What the browser has fetched. While something is still coming the
     * page is drawn again every second or so, and only while it is the page
     * in front; a finished list stays still under the thumb.
     */
    private void grabsPage() {
        final int turn = ++grabTurn;
        ArrayList<Pile.Got> all = Pile.list(this);
        show(Page.grabs(all), "nixie://grabs/");
        boolean moving = false;
        for (int i = 0; i < all.size(); i++) {
            moving |= all.get(i).state == Pile.RUNNING || all.get(i).state == Pile.WAITING;
        }
        if (moving) {
            stage.postDelayed(new Runnable() {
                public void run() {
                    if (turn == grabTurn && open() && !trail.isEmpty()
                        && "grabs".equals(trail.get(trail.size() - 1))) {
                        grabsPage();
                    }
                }
            }, 1200);
        }
    }

    /** What a capsule in the catalogue asked for. */
    private void grab(String what, String key) {
        if (what == null || key == null) {
            return;
        }
        Pile.Got g = Pile.find(this, key);
        if (g == null) {
            grabsPage();
            return;
        }
        Trace.note("catalogue " + what);
        if ("drop".equals(what)) {
            if (!Pile.remove(this, key)) {
                flash(Glyph.SETTINGS, Words.s("no_file"));
            }
            grabsPage();
        } else if ("again".equals(what)) {
            WebView view = web();
            String agent = view == null ? "" : view.getSettings().getUserAgentString();
            Pile.remove(this, key);
            fetchFile(g.from, agent, null, g.kind);
            grabsPage();
        } else if ("open".equals(what) && g.uri != null && isPdf(g.kind, g.name)) {
            readLeaf(g.uri, g.name, g.key);
        } else if ("open".equals(what) && g.uri != null && Scroll.kind(g.kind, g.name) != null
                && g.size <= Scroll.MOST) {
            readText(g.uri, g.name, g.kind, g.key);
        } else if (("open".equals(what) || "hand".equals(what)) && g.uri != null) {
            Intent out = new Intent(Intent.ACTION_VIEW);
            out.setDataAndType(g.uri, g.kind.length() > 0 ? g.kind : "*/*");
            out.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            handOut(out, Words.s("open_app"));
        } else if ("send".equals(what) && g.uri != null) {
            Intent out = new Intent(Intent.ACTION_SEND);
            out.setType(g.kind.length() > 0 ? g.kind : "*/*");
            out.putExtra(Intent.EXTRA_STREAM, g.uri);
            out.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            handOut(out, Words.s("share"));
        }
    }

    /**
     * The downloader says when a file has arrived. A document that a link
     * asked for opens for reading the moment it lands; everything else is
     * only noted.
     */
    private void listenForLandings() {
        landed = new android.content.BroadcastReceiver() {
            @Override
            public void onReceive(android.content.Context context, Intent intent) {
                long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L);
                if (!readWhenDone.remove(id)) {
                    return;
                }
                Pile.Got g = Pile.find(Main.this, "d" + id);
                if (g != null && g.state == Pile.READY && g.uri != null) {
                    Trace.note("document landed, reading");
                    if (isPdf(g.kind, g.name)) {
                        readLeaf(g.uri, g.name, g.key);
                    } else {
                        readText(g.uri, g.name, g.kind, g.key);
                    }
                }
            }
        };
        android.content.IntentFilter what =
            new android.content.IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(landed, what, android.content.Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(landed, what);
        }
    }

    /**
     * A download that is a text document the browser reads itself. Plain
     * text is left out: the engine shows it without downloading, so a plain
     * file that did get downloaded was meant to be kept, not read at once.
     */
    private static boolean readable(String kind, String name) {
        String k = Scroll.kind(kind, name);
        return k != null && !Scroll.PLAIN.equals(k) && !Scroll.CODE.equals(k);
    }

    private static boolean isPdf(String kind, String name) {
        return "application/pdf".equalsIgnoreCase(kind == null ? "" : kind.split(";")[0].trim())
            || (name != null && name.toLowerCase(java.util.Locale.ROOT).endsWith(".pdf"));
    }

    /**
     * Opens a document for reading. Its pages are measured off the main
     * thread; a document the phone cannot draw — locked, broken — says so
     * and offers the phone's own choice of reader instead.
     */
    private void readLeaf(final Uri at, final String name, final String key) {
        final int turn = ++leafTurn;
        closeLeaf();
        leafAt = at;
        leafName = name == null ? "" : name;
        leafKey = key;
        new Thread(new Runnable() {
            public void run() {
                Leaf opened = null;
                try {
                    opened = Leaf.open(Main.this, at, leafName, key);
                } catch (Exception broken) {
                    Trace.note("document unreadable " + broken.getClass().getSimpleName());
                }
                final Leaf ready = opened;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (turn != leafTurn) {
                            if (ready != null) {
                                ready.close();
                            }
                            return;
                        }
                        if (ready == null) {
                            show(Page.unread(leafName, key), "nixie://leaf/");
                            return;
                        }
                        leaf = ready;
                        int[] wide = new int[ready.count()];
                        int[] tall = new int[ready.count()];
                        for (int i = 0; i < wide.length; i++) {
                            wide[i] = ready.wide(i);
                            tall[i] = ready.tall(i);
                        }
                        Trace.note("reading " + wide.length + " pages");
                        show(Page.leaf(leafName, ready.token, wide, tall, key), "nixie://leaf/");
                    }
                });
            }
        }).start();
    }

    /**
     * Opens a text document for reading. The bytes are read and laid out
     * off the main thread; a file that cannot be made sense of says so.
     */
    private void readText(final Uri at, final String name, final String kind,
                          final String key) {
        final int turn = ++textTurn;
        textAt = at;
        textName = name == null ? "" : name;
        textKind = kind;
        textKey = key;
        new Thread(new Runnable() {
            public void run() {
                String body = null;
                java.io.InputStream in = null;
                try {
                    in = getContentResolver().openInputStream(at);
                    java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
                    byte[] chunk = new byte[65536];
                    int got;
                    while (in != null && (got = in.read(chunk)) > 0) {
                        bytes.write(chunk, 0, got);
                        if (bytes.size() > Scroll.MOST) {
                            throw new java.io.IOException("too large");
                        }
                    }
                    body = Scroll.body(Scroll.kind(kind, textName), bytes.toByteArray());
                } catch (Exception broken) {
                    Trace.note("text not read " + broken.getClass().getSimpleName());
                } finally {
                    try {
                        if (in != null) {
                            in.close();
                        }
                    } catch (java.io.IOException ignored) {
                        // the stream is gone either way
                    }
                }
                final String laid = body;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (turn != textTurn) {
                            return;
                        }
                        show(laid == null ? Page.unread(textName, key)
                            : Page.scroll(textName, laid, key), "nixie://text/");
                    }
                });
            }
        }).start();
    }

    private void closeLeaf() {
        Leaf old = leaf;
        leaf = null;
        if (old != null) {
            old.close();
        }
    }

    /** One page for the reader's column; anything not asked for the open document is refused. */
    private WebResourceResponse leafShot(Uri where) {
        Leaf open = leaf;
        java.util.List<String> parts = where.getPathSegments();
        byte[] picture = null;
        if (open != null && parts.size() == 3 && "leaf".equals(parts.get(0))
            && open.token.equals(parts.get(1))) {
            try {
                int page = Integer.parseInt(parts.get(2));
                String w = where.getQueryParameter("w");
                picture = open.shot(page, w == null ? 1080 : Integer.parseInt(w));
            } catch (NumberFormatException broken) {
                picture = null;
            }
        }
        if (picture == null) {
            return new WebResourceResponse("image/jpeg", null, 404, "Not Found",
                null, new java.io.ByteArrayInputStream(new byte[0]));
        }
        return new WebResourceResponse("image/jpeg", null,
            new java.io.ByteArrayInputStream(picture));
    }

    /** Gives a file to the phone's own choice of application, or says there is none. */
    private void handOut(Intent out, String title) {
        try {
            Intent choose = Intent.createChooser(out, title);
            choose.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(choose);
        } catch (RuntimeException broken) {
            Trace.note("hand-out failed " + broken.getClass().getSimpleName());
            flash(Glyph.SETTINGS, Words.s("no_app"));
        }
    }

    private void helpPage() {
        String version;
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception broken) {
            version = "";
        }
        show(Page.help(getString(R.string.app_name), version), "nixie://help/");
    }

    /** What a capsule on the media page asked for. */
    private void reel(String what, String url, String type) {
        if (what == null || url == null || !reachable(url)) {
            return;
        }
        Trace.note("media " + what);
        if ("copy".equals(what)) {
            clip(url);
        } else if ("save".equals(what)) {
            WebView view = web();
            String agent = view == null ? "" : view.getSettings().getUserAgentString();
            fetchFile(url, agent, null, type);
        } else if ("app".equals(what)) {
            hand(url, type);
        } else if ("play".equals(what) && Reel.byName(url) == Reel.STREAM) {
            hand(url, Reel.typeOf(url, Reel.STREAM));
        } else if ("open".equals(what) || "play".equals(what)) {
            shut();
            open(url);
        }
    }

    /**
     * Hands an address to the players on the phone. The chooser is the
     * system's, and rightly: which player plays is the phone's decision.
     */
    private void hand(String url, String type) {
        Intent out = new Intent(Intent.ACTION_VIEW);
        out.setDataAndType(Uri.parse(url), type == null ? "video/*" : type);
        if (getPackageManager().queryIntentActivities(out, 0).isEmpty()) {
            flash(Glyph.SETTINGS, Words.s("no_app"));
            return;
        }
        try {
            startActivity(Intent.createChooser(out, Words.s("open_app")));
        } catch (Exception broken) {
            flash(Glyph.SETTINGS, Words.s("no_app"));
        }
    }

    /**
     * What the site in front keeps and what it asked for. Cookies are read at
     * once; the engine's storage and the page's own store answer later, so
     * the page is drawn when both have answered, or after a short wait with
     * whatever has.
     */
    private void sitePage() {
        final WebView view = web();
        final String host = hostOf(view);
        final String url = view == null ? null : view.getUrl();
        if (host.length() == 0 || url == null || url.startsWith("nixie:")) {
            show(Page.site("", new ArrayList<String>(), -1, -1L, -1), "nixie://site/");
            return;
        }
        final int cookies = biscuits(url, host).size();
        final long[] bytes = {-1L};
        final int[] entries = {-1};
        final int[] waiting = {2};
        final int turn = ++siteTurn;
        final Runnable draw = new Runnable() {
            public void run() {
                if (turn != siteTurn) {
                    return;
                }
                siteTurn++;
                show(Page.site(host, Vault.read(Main.this, host), cookies, bytes[0], entries[0]),
                    "nixie://site/");
            }
        };
        android.webkit.WebStorage.getInstance().getOrigins(
            new ValueCallback<java.util.Map>() {
                public void onReceiveValue(java.util.Map found) {
                    long sum = 0L;
                    if (found != null) {
                        for (Object one : found.values()) {
                            if (one instanceof android.webkit.WebStorage.Origin) {
                                android.webkit.WebStorage.Origin o =
                                    (android.webkit.WebStorage.Origin) one;
                                if (host.equals(shortOf(o.getOrigin()))) {
                                    sum += Math.max(0L, o.getUsage());
                                }
                            }
                        }
                    }
                    bytes[0] = sum;
                    if (--waiting[0] == 0) {
                        draw.run();
                    }
                }
            });
        view.evaluateJavascript("(function(){try{return localStorage.length"
            + "+sessionStorage.length}catch(e){return -1}})()",
            new ValueCallback<String>() {
                public void onReceiveValue(String answer) {
                    try {
                        entries[0] = Integer.parseInt(unquote(answer).trim());
                    } catch (NumberFormatException broken) {
                        entries[0] = -1;
                    }
                    if (--waiting[0] == 0) {
                        draw.run();
                    }
                }
            });
        stage.postDelayed(draw, 1500);
    }

    /** The names of the cookies this site can see, from the page and from its bare address. */
    private java.util.LinkedHashSet<String> biscuits(String url, String host) {
        java.util.LinkedHashSet<String> names = new java.util.LinkedHashSet<String>();
        String[] where = {url, "https://" + host + "/", "https://www." + host + "/"};
        for (int i = 0; i < where.length; i++) {
            String jar = CookieManager.getInstance().getCookie(where[i]);
            if (jar == null) {
                continue;
            }
            String[] parts = jar.split(";");
            for (int j = 0; j < parts.length; j++) {
                String part = parts[j].trim();
                int eq = part.indexOf('=');
                String name = eq < 0 ? part : part.substring(0, eq).trim();
                if (name.length() > 0) {
                    names.add(name);
                }
            }
        }
        return names;
    }

    /**
     * Forgets one site: its cookies, its stored data, its page's own store.
     *
     * The cookie store has no way to remove by site, so each cookie the site
     * can see is written again, already expired, under every domain and path
     * it might have been set with; the store keeps only the ones that match,
     * and those it drops. A cookie set for a parent domain is dropped too:
     * it belongs to this site as much as to its neighbours, and a sign-in
     * shared across them ends with it — which is what forgetting means.
     * The tab is loaded again, so the page does not write back what it still
     * holds in memory.
     */
    private void forgetSite(final String host) {
        final WebView view = web();
        final String url = view == null ? null : view.getUrl();
        if (host == null || host.length() == 0 || url == null || !host.equals(hostOf(view))) {
            return;
        }
        /* The same expiring walk the cookie wipe uses, sparing the domains a
           kept neighbour also sees. */
        java.util.TreeSet<String> spare = Jar.kept(this);
        spare.remove(host);
        String full = Uri.parse(url).getHost();
        int names = Jar.expire(full == null ? host : full, url, spare);
        if (!host.equals(full)) {
            names += Jar.expire(host, null, spare);
            names += Jar.expire("www." + host, null, spare);
        }
        CookieManager.getInstance().flush();

        android.webkit.WebStorage store = android.webkit.WebStorage.getInstance();
        Uri at = Uri.parse(url);
        String port = at.getPort() > 0 ? ":" + at.getPort() : "";
        store.deleteOrigin(at.getScheme() + "://" + at.getHost() + port);
        store.deleteOrigin("https://" + host);
        store.deleteOrigin("https://www." + host);
        view.evaluateJavascript("(function(){try{localStorage.clear()}catch(e){}"
            + "try{sessionStorage.clear()}catch(e){}"
            + "try{caches.keys().then(function(k){k.forEach(function(n){caches.delete(n)})})}"
            + "catch(e){}"
            + "try{navigator.serviceWorker.getRegistrations().then(function(r){"
            + "r.forEach(function(x){x.unregister()})})}catch(e){}"
            + "try{indexedDB.databases().then(function(d){d.forEach(function(x){"
            + "indexedDB.deleteDatabase(x.name)})})}catch(e){}})()", null);
        Trace.note("forgot " + host + ", cookies " + names);
        stage.postDelayed(new Runnable() {
            public void run() {
                view.reload();
                if (open() && !trail.isEmpty() && "site".equals(trail.get(trail.size() - 1))) {
                    sitePage();
                }
            }
        }, 700);
    }

    /**
     * The page, printed or kept as a document. The dialog is the system's:
     * saving as a file is one of its printers, so there is one word, not two.
     */
    private void print() {
        WebView view = web();
        if (view == null || view.getUrl() == null || view.getUrl().startsWith("nixie:")) {
            return;
        }
        String name = titleOf(view).replaceAll("[\\\\/:*?\"<>|]", " ").trim();
        if (name.length() == 0) {
            name = hostOf(view);
        }
        try {
            android.print.PrintManager printer =
                (android.print.PrintManager) getSystemService(PRINT_SERVICE);
            printer.print(name, view.createPrintDocumentAdapter(name),
                new android.print.PrintAttributes.Builder().build());
            Trace.note("print " + hostOf(view));
        } catch (RuntimeException broken) {
            Trace.note("print failed " + broken.getClass().getSimpleName());
            flash(Glyph.SETTINGS, Words.s("no_app"));
        }
    }

    private void skyPage() {
        /* Without a place there is nothing to show and nothing to ask; the
           reader is taken to the chooser instead. */
        if (!placed()) {
            needPlace();
            placePage();
            return;
        }
        show(Page.weather(), "nixie://weather/");
        Trace.note("weather " + Sky.degrees() + " days " + Sky.days()
            + " quarters " + Sky.steps() + " kp " + Sky.storm());
        Runnable again = new Runnable() {
            public void run() {
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (open() && !trail.isEmpty()
                            && "weather".equals(trail.get(trail.size() - 1))) {
                            show(Page.weather(), "nixie://weather/");
                        }
                    }
                });
            }
        };
        Sky.ask(aimed("weather.txt"), again);
        Sky.sniff(aimed("air.txt"), again);
        Sky.count(asset("space.txt").trim(), again);
    }

    private void benchPage() {
        int marked = Jar.kept(this).size() + Jar.session(this).size() + Jar.out(this).size();
        show(Page.bench(hostOf(web()), calm, Jar.wipeOnExit(this), marked), "nixie://bench/");
    }

    /**
     * The copy as something to send: it is written into the browser's own
     * folder, beside the bookmarks' copies, and handed to whatever the phone
     * offers — mail, a chat, a cloud.
     */
    private void sendCopy() {
        try {
            String name = "nixie-" + new java.text.SimpleDateFormat("yyyy-MM-dd-HHmmss",
                java.util.Locale.ROOT).format(new java.util.Date()) + ".zip";
            android.content.ContentValues about = new android.content.ContentValues();
            about.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, name);
            about.put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/zip");
            about.put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, Carry.SHELF);
            Uri where = getContentResolver().insert(
                android.provider.MediaStore.Files.getContentUri("external"), about);
            if (where == null) {
                flash(Glyph.SETTINGS, Words.s("no_file"));
                return;
            }
            OutputStream out = getContentResolver().openOutputStream(where);
            Carry.write(this, out);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("application/zip");
            send.putExtra(Intent.EXTRA_STREAM, where);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            handOut(send, Words.s("share"));
            Trace.note("copy sent");
        } catch (Exception broken) {
            Trace.note("copy not sent " + broken.getClass().getSimpleName());
            flash(Glyph.SETTINGS, Words.s("no_file"));
        }
    }

    /**
     * Something handed to the browser from outside: a web address opens in a
     * tab, and so does a picture or a page from the phone; a document the
     * browser reads itself — a PDF, markdown, text, a word processor file —
     * opens in its reader.
     */
    private void handed(Intent intent) {
        Uri where = intent.getData();
        if (where == null) {
            return;
        }
        String scheme = where.getScheme();
        if (!"content".equals(scheme) && !"file".equals(scheme)) {
            if (tabs.isEmpty()) {
                open(where.toString());
            } else {
                go(where.toString());
            }
            return;
        }
        String kind = intent.getType();
        if (kind == null) {
            kind = getContentResolver().getType(where);
        }
        String name = named(where);
        Trace.note("handed a file, " + kind);
        if (isPdf(kind, name)) {
            if (tabs.isEmpty()) {
                open(home);
            }
            readLeaf(where, name, null);
        } else if (Scroll.kind(kind, name) != null) {
            if (tabs.isEmpty()) {
                open(home);
            }
            readText(where, name, kind, null);
        } else if (tabs.isEmpty()) {
            /* Nothing is loaded before it: the file is the whole errand. */
            open(where.toString());
        } else {
            shut();
            go(where.toString());
        }
    }

    /** The name a file goes by, as whoever holds it says. */
    private String named(Uri where) {
        android.database.Cursor row = null;
        try {
            row = getContentResolver().query(where,
                new String[] {android.provider.OpenableColumns.DISPLAY_NAME},
                null, null, null);
            if (row != null && row.moveToFirst()) {
                String name = row.getString(0);
                if (name != null && name.length() > 0) {
                    return name;
                }
            }
        } catch (RuntimeException broken) {
            Trace.note("name unknown " + broken.getClass().getSimpleName());
        } finally {
            if (row != null) {
                row.close();
            }
        }
        String path = where.getLastPathSegment();
        return path == null ? "" : path;
    }

    private ArrayList<String> homes() {
        return Keep.homes(this, asset("home.txt"));
    }

    /** A start with nothing to bring back opens every home page, the first in front. */
    private void openHomes() {
        ArrayList<String> pages = homes();
        if (pages.isEmpty()) {
            open(home);
            return;
        }
        for (int i = 0; i < pages.size(); i++) {
            open(pages.get(i));
        }
        live = 0;
        face();
        Trace.note("opened " + pages.size() + " home pages");
    }

    private void homesPage() {
        WebView view = web();
        String at = view == null ? null : view.getUrl();
        boolean here = at != null && at.startsWith("http") && !homes().contains(at);
        show(Page.homes(homes(), here), "nixie://homes/");
    }

    /** One tab showing a translation: by which pairs, and how far it has come. */
    private static final class Turning {
        WebView view;
        List<String> way;
        int lines;
        int lost;
        long began;
        boolean busy;
        boolean over;
        boolean asleep;
    }

    /** The tabs whose page wears a translation now. */
    private final java.util.HashMap<WebView, Turning> turnings =
        new java.util.HashMap<WebView, Turning>();

    /**
     * The tabs the reader asked to have translated, and from which language.
     * It holds for every page opened there next, until the reader asks for a
     * page's own words back; a page in another language is left as it is.
     */
    private final java.util.HashMap<WebView, String> readIn =
        new java.util.HashMap<WebView, String>();

    private boolean awake;

    /** A page that waits for its language to be fetched. */
    private static final class Wanted {
        WebView view;
        String url;
        String from;
    }

    private Wanted wanted;

    /**
     * The page in the reader's language. The page is taken apart into runs of
     * words, each goes through the engine on the phone and comes back into
     * its place, the ones in sight first. A second press puts the page back
     * the way it came, also when only half of it is done.
     */
    private void turnPage(String told) {
        WebView view = web();
        if (view == null || view.getUrl() == null) {
            return;
        }
        if (told == null && turnings.containsKey(view)) {
            unturn(view);
            return;
        }
        stopTurning(view);
        takeApart(view, told, true);
    }

    /** The next page in a tab that is being read in translation. */
    private void carryOn(WebView view) {
        if (readIn.containsKey(view) && !turnings.containsKey(view)
                && view.getUrl() != null && view.getUrl().startsWith("http")) {
            takeApart(view, null, false);
        }
    }

    private void takeApart(final WebView view, final String told, final boolean asked) {
        view.evaluateJavascript(asset("turn.js"), new ValueCallback<String>() {
            public void onReceiveValue(String count) {
                if (count == null || count.equals("null") || count.equals("0")) {
                    leaveAlone(view);
                    if (asked) {
                        flash(Glyph.SETTINGS, Words.s("no_words"));
                    }
                    return;
                }
                view.evaluateJavascript(asset("whose.js")
                    + "(window.__nixieTurn.sample,document.documentElement.lang)",
                    new ValueCallback<String>() {
                        public void onReceiveValue(String tongue) {
                            String from = told != null ? told
                                : tongue == null ? "" : tongue.replaceAll("[^a-z]", "");
                            turnFrom(view, "null".equals(from) ? "" : from, asked);
                        }
                    });
            }
        });
    }

    private void leaveAlone(WebView view) {
        view.evaluateJavascript("window.__nixieTurn&&window.__nixieTurn.undo()", null);
    }

    private void turnFrom(WebView view, String from, boolean asked) {
        if (!tabs.contains(view) || turnings.containsKey(view)) {
            return;
        }
        String into = Keep.into(this);
        List<String> way = Stock.way(this, from, into);
        boolean whole = way != null && Stock.missing(this, way).isEmpty();
        if (!asked && (!whole || !from.equals(readIn.get(view)))) {
            leaveAlone(view);
            return;
        }
        Trace.note("a page in " + (from.length() == 0 ? "no known language" : from)
            + ", wanted in " + into);
        if (from.equals(into)) {
            leaveAlone(view);
            flash(Glyph.SETTINGS, Words.s("same_tongue"));
            return;
        }
        if (!whole) {
            leaveAlone(view);
            wanted = new Wanted();
            wanted.view = view;
            wanted.url = view.getUrl();
            wanted.from = from;
            turnScreen("");
            return;
        }
        if (asked) {
            wanted = null;
        }
        Turning t = new Turning();
        t.view = view;
        t.way = way;
        turnings.put(view, t);
        readIn.put(view, from);
        view.evaluateJavascript("window.__nixieTurn&&(window.__nixieTurn.from='" + from
            + "',window.__nixieTurn.whose=" + asset("whose.js") + ")", null);
        armful(t);
    }

    /**
     * The next words of the page, or a look whether there are any: a page
     * goes on changing after it was translated, and many a site opens its
     * next article without loading a page at all. Only the tab in front is
     * worked on.
     */
    private void armful(final Turning t) {
        if (t.over) {
            return;
        }
        if (!awake || t.view != web()) {
            t.asleep = true;
            return;
        }
        /* The first armful is small: words in sight should change soon. */
        t.view.evaluateJavascript("window.__nixieTurn?window.__nixieTurn.take("
            + (t.busy ? 1100 : 500) + "):null", new ValueCallback<String>() {
                public void onReceiveValue(String said) {
                    if (!t.over) {
                        taken(t, said);
                    }
                }
            });
    }

    private void taken(final Turning t, String said) {
        try {
            org.json.JSONObject load = new org.json.JSONObject(said);
            final org.json.JSONArray marks = load.getJSONArray("marks");
            org.json.JSONArray lines = load.getJSONArray("lines");
            if (lines.length() == 0) {
                if (t.busy) {
                    t.busy = false;
                    if (t.view == web()) {
                        bead(100);
                    }
                    Trace.note("translated " + t.lines + " runs in "
                        + (System.currentTimeMillis() - t.began) + " ms");
                }
                t.view.postDelayed(new Runnable() {
                    public void run() {
                        armful(t);
                    }
                }, 900);
                return;
            }
            if (!t.busy) {
                t.busy = true;
                t.lines = 0;
                t.began = System.currentTimeMillis();
            }
            /* A line that changed on a finished page is not worth a sign of work. */
            double part = load.optDouble("part", 0);
            if (t.view == web() && part < 0.9) {
                bead(6 + (int) (part * 92));
            }
            Tongue.turn(this, t.way, lines, new Tongue.Done() {
                public void back(String[] got, String trouble) {
                    if (!t.over) {
                        laid(t, marks, got, trouble);
                    }
                }
            });
        } catch (org.json.JSONException gone) {
            /* The page went on without us: another took its place. */
            stopTurning(t.view);
        }
    }

    private void laid(Turning t, org.json.JSONArray marks, String[] got, String trouble) {
        if (got == null && !"turn_old".equals(trouble) && t.lines > 0 && ++t.lost < 4) {
            /* One armful the engine choked on keeps its own words; the rest goes on. */
            got = new String[marks.length()];
            java.util.Arrays.fill(got, "");
        }
        if (got == null) {
            if (t.lines == 0) {
                unturn(t.view);
            } else {
                stopTurning(t.view);
                readIn.remove(t.view);
            }
            flash(Glyph.SETTINGS, Words.s(trouble));
            return;
        }
        t.lines += got.length;
        org.json.JSONArray lines = new org.json.JSONArray();
        for (int i = 0; i < got.length; i++) {
            lines.put(got[i]);
        }
        t.view.evaluateJavascript("window.__nixieTurn&&window.__nixieTurn.lay("
            + marks + "," + lines + ")", null);
        armful(t);
    }

    /** The tab that has come to the front goes on from where it stopped. */
    private void rouse() {
        Turning t = turnings.get(web());
        if (t != null && t.asleep && awake) {
            t.asleep = false;
            armful(t);
        }
    }

    /** Stops the work on this tab's page, or on all of them when none is named. */
    private void stopTurning(WebView view) {
        for (Turning t : new ArrayList<Turning>(turnings.values())) {
            if (view == null || t.view == view) {
                t.over = true;
                turnings.remove(t.view);
                if (t.busy && t.view == web()) {
                    bead(100);
                }
            }
        }
    }

    private void unturn(WebView view) {
        stopTurning(view);
        readIn.remove(view);
        leaveAlone(view);
        Trace.note("the page back in its own words");
    }

    /** Languages: which one to read in, which are on the phone, and what the page in front needs. */
    private void turnScreen(String trouble) {
        String into = Keep.into(this);
        String mine = Words.name();
        ArrayList<String[]> rows = new ArrayList<String[]>();
        for (String code : Stock.sources(this, into)) {
            List<String> way = Stock.way(this, code, into);
            boolean whole = Stock.missing(this, way).isEmpty();
            rows.add(new String[] {code, Stock.title(code, mine),
                String.valueOf(Stock.weigh(this, whole ? way.subList(0, 1)
                    : Stock.missing(this, way))), whole ? "1" : "0"});
        }
        java.util.Collections.sort(rows, new java.util.Comparator<String[]>() {
            public int compare(String[] a, String[] b) {
                return a[3].equals(b[3]) ? a[1].compareToIgnoreCase(b[1]) : b[3].compareTo(a[3]);
            }
        });
        ArrayList<String[]> targets = new ArrayList<String[]>();
        for (String code : Stock.targets()) {
            targets.add(new String[] {code, Stock.name(code, mine)});
        }
        String need = null;
        long weight = 0;
        String word = trouble;
        if (wanted != null && !Stock.busy()) {
            List<String> way = Stock.way(this, wanted.from, into);
            if (way != null) {
                need = wanted.from;
                weight = Stock.weigh(this, Stock.missing(this, way));
            } else if (word.length() == 0) {
                word = wanted.from.length() == 0 ? "no_tongue"
                    : wanted.from.equals(into) ? "same_tongue" : "no_way";
            }
        }
        WebView view = web();
        boolean site = view != null && view.getUrl() != null && view.getUrl().startsWith("http");
        show(Page.turn(into, targets, rows, site,
            need, need == null ? "" : Stock.name(need, mine), weight,
            Stock.busy() ? Stock.title(Stock.fetching(), mine) : null, Stock.percent(), word),
            "nixie://turn/");
    }

    private boolean onTurnScreen() {
        return open() && !trail.isEmpty() && "turn".equals(trail.get(trail.size() - 1));
    }

    private void fetchTongue(String from) {
        final List<String> way = Stock.way(this, from == null ? "" : from, Keep.into(this));
        if (way == null || Stock.busy()) {
            return;
        }
        /* Fetched for a page whose language nobody could tell: now somebody has. */
        if (wanted != null && Stock.way(this, wanted.from, Keep.into(this)) == null) {
            wanted.from = from;
        }
        Stock.fetch(this, from, Stock.missing(this, way), new Stock.Heard() {
            public void step(final int percent) {
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (!isDestroyed() && onTurnScreen()) {
                            panel.evaluateJavascript("window.got&&got(" + percent + ")", null);
                        }
                    }
                });
            }

            public void done(final String trouble) {
                runOnUiThread(new Runnable() {
                    public void run() {
                        fetched(trouble);
                    }
                });
            }
        });
        turnScreen("");
    }

    /** A language is here: the page that asked for it is translated, if it is still in front. */
    private void fetched(String trouble) {
        if (isDestroyed()) {
            return;
        }
        boolean here = onTurnScreen();
        if (trouble != null) {
            if (here) {
                turnScreen(trouble);
            } else if (trouble.length() > 0) {
                flash(Glyph.SETTINGS, Words.s(trouble));
            }
            return;
        }
        Wanted w = wanted;
        List<String> way = w == null ? null : Stock.way(this, w.from, Keep.into(this));
        if (way != null && Stock.missing(this, way).isEmpty() && w.view == web()
                && w.url != null && w.url.equals(w.view.getUrl()) && (here || !open())) {
            wanted = null;
            shut();
            turnPage(w.from);
        } else if (here) {
            turnScreen("");
        }
    }

    /**
     * A site put on the home screen: its own mark on our ground, opening
     * straight into a tab. Not an application and not pretending to be one —
     * the browser still shows its bar, and the site still lives at its own
     * address.
     */
    private void toHome(WebView view) {
        if (view == null || view.getUrl() == null || !view.getUrl().startsWith("http")) {
            return;
        }
        android.content.pm.ShortcutManager keeper =
            getSystemService(android.content.pm.ShortcutManager.class);
        if (keeper == null || !keeper.isRequestPinShortcutSupported()) {
            flash(Glyph.SETTINGS, Words.s("no_app"));
            return;
        }
        String url = view.getUrl();
        String host = hostOf(view);
        String title = titleOf(view);
        String name = title == null || title.trim().length() == 0 ? host : title.trim();
        if (name.length() > 24) {
            name = name.substring(0, 23).trim() + "\u2026";
        }
        Intent go = new Intent(this, Hop.class);
        go.setAction(Intent.ACTION_VIEW);
        go.setData(Uri.parse(url));
        android.content.pm.ShortcutInfo made = new android.content.pm.ShortcutInfo.Builder(
            this, "site:" + url.hashCode())
            .setShortLabel(host.length() > 0 ? host : name)
            .setLongLabel(name)
            .setIcon(android.graphics.drawable.Icon.createWithAdaptiveBitmap(plate(host)))
            .setIntent(go)
            .build();
        try {
            keeper.requestPinShortcut(made, null);
            Trace.note("a site offered to the home screen");
        } catch (RuntimeException broken) {
            Trace.note("the home screen refused " + broken.getClass().getSimpleName());
            flash(Glyph.SETTINGS, Words.s("no_app"));
        }
    }

    /**
     * The picture for a pinned site: the site's own face on our ground,
     * or its first letter when it has no face. Drawn on the full icon grid,
     * with everything that matters inside the part a launcher shows.
     */
    private android.graphics.Bitmap plate(String host) {
        int side = dp(108);
        android.graphics.Bitmap made = android.graphics.Bitmap.createBitmap(side, side,
            android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas slate = new android.graphics.Canvas(made);
        android.graphics.Paint brush = new android.graphics.Paint(
            android.graphics.Paint.ANTI_ALIAS_FLAG);
        brush.setColor(Tone.surface());
        slate.drawCircle(side / 2f, side / 2f, side * 0.33f, brush);
        brush.setStyle(android.graphics.Paint.Style.STROKE);
        brush.setStrokeWidth(Math.max(2f, side * 0.014f));
        brush.setColor(Tone.primary());
        slate.drawCircle(side / 2f, side / 2f, side * 0.33f, brush);
        brush.setStyle(android.graphics.Paint.Style.FILL);
        android.graphics.Bitmap face = Faces.face(this, host);
        if (face != null) {
            float wide = side * 0.32f;
            android.graphics.RectF box = new android.graphics.RectF(
                (side - wide) / 2f, (side - wide) / 2f,
                (side + wide) / 2f, (side + wide) / 2f);
            slate.drawBitmap(face, null, box, new android.graphics.Paint(
                android.graphics.Paint.FILTER_BITMAP_FLAG));
        } else {
            brush.setColor(Tone.primary());
            brush.setTextAlign(android.graphics.Paint.Align.CENTER);
            brush.setTextSize(side * 0.26f);
            String letter = host.length() > 0
                ? host.substring(0, 1).toUpperCase(java.util.Locale.ROOT) : "?";
            android.graphics.Paint.FontMetrics lines = brush.getFontMetrics();
            slate.drawText(letter, side / 2f,
                side / 2f - (lines.ascent + lines.descent) / 2f, brush);
        }
        return made;
    }

    private void carryPage() {
        show(Page.carry(), "nixie://carry/");
    }

    /**
     * A copy read from a file is told before it is taken: how many
     * bookmarks, how many shelves, which language. Taken, it is put in
     * place and the window is made again, so every part of the browser
     * starts from it; the open tabs come back as they were.
     */
    private void offerCopy(final Carry.Contents copy) {
        StringBuilder told = new StringBuilder(Words.s("carry_take"));
        told.append(' ').append(Words.s("bookmarks")).append(": ").append(copy.bookmarks)
            .append(" \u00B7 ").append(Words.s("shelves")).append(": ").append(copy.shelves);
        if (copy.language.length() > 0) {
            told.append(" \u00B7 ").append(Words.s("language")).append(": ")
                .append(copy.language);
        }
        ask.raise(getString(R.string.app_name), told.toString(), null, true, new Ask.Reply() {
            public void give(boolean yes, String line) {
                if (!yes) {
                    return;
                }
                try {
                    Carry.take(Main.this, copy);
                } catch (Exception broken) {
                    Trace.note("copy not taken " + broken.getClass().getSimpleName());
                    flash(Glyph.SETTINGS, Words.s("carry_bad"));
                    return;
                }
                Trace.note("copy taken, " + copy.bookmarks + " bookmarks");
                Board.wake(Main.this);
                keepTabs();
                recreate();
            }
        });
    }

    private void jarPage() {
        String host = hostOf(web());
        WebView view = web();
        if (view == null || view.getUrl() == null || view.getUrl().startsWith("nixie:")) {
            host = "";
        }
        show(Page.jar(host, Jar.mode(this, host), Jar.wipeOnExit(this), Jar.blockOthers(this),
            Jar.kept(this), Jar.session(this), Jar.out(this), Jar.listed(host)),
            "nixie://jar/");
    }

    private void skinPage() {
        show(Page.skin(Keep.board(this)), "nixie://skin/");
    }

    private void logPage() {
        show(Page.log(Trace.write()), "nixie://trace/");
    }

    private void wordsPage() {
        show(Page.words(), "nixie://tongue/");
    }

    private void trailPage() {
        show(Page.cards(Words.s("recent"), faced(seen()), false), "nixie://trail/");
    }

    /** The same rows, each with the face of its host attached. */
    private ArrayList<String[]> faced(ArrayList<String[]> rows) {
        ArrayList<String[]> out = new ArrayList<String[]>();
        for (int i = 0; i < rows.size(); i++) {
            String url = rows.get(i)[0];
            out.add(new String[] {url, rows.get(i)[1], Faces.data(this, shortOf(url)),
                Marks.marked(this, url) ? "marked" : ""});
        }
        return out;
    }

    private ArrayList<String[]> seen() {
        ArrayList<String[]> out = new ArrayList<String[]>();
        ArrayList<String[]> all = Marks.recent(this);
        for (int i = 0; i < all.size(); i++) {
            if (!all.get(i)[0].startsWith("nixie:")) {
                out.add(all.get(i));
            }
        }
        return out;
    }

    private void look() {
        float[] kept = Keep.look(this);
        show(Page.look(kept[0], kept[1], kept[2], Math.round(kept[3]), Keep.ground(this),
            night, zoom, Keep.board(this), Keep.full(this), Keep.dim(this)),
            "nixie://look/");
    }

    /** New colour, applied to the parts that were painted once at build time. */
    private void repaint() {
        Tone.read(this);
        Board.wake(this);
        /* A colour chosen now reaches the pages already standing open, not
           only the next one to be loaded. */
        for (int i = 0; i < tabs.size(); i++) {
            paintPick(tabs.get(i));
        }
        root.setBackgroundColor(Tone.surface());
        /* Behind a page: paper or plain black, never our ground. A new colour
           must not seep through the sites. */
        for (int i = 0; i < tabs.size(); i++) {
            tabs.get(i).setBackgroundColor(night ? 0xFF0B0B0B : 0xFFFFFFFF);
        }
        bar.setBackground(Tone.box(Tone.container(), dp(40), dp(0.5f)));
        blob.tint(Tone.primary(), Tone.onAccent());
        countPill.setBackground(Tone.touch(Tone.box(0x00000000, dp(19), 0f)));
        countPill.setTextColor(Tone.onVariant());
        if (countLine != null) {
            countLine.setBackgroundColor(Tone.outline());
        }
        progress.setBackgroundColor(Tone.primary());
        field.setTextColor(Tone.onSurface());
        field.setHintTextColor(Tone.faint());
        backMark.setVisibility(canRetreat() ? View.VISIBLE : View.GONE);
        caret(field);
        caret(needle);
        for (int i = 0; i < tabs.size(); i++) {
            thumb(tabs.get(i));
        }
        if (panel != null) {
            thumb(panel);
        }
        for (int i = 0; i < worn.size(); i++) {
            dress(worn.get(i), roles.get(i));
        }
        shade.setBackgroundColor(Tone.scrim());
        if (panel != null) {
            panel.setBackgroundColor(Tone.surface());
        }
        ask.tint();
    }

    /** The cursor and the wash behind picked words, in the accent of the moment. */
    private void caret(EditText box) {
        if (Build.VERSION.SDK_INT >= 29) {
            GradientDrawable caret = new GradientDrawable();
            caret.setShape(GradientDrawable.RECTANGLE);
            caret.setColor(Tone.primary());
            caret.setCornerRadius(dp(1.5f));
            caret.setSize(dp(2), 0);
            box.setTextCursorDrawable(caret);
        }
        dress(box);
    }

    /** Press feedback in the accent over what a short-lived control already wears. */
    private <T extends View> T touch(T view) {
        view.setBackground(Tone.touch(view.getBackground()));
        return view;
    }

    /** Dresses a lasting piece of chrome for its role and remembers it. */
    private <T extends View> T wear(T view, int role) {
        dress(view, role);
        worn.add(view);
        roles.add(role);
        return view;
    }

    /** What each role wears in the colours of the moment. */
    private void dress(View view, int role) {
        switch (role) {
            case DISC:
                ((Glyph) view).tint(Tone.containerHigh(), Tone.outline(), Tone.primary());
                view.setBackground(Tone.touch(null));
                break;
            case MARK:
                ((Glyph) view).tint(Tone.containerHigh(), Tone.outline(), Tone.primary());
                break;
            case STRIP:
                view.setBackground(Tone.box(Tone.container(), dp(30), dp(0.5f)));
                break;
            case CAPSULE:
                view.setBackground(Tone.touch(Tone.box(Tone.containerHigh(), dp(20), dp(0.5f))));
                ((TextView) view).setTextColor(Tone.onSurface());
                break;
            case CROSS:
                view.setBackground(Tone.touch(null));
                ((TextView) view).setTextColor(Tone.onVariant());
                break;
            case WORDS:
                ((TextView) view).setTextColor(Tone.onVariant());
                break;
            case FAINT:
                ((TextView) view).setTextColor(Tone.faint());
                break;
            default:
                ((TextView) view).setTextColor(Tone.onSurface());
                ((TextView) view).setHintTextColor(Tone.faint());
                break;
        }
    }

    /**
     * The scroll thumb of a page, drawn in the accent. The platform lets it
     * be replaced only from Android 10; below that the engine's grey stays,
     * and it is thin enough to be left alone.
     */
    private void thumb(WebView view) {
        if (Build.VERSION.SDK_INT < 29) {
            return;
        }
        view.setVerticalScrollbarThumbDrawable(thumbShape());
        view.setHorizontalScrollbarThumbDrawable(thumbShape());
    }

    private GradientDrawable thumbShape() {
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setColor((0xB3 << 24) | (Tone.primary() & 0x00FFFFFF));
        shape.setCornerRadius(dp(2));
        return shape;
    }

    /** The handles and the wash behind selected text are tinted by hand. */
    private void dress(EditText box) {
        box.setHighlightColor((0x59 << 24) | (Tone.primary() & 0x00FFFFFF));
        if (Build.VERSION.SDK_INT < 29) {
            return;
        }
        android.graphics.drawable.Drawable middle = box.getTextSelectHandle();
        if (middle != null) {
            middle.setTint(Tone.primary());
            box.setTextSelectHandle(middle);
        }
        android.graphics.drawable.Drawable left = box.getTextSelectHandleLeft();
        if (left != null) {
            left.setTint(Tone.primary());
            box.setTextSelectHandleLeft(left);
        }
        android.graphics.drawable.Drawable right = box.getTextSelectHandleRight();
        if (right != null) {
            right.setTint(Tone.primary());
            box.setTextSelectHandleRight(right);
        }
    }

    /**
     * The address the page sends back is opaque, and the platform refuses to
     * split an opaque address into parameters. So it is split here, by hand.
     */
    private String said(String tail, String key) {
        int cut = tail.indexOf('?');
        if (cut < 0) {
            return null;
        }
        String[] parts = tail.substring(cut + 1).split("&");
        for (int i = 0; i < parts.length; i++) {
            int eq = parts[i].indexOf('=');
            if (eq <= 0) {
                continue;
            }
            if (parts[i].substring(0, eq).equals(key)) {
                return Uri.decode(parts[i].substring(eq + 1));
            }
        }
        return null;
    }

    /** The page speaks back through its own scheme; nothing is handed to it. */
    private boolean spoken(Uri where) {
        String what = where.getSchemeSpecificPart();
        Trace.note("said " + where);
        if (what == null) {
            return false;
        }
        while (what.startsWith("/")) {
            what = what.substring(1);
        }
        /* The engine merges a link with the page it sits on, so what arrives
           can be settings/pick?t=... The command is the last segment, never
           the first. */
        int asks = what.indexOf('?');
        String head = asks < 0 ? what : what.substring(0, asks);
        int slash = head.lastIndexOf('/');
        if (slash >= 0) {
            what = head.substring(slash + 1) + (asks < 0 ? "" : what.substring(asks));
        }
        Trace.note("command " + what);
        if (what.startsWith("done")) {
            retreat();
            return true;
        }
        if (what.startsWith("place")) {
            placePage();
            return true;
        }
        if (what.startsWith("standing")) {
            standing();
            return true;
        }
        if (what.startsWith("find")) {
            asking = said(what, "q");
            final String query = asking == null ? "" : asking;
            Sky.look(asset("places.txt").trim().replace("%s", Uri.encode(query)),
                new Sky.Answer() {
                    public void said(String answer) {
                        finds = Sky.found(answer);
                        Trace.note("places " + query + " -> "
                            + (finds == null ? 0 : finds.length));
                        runOnUiThread(new Runnable() {
                            public void run() {
                                placePage();
                            }
                        });
                    }
                });
            return true;
        }
        if (what.startsWith("here")) {
            String mark = said(what, "i");
            try {
                int at = Integer.parseInt(mark);
                if (finds != null && at >= 0 && at < finds.length) {
                    Keep.saveHere(this, finds[at][0], finds[at][1], finds[at][2]);
                    Sky.place(finds[at][0]);
                    Trace.note("place now " + finds[at][0]);
                    Board.wake(this);
                }
            } catch (Exception broken) {
                Trace.note("place failed " + broken);
            }
            skyPage();
            return true;
        }
        if (what.startsWith("weather")) {
            skyPage();
            return true;
        }
        if (what.startsWith("retry")) {
            WebView view = web();
            if (view != null) {
                go(view.getUrl());
            }
            return true;
        }
        if (what.startsWith("homeadd") || what.startsWith("homehere")) {
            String url = what.startsWith("homehere") ? (web() == null ? null : web().getUrl())
                : said(what, "u");
            if (url != null && url.startsWith("http")) {
                ArrayList<String> pages = homes();
                if (!pages.contains(url)) {
                    pages.add(url);
                    Keep.saveHomes(this, pages);
                    home = pages.get(0);
                }
            }
            homesPage();
            return true;
        }
        if (what.startsWith("homedrop")) {
            ArrayList<String> pages = homes();
            pages.remove(said(what, "u"));
            Keep.saveHomes(this, pages);
            home = pages.isEmpty() ? Keep.home(this, asset("home.txt")) : pages.get(0);
            homesPage();
            return true;
        }
        if (what.startsWith("homefirst")) {
            ArrayList<String> pages = homes();
            String url = said(what, "u");
            if (pages.remove(url)) {
                pages.add(0, url);
                Keep.saveHomes(this, pages);
                home = url;
            }
            homesPage();
            return true;
        }
        if (what.startsWith("homes")) {
            homesPage();
            return true;
        }
        if (what.startsWith("home")) {
            go(home);
            return true;
        }
        if (what.startsWith("zoom")) {
            try {
                zoom = Integer.parseInt(said(what, "z"));
                Keep.saveZoom(this, zoom);
                zoom = Keep.zoom(this);
                sized();
            } catch (Exception broken) {
                Trace.note("zoom failed " + broken);
            }
            look();
            return true;
        }
        if (what.startsWith("calm")) {
            calm = !calm;
            Keep.saveCalm(this, calm);
            Trace.note("friction " + calm);
            WebView live = web();
            if (live != null) {
                live.reload();
            }
            benchPage();
            return true;
        }
        if (what.startsWith("jarcopy") || what.startsWith("jarone")) {
            String host = hostOf(web());
            String[] cookie = Jar.one(host, said(what, "n"));
            if (cookie != null) {
                if (what.startsWith("jarcopy")) {
                    clip(cookie[1]);
                    Trace.note("a cookie value copied");
                } else {
                    Jar.dropOne(host, cookie);
                    Trace.note("a cookie dropped by hand");
                }
            }
            jarPage();
            return true;
        }
        if (what.startsWith("jarothers")) {
            Jar.setBlockOthers(this, "off".equals(said(what, "v")));
            for (int i = 0; i < tabs.size(); i++) {
                CookieManager.getInstance().setAcceptThirdPartyCookies(tabs.get(i),
                    !Jar.blockOthers(this) && !isVeiled(tabs.get(i)));
            }
            Trace.note("cookies from other sites " + (Jar.blockOthers(this) ? "out" : "in"));
            jarPage();
            return true;
        }
        if (what.startsWith("jarwipe")) {
            boolean on = "on".equals(said(what, "v"));
            Jar.setWipeOnExit(this, on);
            Trace.note("wipe at exit " + on);
            jarPage();
            return true;
        }
        if (what.startsWith("jarmode")) {
            String host = said(what, "h");
            int mode;
            try {
                mode = Integer.parseInt(said(what, "m"));
            } catch (RuntimeException broken) {
                mode = Jar.USUAL;
            }
            if (host != null && host.length() > 0) {
                Jar.setMode(this, host, mode);
                Trace.note("cookie state " + mode);
                if (mode == Jar.OUT) {
                    Jar.wipeOne(this, host);
                }
            }
            jarPage();
            return true;
        }
        if (what.startsWith("jar")) {
            jarPage();
            return true;
        }
        if (what.startsWith("forgetdata")) {
            forgetSite(said(what, "h"));
            return true;
        }
        if (what.startsWith("forgetsite")) {
            Vault.forget(this, said(what, "h"));
            sitePage();
            return true;
        }
        if (what.startsWith("bench")) {
            benchPage();
            return true;
        }
        if (what.startsWith("source")) {
            sourcePage();
            return true;
        }
        if (what.startsWith("media")) {
            mediaPage();
            return true;
        }
        if (what.startsWith("help")) {
            helpPage();
            return true;
        }
        if (what.startsWith("grabs")) {
            grabsPage();
            return true;
        }
        if (what.startsWith("grab")) {
            grab(said(what, "do"), said(what, "k"));
            return true;
        }
        if (what.startsWith("reel")) {
            reel(said(what, "do"), said(what, "u"), said(what, "t"));
            return true;
        }
        if (what.startsWith("site")) {
            sitePage();
            return true;
        }
        if (what.startsWith("skin")) {
            skinPage();
            return true;
        }
        if (what.startsWith("board")) {
            String solid = said(what, "a");
            try {
                Keep.saveBoard(this, Integer.parseInt(solid));
                Board.wake(this);
            } catch (Exception broken) {
                Trace.note("board failed " + broken);
            }
            skinPage();
            return true;
        }
        if (what.startsWith("trace")) {
            logPage();
            return true;
        }
        if (what.startsWith("wipe")) {
            Trace.clear();
            logPage();
            return true;
        }
        if (what.startsWith("copy")) {
            android.content.ClipboardManager board =
                (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (board != null) {
                board.setPrimaryClip(android.content.ClipData.newPlainText(
                    "log", Trace.whole(this)));
                if (Build.VERSION.SDK_INT < 33) {
                    say(Words.s("done"));
                }
            }
            return true;
        }
        /* Exactly this word: a longer command that merely starts with it
           belongs to someone else. */
        if (what.equals("keep") || what.startsWith("keep?")) {
            Intent out = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            out.addCategory(Intent.CATEGORY_OPENABLE);
            out.setType("text/plain");
            out.putExtra(Intent.EXTRA_TITLE, "log.txt");
            startActivityForResult(out, LOG);
            return true;
        }
        if (what.startsWith("turninto")) {
            String into = said(what, "v");
            if (Stock.targets().contains(into)) {
                Keep.saveInto(this, into);
            }
            turnScreen("");
            return true;
        }
        if (what.startsWith("turnfetch")) {
            fetchTongue(said(what, "v"));
            return true;
        }
        if (what.startsWith("turnstop")) {
            Stock.stop();
            return true;
        }
        if (what.startsWith("turndrop")) {
            if (!Stock.busy()) {
                stopTurning(null);
                Tongue.drop();
                Stock.remove(this, said(what, "v"), Keep.into(this));
            }
            turnScreen("");
            return true;
        }
        if (what.startsWith("turnfrom")) {
            shut();
            turnPage(said(what, "v"));
            return true;
        }
        if (what.startsWith("turn")) {
            wanted = null;
            turnScreen("");
            return true;
        }
        if (what.startsWith("dim")) {
            Keep.saveDim(this, "ours".equals(said(what, "v")));
            Trace.note("night by " + (Keep.dim(this) ? "us" : "the site"));
            remake();
            look();
            return true;
        }
        if (what.startsWith("full")) {
            Keep.saveFull(this, "on".equals(said(what, "v")));
            immerse();
            View root = findViewById(android.R.id.content);
            if (root != null) {
                root.requestApplyInsets();
            }
            look();
            return true;
        }
        if (what.startsWith("benchreset")) {
            calm = false;
            Keep.saveCalm(this, false);
            Jar.setWipeOnExit(this, false);
            for (String host : Jar.kept(this)) {
                Jar.setMode(this, host, Jar.USUAL);
            }
            for (String host : Jar.out(this)) {
                Jar.setMode(this, host, Jar.USUAL);
            }
            for (String host : Jar.session(this)) {
                Jar.setMode(this, host, Jar.USUAL);
            }
            Vault.wipe(this);
            Trace.note("bench reset");
            benchPage();
            return true;
        }
        if (what.startsWith("carrysend")) {
            sendCopy();
            return true;
        }
        if (what.startsWith("carrysave")) {
            Intent out = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            out.addCategory(Intent.CATEGORY_OPENABLE);
            out.setType("application/zip");
            out.putExtra(Intent.EXTRA_TITLE, "nixie-" + new java.text.SimpleDateFormat(
                "yyyy-MM-dd", java.util.Locale.ROOT).format(new java.util.Date()) + ".zip");
            startActivityForResult(out, CARRY_OUT);
            return true;
        }
        if (what.startsWith("carryload")) {
            Intent in = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            in.addCategory(Intent.CATEGORY_OPENABLE);
            in.setType("*/*");
            startActivityForResult(in, CARRY_IN);
            return true;
        }
        if (what.startsWith("carry")) {
            carryPage();
            return true;
        }
        if (what.startsWith("unfall")) {
            Trace.forgetFall(this);
            show(Page.notice(asset("notices.txt").trim(), Trace.write(), ""),
                "nixie://notes/");
            return true;
        }
        if (what.startsWith("tongue")) {
            wordsPage();
            return true;
        }
        if (what.startsWith("notes")) {
            show(Page.notice(asset("notices.txt").trim(), Trace.write(), Trace.fall(this)),
                "nixie://notes/");
            return true;
        }
        if (what.startsWith("shelves")) {
            shelvesPage();
            return true;
        }
        if (what.startsWith("shelf")) {
            String want = said(what, "s");
            shelf = want == null ? "" : want;
            marksPage();
            return true;
        }
        if (what.startsWith("build")) {
            Shelf.put(this, said(what, "n"), said(what, "w"));
            Trace.note("shelf " + said(what, "n") + " = " + said(what, "w"));
            shelvesPage();
            return true;
        }
        if (what.startsWith("unshelf")) {
            Shelf.drop(this, said(what, "n"));
            shelvesPage();
            return true;
        }
        if (what.startsWith("marks")) {
            marksPage();
            return true;
        }
        if (what.startsWith("trail")) {
            trailPage();
            return true;
        }
        if (what.startsWith("engines")) {
            engineList();
            return true;
        }
        if (what.startsWith("pick")) {
            String mark = said(what, "i");
            ArrayList<String[]> list = engines();
            Trace.note("pick " + mark + " of " + list.size());
            try {
                int at = Integer.parseInt(mark);
                if (at >= 0 && at < list.size()) {
                    choose(list.get(at)[1]);
                    Trace.note("engine now " + search);
                }
            } catch (Exception broken) {
                Trace.note("pick failed " + broken);
            }
            engineList();
            return true;
        }
        if (what.startsWith("engine")) {
            String template = said(what, "t");
            if (template != null && template.indexOf("%s") >= 0) {
                choose(template);
            }
            engineList();
            return true;
        }
        if (what.startsWith("words")) {
            Words.name(said(what, "name"));
            for (int i = 0; i < Words.IDS.length; i++) {
                Words.put(Words.IDS[i], said(what, "w_" + Words.IDS[i]));
            }
            Words.save(this);
            Cuts.put(this);
            wordsPage();
            return true;
        }
        if (what.startsWith("look")) {
            String hue = said(what, "h");
            if (hue != null) {
                try {
                    Keep.saveLook(this, Float.parseFloat(hue),
                        Float.parseFloat(said(what, "s")) / 100f,
                        Float.parseFloat(said(what, "v")) / 100f,
                        Integer.parseInt(said(what, "a")));
                    String size = said(what, "z");
                    if (size != null) {
                        Keep.saveZoom(this, Integer.parseInt(size));
                        zoom = Keep.zoom(this);
                        sized();
                    }
                    String depth = said(what, "g");
                    if (depth != null) {
                        Keep.saveGround(this, Integer.parseInt(depth));
                    }
                    String wall = said(what, "w");
                    if (wall != null) {
                        Keep.saveBoard(this, Integer.parseInt(wall));
                    }
                    repaint();
                } catch (Exception broken) {
                    Trace.note("look not kept " + broken.getClass().getSimpleName());
                }
            }
            if (said(what, "shut") != null) {
                retreat();
            } else {
                look();
            }
            return true;
        }
        if (what.startsWith("mode")) {
            night = "night".equals(said(what, "v"));
            Keep.saveNight(this, night);
            remake();
            look();
            return true;
        }
        if (what.startsWith("keepmark")) {
            String url = said(what, "u");
            if (url != null) {
                Marks.mark(this, url, url, "");
            }
            trailPage();
            return true;
        }
        if (what.startsWith("forget")) {
            String url = said(what, "u");
            if (url != null) {
                Marks.forgetSeen(this, url);
            }
            trailPage();
            return true;
        }
        if (what.startsWith("unmark")) {
            String url = said(what, "u");
            if (url != null) {
                Marks.forget(this, url);
            }
            marksPage();
            return true;
        }
        if (what.startsWith("english")) {
            Words.forget();
            Words.save(this);
            Cuts.put(this);
            wordsPage();
            return true;
        }
        if (what.startsWith("export")) {
            Intent out = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            out.addCategory(Intent.CATEGORY_OPENABLE);
            out.setType("text/plain");
            String file = Words.name().length() > 0 ? Words.name() : "language";
            out.putExtra(Intent.EXTRA_TITLE, file + ".txt");
            startActivityForResult(out, EXPORT);
            return true;
        }
        if (what.startsWith("import")) {
            Intent in = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            in.addCategory(Intent.CATEGORY_OPENABLE);
            in.setType("*/*");
            startActivityForResult(in, IMPORT);
            return true;
        }
        if (what.startsWith("settings")) {
            settings();
            return true;
        }
        return false;
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == FILES) {
            if (handing != null) {
                handing.onReceiveValue(
                    WebChromeClient.FileChooserParams.parseResult(result, data));
                handing = null;
            }
            return;
        }
        if (result != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri where = data.getData();
        try {
            if (request == CARRY_OUT) {
                OutputStream out = getContentResolver().openOutputStream(where);
                Carry.write(this, out);
                Trace.note("copy saved");
                return;
            }
            if (request == CARRY_IN) {
                InputStream in = getContentResolver().openInputStream(where);
                Carry.Contents copy = in == null ? null : Carry.read(in);
                if (copy == null) {
                    flash(Glyph.SETTINGS, Words.s("carry_bad"));
                } else {
                    offerCopy(copy);
                }
                return;
            }
            if (request == LOG) {
                OutputStream out = getContentResolver().openOutputStream(where);
                out.write(Trace.whole(this).getBytes("UTF-8"));
                out.close();
            } else if (request == EXPORT) {
                OutputStream out = getContentResolver().openOutputStream(where);
                out.write(Words.write().getBytes("UTF-8"));
                out.close();
            } else if (request == IMPORT) {
                InputStream in = getContentResolver().openInputStream(where);
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                byte[] chunk = new byte[4096];
                int read = in.read(chunk);
                while (read > 0) {
                    buffer.write(chunk, 0, read);
                    read = in.read(chunk);
                }
                in.close();
                Words.read(new String(buffer.toByteArray(), "UTF-8"));
                Words.save(this);
                Cuts.put(this);
                wordsPage();
            }
        } catch (Exception broken) {
            Trace.note("file dialog result failed " + broken.getClass().getSimpleName());
            say(Words.s("no_file"));
        }
    }

    private String asset(String name) {
        try {
            InputStream in = getAssets().open(name);
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int read = in.read(chunk);
            while (read > 0) {
                buffer.write(chunk, 0, read);
                read = in.read(chunk);
            }
            in.close();
            return new String(buffer.toByteArray(), "UTF-8");
        } catch (Exception broken) {
            return "";
        }
    }

    // ------------------------------------------------------------------- page

    /** The widget asked for a cursor, not for a browser: give it one, once. */
    private void typing() {
        asked = false;
        shut();
        calm();
        open(home);
        field.setText("");
        field.requestFocus();
        field.postDelayed(new Runnable() {
            public void run() {
                showKeys();
            }
        }, 160);
    }

    private void showKeys() {
        InputMethodManager typing =
            (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (typing != null) {
            typing.showSoftInput(field, InputMethodManager.SHOW_IMPLICIT);
        }
    }

    private void hideKeys() {
        InputMethodManager typing =
            (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (typing != null) {
            typing.hideSoftInputFromWindow(field.getWindowToken(), 0);
        }
        field.clearFocus();
        paint();
    }

    /**
     * A word only when something went wrong, or when a thing was done that
     * nothing else will ever show. Anything the screen already shows — a
     * page redrawn, a counter changed, a list that now holds the item — says
     * itself; anything the system confirms on its own — a copy, a download —
     * is not said twice.
     */
    private void flash(int kind, String word) {
        if (note == null) {
            note = new LinearLayout(this);
            note.setOrientation(LinearLayout.HORIZONTAL);
            note.setGravity(Gravity.CENTER_VERTICAL);
            note.setPadding(dp(20), dp(14), dp(26), dp(14));
            note.setVisibility(View.GONE);
            FrameLayout.LayoutParams where = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            where.bottomMargin = dp(18);
            stage.addView(note, where);
        }
        note.removeAllViews();
        note.setBackground(Tone.box(Tone.containerHigh(), dp(30), dp(0.5f)));

        Glyph mark = new Glyph(this, kind, dp(30), 0x00000000, 0x00000000, Tone.primary());
        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        markParams.rightMargin = dp(12);
        note.addView(mark, markParams);

        TextView says = new TextView(this);
        says.setText(word);
        says.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(17f));
        says.setTextColor(Tone.onSurface());
        note.addView(says);

        note.setVisibility(View.VISIBLE);
        note.setAlpha(0f);
        note.setTranslationY(dp(14));
        note.animate().alpha(1f).translationY(0f).setDuration(160).start();
        note.removeCallbacks(hush);
        note.postDelayed(hush, 1700);
    }

    private final Runnable hush = new Runnable() {
        public void run() {
            if (note == null) {
                return;
            }
            note.animate().alpha(0f).translationY(dp(10)).setDuration(220).start();
            note.postDelayed(new Runnable() {
                public void run() {
                    note.setVisibility(View.GONE);
                }
            }, 230);
        }
    };

    private void say(String text) {
        flash(Glyph.SETTINGS, text);
    }

    private void go(String query) {
        WebView view = web();
        if (view == null) {
            return;
        }
        Trace.note("go " + query);
        if (field.hasFocus()) {
            field.clearFocus();
        }
        String text = query == null ? "" : query.trim();
        if (text.length() == 0) {
            return;
        }
        String url;
        /* An address that names its own kind is taken as it is: the web, a
           file, something the phone holds. Anything else with a colon —
           mail, a telephone, another application's own scheme — is not a
           page, and goes to whoever answers for it. */
        String kind = scheme(text);
        if (kind != null) {
            if (kind.equals("http") || kind.equals("https") || kind.equals("about")
                || kind.equals("file") || kind.equals("content") || kind.equals("data")) {
                url = text;
            } else if (kind.equals("nixie")) {
                spoken(Uri.parse(text));
                return;
            } else {
                elsewhere(Uri.parse(text));
                return;
            }
        } else if (text.indexOf(' ') < 0 && text.indexOf('.') > 0) {
            url = "https://" + text;
        } else {
            url = search.replace("%s", Uri.encode(text));
        }
        view.loadUrl(url);
    }

    /** The kind an address names before its colon, or nothing. */
    private static String scheme(String text) {
        int colon = text.indexOf(':');
        if (colon <= 0) {
            return null;
        }
        for (int i = 0; i < colon; i++) {
            char c = text.charAt(i);
            boolean fine = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                || (i > 0 && ((c >= '0' && c <= '9') || c == '+' || c == '-' || c == '.'));
            if (!fine) {
                return null;
            }
        }
        return text.substring(0, colon).toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * An address that is not a page: mail, a telephone, a map, a shop, a
     * file on someone else's machine. It goes to whoever answers for that
     * kind on this phone. Two kinds are answered here instead: an address
     * that carries its own bytes, which is shown if it is text and kept if
     * it is not, and the packed form some sites use to name an application,
     * which is unpacked and, if nothing answers it, followed to the page
     * the site named as the way out.
     */
    private void elsewhere(Uri where) {
        String scheme = where.getScheme() == null ? ""
            : where.getScheme().toLowerCase(java.util.Locale.ROOT);
        String text = where.toString();
        if (scheme.equals("data")) {
            WebView view = web();
            if (text.startsWith("data:text/") && view != null) {
                view.loadUrl(text);
            } else {
                unaddressed(text, null, "");
            }
            return;
        }
        if (scheme.equals("intent")) {
            try {
                Intent packed = Intent.parseUri(text, Intent.URI_INTENT_SCHEME);
                String back = packed.getStringExtra("browser_fallback_url");
                packed.addCategory(Intent.CATEGORY_BROWSABLE);
                packed.setComponent(null);
                packed.setSelector(null);
                try {
                    startActivity(packed);
                } catch (Exception none) {
                    if (back != null && reachable(back)) {
                        Trace.note("no application, the site named a way out");
                        go(back);
                    } else {
                        Trace.note("no application for a packed address");
                        flash(Glyph.SETTINGS, Words.s("no_app"));
                    }
                }
            } catch (Exception broken) {
                Trace.note("packed address unreadable");
                flash(Glyph.SETTINGS, Words.s("no_app"));
            }
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, where));
        } catch (Exception broken) {
            Trace.note("no application for " + scheme);
            flash(Glyph.SETTINGS, Words.s("no_app"));
        }
    }

    private boolean falling;

    /**
     * Every view of the browser, seen or not, lives in one process of the
     * engine's; when that goes, each of them says so. They are all made
     * again once.
     */
    private void fallen() {
        if (falling) {
            return;
        }
        falling = true;
        Trace.note("the engine's process went");
        field.post(new Runnable() {
            public void run() {
                falling = false;
                stopTurning(null);
                Tongue.fell();
                if (panel != null) {
                    trail.clear();
                    stage.removeView(panel);
                    panel.destroy();
                    panel = null;
                }
                if (!isDestroyed()) {
                    remake();
                    paint();
                }
            }
        });
    }

    private final class Pilot extends WebViewClient {
        /** The engine's process went: the tabs are made again where they were, not lost with it. */
        @Override
        public boolean onRenderProcessGone(WebView view,
                android.webkit.RenderProcessGoneDetail detail) {
            fallen();
            return true;
        }

        /**
         * Every request passes here, off the main thread. Nothing is changed
         * or held back; the address is only noted, if it names something
         * that plays, for the media page to show.
         */
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view,
                WebResourceRequest request) {
            String url = request.getUrl().toString();
            if (request.isForMainFrame()) {
                aimed(view, url);
            }
            Jar.heard(request.getUrl().getHost());
            Reel.heard(view, url, request.isForMainFrame());
            return null;
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri where = request.getUrl();
            String scheme = where.getScheme();
            if (request.isForMainFrame()) {
                aimed(view, where.toString());
                /* A redirect keeps the gesture of the navigation it continues,
                   so a file the reader tapped for stays a file. */
                if (!request.hasGesture()) {
                    unasked(view, where.toString());
                }
            }
            if ("nixie".equals(scheme)) {
                /* A site has no say in the browser's own affairs. The two
                   words our page for a lost address needs, and no other. */
                String word = where.getSchemeSpecificPart();
                if ("retry".equals(word) || "home".equals(word)) {
                    return spoken(where);
                }
                Trace.note("a page's command refused");
                return true;
            }
            if (scheme != null && !scheme.equals("http") && !scheme.equals("https")) {
                elsewhere(where);
                return true;
            }
            return false;
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request,
                android.webkit.WebResourceError problem) {
            if (!request.isForMainFrame()) {
                return;
            }
            String url = request.getUrl().toString();
            Trace.note("lost " + url + " " + problem.getErrorCode());
            /* Drawn now, with the colours of now; going back to it later
               shows the picture as it was taken. */
            view.loadDataWithBaseURL(url, Page.oops(Words.s("lost"), shortOf(url),
                String.valueOf(problem.getDescription())), "text/html", "UTF-8", url);
        }

        /**
         * A certificate refused. The engine reports refusals for every part of
         * a page — a picture, a frame, a counter — not only for the page
         * itself, and does not say which. Only the address the tab was sent to
         * puts up the warning; a refused part is simply left out, and the page
         * the reader is on stays where it is.
         */

        @Override
        public void onReceivedSslError(WebView view, android.webkit.SslErrorHandler keep,
                android.net.http.SslError problem) {
            String url = problem.getUrl();
            keep.cancel();
            if (!wasAimed(view, url)) {
                Trace.note("unsafe part left out " + shortOf(url) + " "
                    + problem.getPrimaryError());
                return;
            }
            Trace.note("unsafe " + url + " " + problem.getPrimaryError());
            view.loadDataWithBaseURL(url, Page.oops(Words.s("unsafe"), shortOf(url),
                certWord(problem.getPrimaryError())), "text/html", "UTF-8", url);
        }

        @Override
        public void onPageStarted(WebView view, String url, android.graphics.Bitmap icon) {
            /* A new page comes in its own words; whether it keeps them is
               settled when there is something of it to see. */
            stopTurning(view);
            sided(view);
            if (view != web()) {
                return;
            }
            if (field.hasFocus()) {
                hideKeys();
            }
            if (hunting()) {
                stopHunt();
            }
            ask.answer(false);
            streak = 0;
            hush();
            paint();
        }

        @Override
        public void onPageCommitVisible(WebView view, String url) {
            carryOn(view);
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            carryOn(view);
            /* A site kept out forgets the visit as soon as the page is done,
               in whichever tab it was. */
            noted(view, url);
            String at = url == null ? null : Uri.parse(url).getHost();
            if (at != null && Jar.mode(Main.this, at) == Jar.OUT) {
                Jar.wipeOne(Main.this, at);
            }
            if (view != web()) {
                return;
            }
            Trace.note("page " + url);
            sided(view);
            legible(view);
            /* The first page that is no longer the wrapper is the article,
               wherever its site sent it on to. */
            if (readWhenLoaded != null && at != null && !at.equals(readWhenLoaded)) {
                readWhenLoaded = null;
                view.postDelayed(new Runnable() {
                    public void run() {
                        readPage();
                    }
                }, 700);
            }
            String path = url == null ? null : Uri.parse(url).getPath();
            if (path != null && path.toLowerCase(java.util.Locale.ROOT).endsWith(".txt")) {
                offerTongue(view, url);
            }
            listen(view);
            settle(view);
            paintPick(view);
            tint(view);
            bead(100);
            paint();
            if (url != null && !url.startsWith("about:") && !url.startsWith("nixie:")
                && !Keep.isSearch(url, search) && !isVeiled(view)) {
                Marks.visit(Main.this, url, titleOf(view));
            }
        }
    }

    private final class Watch extends WebChromeClient {
        /**
         * A page that asks where it is gets an answer. The engine says nothing
         * at all unless this is overridden, which is the worst of the three
         * possible behaviours: neither yes, nor no, just a hang.
         */
        @Override
        public void onGeolocationPermissionsShowPrompt(String origin,
                android.webkit.GeolocationPermissions.Callback back) {
            Trace.note("page asks where " + origin);
            Vault.note(Main.this, hostOf(web()), Words.en("place"), allowed());
            if (allowed()) {
                back.invoke(origin, true, false);
                return;
            }
            waiting = back;
            waitingFor = origin;
            requestPermissions(new String[] {
                android.Manifest.permission.ACCESS_COARSE_LOCATION}, WHERE);
        }

        /**
         * The engine only tells us a page wants a file; the picker is ours to
         * open. Without this a page's attach button does nothing at all, which
         * is how a browser looks finished until someone tries to send a PDF.
         */
        @Override
        public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> back,
                FileChooserParams asked) {
            if (handing != null) {
                handing.onReceiveValue(null);
            }
            handing = back;
            Vault.note(Main.this, hostOf(web()), Words.en("files"), true);
            try {
                startActivityForResult(asked.createIntent(), FILES);
                Trace.note("file chooser open");
                return true;
            } catch (Exception broken) {
                Trace.note("file chooser failed " + broken);
                handing = null;
                return false;
            }
        }

        /** The camera and the microphone, asked for by the page, granted by you. */
        @Override
        public void onPermissionRequest(final PermissionRequest ask) {
            runOnUiThread(new Runnable() {
                public void run() {
                    Trace.note("page asks for " + java.util.Arrays.toString(
                        ask.getResources()));
                    ArrayList<String> need = new ArrayList<String>();
                    String[] wants = ask.getResources();
                    for (int i = 0; i < wants.length; i++) {
                        if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(wants[i])
                            && checkSelfPermission(android.Manifest.permission.CAMERA)
                                != PackageManager.PERMISSION_GRANTED) {
                            need.add(android.Manifest.permission.CAMERA);
                        }
                        if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(wants[i])
                            && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                                != PackageManager.PERMISSION_GRANTED) {
                            need.add(android.Manifest.permission.RECORD_AUDIO);
                        }
                    }
                    Vault.note(Main.this, hostOf(web()),
                        java.util.Arrays.toString(ask.getResources()), need.isEmpty());
                    if (need.isEmpty()) {
                        ask.grant(ask.getResources());
                        return;
                    }
                    begging = ask;
                    requestPermissions(need.toArray(new String[need.size()]), WHERE);
                }
            });
        }

        @Override
        public boolean onJsAlert(WebView view, String url, String message, JsResult result) {
            return question(view, url, message, null, false, false, result, null);
        }

        @Override
        public boolean onJsConfirm(WebView view, String url, String message, JsResult result) {
            return question(view, url, message, null, true, false, result, null);
        }

        @Override
        public boolean onJsPrompt(WebView view, String url, String message, String typed,
                JsPromptResult result) {
            return question(view, url, message, typed == null ? "" : typed, true, false,
                null, result);
        }

        /**
         * The engine's own words for this one are not the page's and not
         * ours, and pages may no longer set them; so the question is asked
         * in the dictionary's words.
         */
        @Override
        public boolean onJsBeforeUnload(WebView view, String url, String message,
                JsResult result) {
            return question(view, url, Words.s("leave_page"), null, true, true, result, null);
        }

        /** A link that asks for its own window gets a tab of its own. */
        @Override
        public boolean onCreateWindow(WebView view, boolean dialog, boolean touched,
                Message answer) {
            WebView child = make();
            if (readIn.containsKey(view)) {
                readIn.put(child, readIn.get(view));
            }
            tabs.add(child);
            live = tabs.size() - 1;
            face();
            WebView.WebViewTransport way = (WebView.WebViewTransport) answer.obj;
            way.setWebView(child);
            answer.sendToTarget();
            Trace.note("new window, tabs " + tabs.size());
            return true;
        }

        @Override
        public void onProgressChanged(WebView view, int value) {
            if (view != web()) {
                return;
            }
            bead(value);
        }

        @Override
        public void onReceivedIcon(WebView view, android.graphics.Bitmap icon) {
            Faces.keep(Main.this, hostOf(view), icon);
        }

        @Override
        public void onReceivedTitle(WebView view, String title) {
            if (view != web()) {
                return;
            }
            paint();
        }
    }

    @Override
    public void onBackPressed() {
        if (ask.up()) {
            ask.answer(false);
            return;
        }
        if (hunting()) {
            stopHunt();
            return;
        }
        if (field.hasFocus()) {
            hideKeys();
            return;
        }
        if (spread) {
            calm();
            return;
        }
        /* A screen of ours has one door, and the system back is that door:
           it must not fall through to the page behind, nor close the tab. */
        if (open()) {
            blob.depart();
            retreat();
            return;
        }
        if (canRetreat()) {
            retreat();
            return;
        }
        if (tabs.size() > 1) {
            drop(live);
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        ask.answer(false);
        closeLeaf();
        /* Leaving for good: the wipe starts now. If the process goes before it
           ends, the next start does it again before any page is shown. */
        for (int i = 0; i < tabs.size(); i++) {
            if (isVeiled(tabs.get(i))) {
                unveil(tabs.get(i));
            }
        }
        if (isFinishing() && Jar.wipes(this)) {
            Jar.wipe(getApplicationContext(), null);
        }
        if (landed != null) {
            try {
                unregisterReceiver(landed);
            } catch (RuntimeException ignored) {
                // never registered, nothing to undo
            }
        }
        keepTabs();
        if (mouth != null) {
            mouth.stop();
            mouth.shutdown();
            mouth = null;
        }
        for (int i = 0; i < tabs.size(); i++) {
            tabs.get(i).destroy();
        }
        tabs.clear();
        Tongue.drop();
        super.onDestroy();
    }
}
