package io.github.shumtugle.nixie;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;

import java.util.ArrayList;
import java.util.List;

/**
 * Translation, asked of someone else.
 *
 * The browser does not translate. It hands lines of text to an application
 * that does, and puts the answers back where the lines came from. That
 * application keeps the engine, the models and the megabytes; the browser
 * keeps its size and learns nothing about any of it.
 *
 * The two talk over a bound service and plain messages — no library on
 * either side. What goes out is a list of lines with their numbers and the
 * language wanted; what comes back is the same numbers with the lines
 * translated. Nothing else is said: not the address, not the title, not
 * which tab it came from.
 *
 * Until such an application exists, a proving mode answers instead, marking
 * every line rather than translating it, so the harder half — taking a live
 * page apart and putting it back together — can be tried on its own.
 */
final class Tongue {

    /** The application asked for translation, and the errand it answers to. */
    static final String WHO = "io.github.shumtugle.tolk";
    static final String ERRAND = "io.github.shumtugle.tolk.TRANSLATE";

    /** What travels in a message. */
    static final int ASK = 1;
    static final int ANSWER = 2;
    static final String FROM = "from";
    static final String INTO = "into";
    static final String MARKS = "marks";
    static final String LINES = "lines";
    static final String TROUBLE = "trouble";

    /** A binder transaction is about a megabyte; lines go in smaller armfuls. */
    private static final int ARMFUL = 48 * 1024;
    private static final long PATIENCE = 30000L;

    interface Done {
        /** Translated lines in the order they were given, or null when nothing came. */
        void back(String[] lines);
    }

    private Tongue() {
    }

    /** Whether a translator is installed and answering. */
    static boolean about(Context context) {
        Intent errand = new Intent(ERRAND).setPackage(WHO);
        return !context.getPackageManager().queryIntentServices(errand, 0).isEmpty();
    }

    /**
     * Hands the lines over, armful by armful, and calls back once with all
     * of them. In proving mode, or when nothing answers, the lines come back
     * marked instead of translated.
     */
    static void turn(final Context context, final List<String> lines, final String into,
                     final boolean proving, final Done done) {
        if (lines.isEmpty()) {
            done.back(new String[0]);
            return;
        }
        if (proving || !about(context)) {
            String[] out = new String[lines.size()];
            for (int i = 0; i < out.length; i++) {
                out[i] = "\u00BB " + lines.get(i);
            }
            Trace.note("translation proved, not done, " + out.length + " lines");
            done.back(out);
            return;
        }
        new Errand(context, lines, into, done).start();
    }

    /** One conversation with the translator, from binding to the last armful. */
    private static final class Errand {
        private final Context context;
        private final List<String> lines;
        private final String into;
        private final Done done;
        private final String[] out;
        private final Handler clock = new Handler(Looper.getMainLooper());
        private Messenger theirs;
        private Messenger ours;
        private ServiceConnection line;
        private int at;
        private boolean over;

        Errand(Context context, List<String> lines, String into, Done done) {
            this.context = context.getApplicationContext();
            this.lines = lines;
            this.into = into;
            this.done = done;
            this.out = new String[lines.size()];
        }

        void start() {
            ours = new Messenger(new Handler(Looper.getMainLooper()) {
                @Override
                public void handleMessage(Message answer) {
                    heard(answer);
                }
            });
            line = new ServiceConnection() {
                public void onServiceConnected(ComponentName who, IBinder binder) {
                    theirs = new Messenger(binder);
                    send();
                }

                public void onServiceDisconnected(ComponentName who) {
                    end(false);
                }
            };
            clock.postDelayed(new Runnable() {
                public void run() {
                    if (!over) {
                        Trace.note("the translator did not answer in time");
                        end(false);
                    }
                }
            }, PATIENCE);
            try {
                Intent errand = new Intent(ERRAND).setPackage(WHO);
                if (!context.bindService(errand, line, Context.BIND_AUTO_CREATE)) {
                    end(false);
                }
            } catch (RuntimeException broken) {
                Trace.note("the translator refused the errand");
                end(false);
            }
        }

        private void send() {
            if (over) {
                return;
            }
            ArrayList<String> armful = new ArrayList<String>();
            ArrayList<Integer> marks = new ArrayList<Integer>();
            int weight = 0;
            while (at < lines.size()) {
                String one = lines.get(at);
                if (!armful.isEmpty() && weight + one.length() * 2 > ARMFUL) {
                    break;
                }
                marks.add(at);
                armful.add(one);
                weight += one.length() * 2;
                at++;
            }
            if (armful.isEmpty()) {
                end(true);
                return;
            }
            int[] numbers = new int[marks.size()];
            for (int i = 0; i < numbers.length; i++) {
                numbers[i] = marks.get(i);
            }
            Bundle said = new Bundle();
            said.putString(FROM, "");
            said.putString(INTO, into);
            said.putIntArray(MARKS, numbers);
            said.putStringArray(LINES, armful.toArray(new String[0]));
            Message ask = Message.obtain(null, ASK);
            ask.setData(said);
            ask.replyTo = ours;
            try {
                theirs.send(ask);
            } catch (RemoteException broken) {
                Trace.note("the errand was lost on the way");
                end(false);
            }
        }

        private void heard(Message answer) {
            if (over || answer.what != ANSWER || answer.getData() == null) {
                return;
            }
            Bundle said = answer.getData();
            if (said.getString(TROUBLE) != null) {
                Trace.note("the translator is unable: " + said.getString(TROUBLE));
                end(false);
                return;
            }
            int[] marks = said.getIntArray(MARKS);
            String[] got = said.getStringArray(LINES);
            if (marks != null && got != null) {
                for (int i = 0; i < marks.length && i < got.length; i++) {
                    if (marks[i] >= 0 && marks[i] < out.length) {
                        out[marks[i]] = got[i];
                    }
                }
            }
            send();
        }

        private void end(boolean well) {
            if (over) {
                return;
            }
            over = true;
            try {
                if (line != null) {
                    context.unbindService(line);
                }
            } catch (RuntimeException ignored) {
                // never bound, or already gone
            }
            if (!well) {
                done.back(null);
                return;
            }
            for (int i = 0; i < out.length; i++) {
                if (out[i] == null) {
                    out[i] = lines.get(i);
                }
            }
            Trace.note("translated lines " + out.length);
            done.back(out);
        }
    }
}
