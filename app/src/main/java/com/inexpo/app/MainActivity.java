package com.inexpo.app;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.inexpo.app.data.Prefs;
import com.inexpo.app.sms.SmsAccess;
import com.inexpo.app.ui.*;

public class MainActivity extends AppCompatActivity {
    private static final int[] TABS = {R.id.tab_home, R.id.tab_collection, R.id.tab_analysis, R.id.tab_history};
    private int tab = 0;
    private final ActivityResultLauncher<String[]> askSms =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), r -> { });

    @Override protected void attachBaseContext(Context base) {
        Configuration c = new Configuration(base.getResources().getConfiguration());
        c.fontScale = c.fontScale * new Prefs(base).fontScale();
        super.attachBaseContext(base.createConfigurationContext(c));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        FloatingActionButton fab = findViewById(R.id.fab);
        View nav = findViewById(R.id.nav);

        getSupportFragmentManager().registerFragmentLifecycleCallbacks(
                new FragmentManager.FragmentLifecycleCallbacks() {
                    @Override public void onFragmentResumed(@NonNull FragmentManager fm, @NonNull Fragment f) {
                        if (!(f instanceof Screen)) return;
                        fab.setVisibility(((Screen) f).hasAdd() ? View.VISIBLE : View.GONE);
                        nav.setVisibility(f instanceof HomeFragment || f instanceof CollectionFragment
                                || f instanceof DetailFragment || f instanceof AnalysisFragment
                                || f instanceof HistoryFragment ? View.VISIBLE : View.GONE);
                    }
                }, false);

        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            findViewById(TABS[i]).setOnClickListener(v -> show(index));
        }
        fab.setOnClickListener(v -> {
            Fragment f = current();
            if (f instanceof Screen) ((Screen) f).onAdd();
        });
        if (state == null) {
            show(0);
            askSmsOnce();
        } else {
            tab = state.getInt("tab", 0);
            highlight();
        }
    }

    /** Without this the app says detection is on but never receives an SMS. */
    private void askSmsOnce() {
        Prefs prefs = new Prefs(this);
        if (prefs.askedSms() || !prefs.smsOn()) return;
        prefs.setAskedSms();
        new MaterialAlertDialogBuilder(this)
                .setTitle("Detect expenses from SMS?")
                .setMessage("InExpo can read bank debit SMS on this phone and ask you to add them. "
                        + "Nothing leaves the phone.")
                .setNegativeButton("Not now", null)
                .setPositiveButton("Allow", (d, w) -> askSms.launch(SmsAccess.permissions()))
                .show();
    }

    @Override protected void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tab", tab);
    }

    private void show(int index) {
        tab = index;
        Fragment f = index == 1 ? new CollectionFragment()
                : index == 2 ? new AnalysisFragment()
                : index == 3 ? new HistoryFragment()
                : new HomeFragment();
        getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        getSupportFragmentManager().beginTransaction().replace(R.id.container, f).commit();
        highlight();
    }

    private void highlight() {
        for (int i = 0; i < TABS.length; i++) {
            ImageView t = findViewById(TABS[i]);
            if (i == tab) t.setBackgroundResource(R.drawable.bg_tab_on);
            else t.setBackground(null);
            t.setColorFilter(ContextCompat.getColor(this, i == tab ? R.color.purple : R.color.mut));
        }
    }

    private Fragment current() {
        return getSupportFragmentManager().findFragmentById(R.id.container);
    }

    /** Open a screen on top of the current tab; the Back button returns. */
    public void open(Fragment f) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.container, f).addToBackStack(null).commit();
    }

    // Picks up changes made from the SMS notification while the app was open.
    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        Fragment f = current();
        if (hasFocus && f instanceof Screen && f.getView() != null) ((Screen) f).refresh();
    }
}
