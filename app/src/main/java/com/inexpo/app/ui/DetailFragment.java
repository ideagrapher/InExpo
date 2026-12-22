package com.inexpo.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import android.widget.LinearLayout;
import com.inexpo.app.R;
import com.inexpo.app.Screen;
import com.inexpo.app.data.Entry;
import com.inexpo.app.data.Folder;
import com.inexpo.app.data.Repo;
import com.inexpo.app.util.Format;
import java.util.List;

public class DetailFragment extends Fragment implements Screen {
    static DetailFragment of(long id) {
        DetailFragment f = new DetailFragment();
        Bundle b = new Bundle();
        b.putLong("id", id);
        f.setArguments(b);
        return f;
    }

    private long folderId() { return requireArguments().getLong("id"); }

    @Override public View onCreateView(@NonNull LayoutInflater in, ViewGroup parent, Bundle state) {
        View v = in.inflate(R.layout.fragment_detail, parent, false);
        v.findViewById(R.id.back).setOnClickListener(x -> getParentFragmentManager().popBackStack());
        v.findViewById(R.id.folder_more).setOnClickListener(this::folderMenu);
        return v;
    }

    private void folderMenu(View anchor) {
        Folder f = new Repo(requireContext()).folder(folderId());
        if (f == null) return;
        Ui.menu(anchor,
                () -> FolderSheet.show(requireContext(), f, this::refresh),
                () -> Ui.confirmDelete(requireContext(),
                        "Delete the folder \"" + f.name + "\" and all its entries?", () -> {
                            new Repo(requireContext()).deleteFolder(f.id);
                            getParentFragmentManager().popBackStack();
                        }));
    }

    @Override public void onResume() {
        super.onResume();
        refresh();
    }

    @Override public boolean hasAdd() { return true; }

    @Override public void onAdd() { EntrySheet.show(requireContext(), null, folderId(), this::refresh); }

    @Override public void refresh() {
        View v = getView();
        if (v == null) return;
        Repo repo = new Repo(requireContext());
        Folder f = repo.folder(folderId());
        if (f == null) return;
        ((TextView) v.findViewById(R.id.folder_title)).setText(f.name);
        ((TextView) v.findViewById(R.id.folder_about)).setText(f.description);

        long income = 0, expense = 0;
        LinearLayout box = v.findViewById(R.id.list);
        box.removeAllViews();
        List<Entry> entries = repo.txns(f.id);
        if (!entries.isEmpty()) Boxes.heading(box, "Entries", null);
        for (Entry e : entries) {
            boolean in = e.isIncome();
            if (in) income += e.paise; else expense += e.paise;
            Boxes.rowIcon(Boxes.card(box), in ? R.drawable.ic_arrow_down : R.drawable.ic_arrow_up,
                    Boxes.color(requireContext(), in ? R.color.income : R.color.expense),
                    e.note.isEmpty() ? (in ? "Income" : "Expense") : e.note,
                    (in ? "Income" : "Expense") + " · " + Format.dateTimeText(e.time),
                    (in ? "+" : "−") + Format.money(e.paise), in ? R.color.income : R.color.expense, null,
                    anchor -> Ui.menu(anchor,
                            () -> EntrySheet.show(requireContext(), e, f.id, this::refresh),
                            () -> Ui.confirmDelete(requireContext(),
                                    "Delete this entry of " + Format.money(e.paise) + "?", () -> {
                                        new Repo(requireContext()).deleteTxn(e);
                                        refresh();
                                    })));
        }
        Boxes.totals(v.findViewById(R.id.stats), income, expense);
    }
}
