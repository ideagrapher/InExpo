package com.inexpo.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import com.inexpo.app.MainActivity;
import com.inexpo.app.R;
import com.inexpo.app.Screen;
import com.inexpo.app.data.Folder;
import com.inexpo.app.data.Repo;
import com.inexpo.app.util.Format;
import java.util.List;

public class CollectionFragment extends Fragment implements Screen {

    @Override public View onCreateView(@NonNull LayoutInflater in, ViewGroup parent, Bundle state) {
        return in.inflate(R.layout.fragment_collection, parent, false);
    }

    @Override public void onResume() {
        super.onResume();
        refresh();
    }

    @Override public boolean hasAdd() { return true; }

    @Override public void onAdd() { FolderSheet.show(requireContext(), null, this::refresh); }

    @Override public void refresh() {
        View v = getView();
        if (v == null) return;
        LinearLayout box = v.findViewById(R.id.list);
        box.removeAllViews();
        List<Folder> folders = new Repo(requireContext()).folders();
        if (folders.isEmpty()) Boxes.note(box, "No collections yet. Tap + to create one.");
        for (Folder f : folders) {
            View card = LayoutInflater.from(requireContext()).inflate(R.layout.item_folder, box, false);
            ((TextView) card.findViewById(R.id.folder_name_text)).setText(f.name);
            ((TextView) card.findViewById(R.id.folder_sub)).setText(
                    (f.description.isEmpty() ? "" : f.description + " · ")
                            + "Updated " + Format.date(Format.dateTime(f.updatedAt).toLocalDate()));
            Boxes.totals(card.findViewById(R.id.stats), f.income, f.expense);
            card.setOnClickListener(x -> ((MainActivity) requireActivity()).open(DetailFragment.of(f.id)));
            card.findViewById(R.id.row_more).setOnClickListener(anchor -> Ui.menu(anchor,
                    () -> FolderSheet.show(requireContext(), f, this::refresh),
                    () -> Ui.confirmDelete(requireContext(),
                            "Delete the folder \"" + f.name + "\" and all its entries?", () -> {
                                new Repo(requireContext()).deleteFolder(f.id);
                                refresh();
                            })));
            box.addView(card);
        }
    }
}
