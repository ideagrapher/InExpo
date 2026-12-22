package com.inexpo.app;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

/** Logo and "from ideagrapher" for a moment, then the app. */
public class SplashActivity extends AppCompatActivity {
    private static final long SHOW_MS = 1200;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable go = () -> {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_splash);
        int purple = ContextCompat.getColor(this, R.color.purple);
        getWindow().setStatusBarColor(purple);
        getWindow().setNavigationBarColor(purple);
        creatorFont();
    }

    /**
     * Uses res/font/righteous.ttf when it has been added. Looked up by name, so the app still builds and
     * runs with the normal font if the file is missing.
     */
    private void creatorFont() {
        int id = getResources().getIdentifier("righteous", "font", getPackageName());
        if (id == 0) return;
        try {
            Typeface face = ResourcesCompat.getFont(this, id);
            if (face != null) ((TextView) findViewById(R.id.creator)).setTypeface(face);
        } catch (Exception ignored) {
            // keep the default font
        }
    }

    @Override protected void onStart() {
        super.onStart();
        handler.postDelayed(go, SHOW_MS);
    }

    @Override protected void onStop() {
        super.onStop();
        handler.removeCallbacks(go);
    }
}
