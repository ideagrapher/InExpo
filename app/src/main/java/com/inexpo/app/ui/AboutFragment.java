package com.inexpo.app.ui;

import android.content.Intent;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import com.inexpo.app.MainActivity;
import com.inexpo.app.R;
import com.inexpo.app.Screen;
import com.inexpo.app.util.Links;

public class AboutFragment extends Fragment implements Screen {
    private static final String PRIVACY =
            "Your data stays on this phone. InExpo has no internet permission and sends nothing anywhere.\n\n"
            + "SMS: with your permission, InExpo reads new messages, and recent ones when you ask it to, "
            + "to find bank debits. It stores only the amount, payee name and time, not the message.\n\n"
            + "Profile: the name, picture, phone and email you enter are stored only on this phone.\n\n"
            + "Backup: the backup file is not encrypted. Keep it somewhere safe.\n\n"
            + "Deleting: Clear all data or uninstalling removes the app's data.";
    private static final String TERMS =
            "InExpo is provided as it is, without any warranty.\n\n"
            + "SMS detection can miss or misread a message. Check every entry before you rely on it.\n\n"
            + "InExpo is a record keeping tool. It does not give financial advice.\n\n"
            + "You are responsible for keeping backups of your data.";
    private static final String LICENSES =
            "AndroidX AppCompat\nApache License 2.0\n\n"
            + "Material Components for Android\nApache License 2.0\n\n"
            + "JUnit 4 (used for tests only)\nEclipse Public License 1.0\n\n"
            + "Apache License 2.0: apache.org/licenses/LICENSE-2.0";

    @Override public View onCreateView(@NonNull LayoutInflater in, ViewGroup parent, Bundle state) {
        View v = in.inflate(R.layout.fragment_about, parent, false);
        v.findViewById(R.id.back).setOnClickListener(x -> getParentFragmentManager().popBackStack());

        LinearLayout legal = v.findViewById(R.id.legal);
        page(legal, "Privacy Policy", PRIVACY);
        page(legal, "Terms & Conditions", TERMS);
        Menus.add(legal, 0, "Contact Support", "", false, this::contact);
        Menus.add(legal, 0, "GitHub Repository", "", false, this::repository);

        LinearLayout more = v.findViewById(R.id.more);
        Menus.add(more, 0, "Rate InExpo", "", false, this::rate);
        Menus.add(more, 0, "Share App", "", false, this::share);
        page(more, "App Credits", "Created by ideagrapher\n\nSpecial thanks to Claude, the AI assistant by Anthropic.");
        page(more, "Open Source Licenses", LICENSES);
        return v;
    }

    private void page(LinearLayout list, String title, String body) {
        Menus.add(list, 0, title, "", false,
                () -> ((MainActivity) requireActivity()).open(InfoFragment.of(title, body)));
    }

    private void contact() {
        String note = "Opens GitHub in your browser. Bug reports only add the app and Android version.";
        ((MainActivity) requireActivity()).open(LinksFragment.of("Contact Support",
                "Found a problem or have an idea? Tell us on GitHub. Please do not post real bank SMS or account numbers.",
                note, new LinksFragment.Item[]{
                new LinksFragment.Item(R.drawable.ic_bug, "Report a bug", "App and Android version are filled in", Links.bug(appVersion(), androidVersion())),
                new LinksFragment.Item(R.drawable.ic_bulb, "Request a feature", "Suggest an improvement", Links.FEATURE),
                new LinksFragment.Item(R.drawable.ic_chat, "Ask a question", "Discussions, Q&A", Links.QA)}));
    }

    private void repository() {
        ((MainActivity) requireActivity()).open(LinksFragment.of("GitHub Repository",
                "InExpo is open to read. The code, new releases and the list of known problems are on GitHub.",
                "github.com/" + Links.OWNER + "/InExpo", new LinksFragment.Item[]{
                new LinksFragment.Item(R.drawable.ic_code, "Open repository", "Source code and README", Links.REPO),
                new LinksFragment.Item(R.drawable.ic_tag, "Releases", "Download updates and read the changelog", Links.RELEASES),
                new LinksFragment.Item(R.drawable.ic_bug, "Open issues", "Known bugs and requests", Links.ISSUES),
                new LinksFragment.Item(R.drawable.ic_person, "Created by " + Links.OWNER, "GitHub profile", Links.PROFILE)}));
    }

    private void rate() {
        ((MainActivity) requireActivity()).open(LinksFragment.of("Rate InExpo",
                "InExpo is not on an app store, so ratings and reviews are on GitHub. A star is a quick rating. A review lets you say why.",
                "Both are public and need a free GitHub account.", new LinksFragment.Item[]{
                new LinksFragment.Item(R.drawable.ic_star, "Star on GitHub", "Open the repository and tap Star", Links.REPO),
                new LinksFragment.Item(R.drawable.ic_chat, "Write a review", "Discussions, Reviews", Links.REVIEWS)}));
    }

    private String appVersion() {
        try {
            PackageInfo p = requireContext().getPackageManager().getPackageInfo(requireContext().getPackageName(), 0);
            return p.versionName == null ? "" : p.versionName;
        } catch (Exception e) {
            return "";
        }
    }

    private static String androidVersion() {
        return "Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")";
    }

    private void share() {
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, Links.SHARE_TEXT);
        startActivity(Intent.createChooser(send, "Share InExpo"));
    }

    @Override public void refresh() { }
}
