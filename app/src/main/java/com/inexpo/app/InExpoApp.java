package com.inexpo.app;

import android.app.Application;
import com.inexpo.app.data.Prefs;

public class InExpoApp extends Application {
    @Override public void onCreate() {
        super.onCreate();
        new Prefs(this).applyTheme();
    }
}
