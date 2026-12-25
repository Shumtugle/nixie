package io.github.shumtugle.nixie;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/**
 * The step between a launcher shortcut and the browser. A shortcut clears
 * the task it starts in; starting the browser from here, in a task of its
 * own, would otherwise close the browser that is already open and make it
 * again. This window shows nothing, hands the request to the browser that
 * is there, and is gone.
 */
public final class Hop extends Activity {

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Intent in = getIntent();
        Intent on = new Intent(this, Main.class);
        on.setAction(in == null ? null : in.getAction());
        if (in != null && in.getData() != null) {
            on.setData(in.getData());
        }
        on.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
            | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(on);
        finish();
    }
}
