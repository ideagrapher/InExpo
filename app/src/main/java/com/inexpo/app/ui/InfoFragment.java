package com.inexpo.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import com.inexpo.app.R;
import com.inexpo.app.Screen;

/** A plain text page: privacy policy, terms, licences and so on. */
public class InfoFragment extends Fragment implements Screen {
    static InfoFragment of(String title, String body) {
        InfoFragment f = new InfoFragment();
        Bundle b = new Bundle();
        b.putString("title", title);
        b.putString("body", body);
        f.setArguments(b);
        return f;
    }

    @Override public View onCreateView(@NonNull LayoutInflater in, ViewGroup parent, Bundle state) {
        View v = in.inflate(R.layout.fragment_info, parent, false);
        v.findViewById(R.id.back).setOnClickListener(x -> getParentFragmentManager().popBackStack());
        ((TextView) v.findViewById(R.id.page_title)).setText(requireArguments().getString("title"));
        ((TextView) v.findViewById(R.id.body)).setText(requireArguments().getString("body"));
        return v;
    }

    @Override public void refresh() { }
}
