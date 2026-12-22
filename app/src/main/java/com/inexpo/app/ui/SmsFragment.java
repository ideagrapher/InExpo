package com.inexpo.app.ui;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import com.inexpo.app.R;
import com.inexpo.app.Screen;
import com.inexpo.app.data.Prefs;
import com.inexpo.app.sms.SmsAccess;
import com.inexpo.app.sms.SmsParser;
import com.inexpo.app.util.Format;

/** Shows why detection may not work, and lets the user test a message. */
public class SmsFragment extends Fragment implements Screen {
    private final ActivityResultLauncher<String[]> ask =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), r -> refresh());

    @Override public View onCreateView(@NonNull LayoutInflater in, ViewGroup parent, Bundle state) {
        View v = in.inflate(R.layout.fragment_sms, parent, false);
        v.findViewById(R.id.back).setOnClickListener(x -> getParentFragmentManager().popBackStack());
        v.findViewById(R.id.allow).setOnClickListener(x -> ask.launch(SmsAccess.permissions()));
        v.findViewById(R.id.toggle).setOnClickListener(x -> {
            Prefs p = new Prefs(requireContext());
            p.setSmsOn(!p.smsOn());
            refresh();
        });
        v.findViewById(R.id.settings).setOnClickListener(x -> startActivity(new Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", requireContext().getPackageName(), null))));
        v.findViewById(R.id.scan).setOnClickListener(x -> scan());
        v.findViewById(R.id.test).setOnClickListener(x -> {
            EditText sample = v.findViewById(R.id.sample);
            SmsParser.Result r = SmsParser.parse(sample.getText().toString());
            ((TextView) v.findViewById(R.id.result)).setText(r == null
                    ? "Not detected as an expense or income."
                    : (r.income ? "Detected income: " : "Detected expense: ")
                            + Format.money(r.paise) + " " + SmsParser.where(r.income, r.merchant));
        });
        return v;
    }

    private void scan() {
        if (!SmsAccess.granted(requireContext(), Manifest.permission.READ_SMS)) {
            ask.launch(SmsAccess.permissions());
            return;
        }
        String message;
        try {
            int n = SmsAccess.scanRecent(requireContext(), 3);
            message = n == 0 ? "No new expense SMS found" : n + " found. Open Home to Agree or Cancel.";
        } catch (RuntimeException e) {
            message = "Could not read SMS";
        }
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
    }

    @Override public void onResume() {
        super.onResume();
        refresh();
    }

    @Override public void refresh() {
        View v = getView();
        if (v == null) return;
        boolean on = new Prefs(requireContext()).smsOn();
        String text = "Detection: " + (on ? "On" : "Off")
                + "\nReceive SMS: " + state(Manifest.permission.RECEIVE_SMS)
                + "\nRead SMS: " + state(Manifest.permission.READ_SMS);
        if (Build.VERSION.SDK_INT >= 33) {
            text += "\nNotifications: " + state(Manifest.permission.POST_NOTIFICATIONS);
        }
        text += "\n\nIf a permission stays blocked, open app settings, tap the menu and choose "
                + "Allow restricted settings. RCS chat messages are not SMS and cannot be read.";
        ((TextView) v.findViewById(R.id.status)).setText(text);
        ((Button) v.findViewById(R.id.toggle)).setText(on ? "Turn detection off" : "Turn detection on");
    }

    private String state(String permission) {
        return SmsAccess.granted(requireContext(), permission) ? "Allowed ✓" : "Not allowed ✗";
    }
}
