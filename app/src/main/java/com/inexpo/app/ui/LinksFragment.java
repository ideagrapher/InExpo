package com.inexpo.app.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import com.inexpo.app.R;
import com.inexpo.app.Screen;

/** A page of rows that open GitHub in the browser (Contact Support, GitHub Repository, Rate InExpo). */
public class LinksFragment extends Fragment implements Screen {
    /** One row. icon is a drawable id. */
    static final class Item {
        final int icon;
        final String title, sub, url;
        Item(int icon, String title, String sub, String url) {
            this.icon = icon;
            this.title = title;
            this.sub = sub;
            this.url = url;
        }
    }

    static LinksFragment of(String title, String body, String note, Item[] items) {
        LinksFragment f = new LinksFragment();
        Bundle b = new Bundle();
        b.putString("title", title);
        b.putString("body", body);
        b.putString("note", note);
        String[] data = new String[items.length * 4];
        for (int i = 0; i < items.length; i++) {
            data[i * 4] = String.valueOf(items[i].icon);
            data[i * 4 + 1] = items[i].title;
            data[i * 4 + 2] = items[i].sub;
            data[i * 4 + 3] = items[i].url;
        }
        b.putStringArray("items", data);
        f.setArguments(b);
        return f;
    }

    @Override public View onCreateView(@NonNull LayoutInflater in, ViewGroup parent, Bundle state) {
        View v = in.inflate(R.layout.fragment_links, parent, false);
        Bundle a = requireArguments();
        v.findViewById(R.id.back).setOnClickListener(x -> getParentFragmentManager().popBackStack());
        ((TextView) v.findViewById(R.id.page_title)).setText(a.getString("title"));
        ((TextView) v.findViewById(R.id.body)).setText(a.getString("body"));
        ((TextView) v.findViewById(R.id.note)).setText(a.getString("note"));
        LinearLayout list = v.findViewById(R.id.list);
        String[] d = a.getStringArray("items");
        for (int i = 0; d != null && i + 3 < d.length; i += 4) {
            String url = d[i + 3];
            Menus.add(list, Integer.parseInt(d[i]), d[i + 1], d[i + 2], false, () -> open(url));
        }
        return v;
    }

    private void open(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(requireContext(), "No browser found on this phone.", Toast.LENGTH_LONG).show();
        }
    }

    @Override public void refresh() { }
}
