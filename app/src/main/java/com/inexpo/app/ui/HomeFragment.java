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
import com.inexpo.app.data.Entry;
import com.inexpo.app.sms.SmsParser;
import com.inexpo.app.data.Prefs;
import com.inexpo.app.data.Repo;
import com.inexpo.app.util.Format;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment implements Screen {
    private static final int LIMIT = 100;
    private static final int[] CHIPS = {R.id.chip_1d, R.id.chip_1w, R.id.chip_1m, R.id.chip_6m, R.id.chip_1y};
    private static final String[] RANGES = {"1D", "1W", "1M", "6M", "1Y"};
    private String range = "1M";

    @Override public View onCreateView(@NonNull LayoutInflater in, ViewGroup parent, Bundle state) {
        View v = in.inflate(R.layout.fragment_home, parent, false);
        if (state != null) range = state.getString("range", "1M");
        v.findViewById(R.id.avatar).setOnClickListener(x -> ((MainActivity) requireActivity()).open(new AccountFragment()));
        for (int i = 0; i < CHIPS.length; i++) {
            String value = RANGES[i];
            v.findViewById(CHIPS[i]).setOnClickListener(x -> {
                range = value;
                refresh();
            });
        }
        return v;
    }

    @Override public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("range", range);
    }

    @Override public void onResume() {
        super.onResume();
        refresh();
    }

    @Override public boolean hasAdd() { return true; }

    @Override public void onAdd() { EntrySheet.show(requireContext(), null, 0, this::refresh); }

    @Override public void refresh() {
        View v = getView();
        if (v == null) return;
        for (int i = 0; i < CHIPS.length; i++) {
            TextView chip = v.findViewById(CHIPS[i]);
            boolean on = RANGES[i].equals(range);
            chip.setBackgroundResource(on ? R.drawable.bg_chip_on : R.drawable.bg_chip);
            chip.setTextColor(Boxes.color(requireContext(), on ? R.color.fg : R.color.on_purple));
        }
        Repo repo = new Repo(requireContext());
        LocalDate today = LocalDate.now();
        LocalDate from = Format.rangeStart(range, today);
        List<Entry> list = repo.expenses(Format.startOfDay(from), Format.endOfDay(today));
        long income = 0, expense = 0;
        List<Entry> now = new ArrayList<>(), earlier = new ArrayList<>();
        for (Entry e : list) {
            if (e.isIncome()) income += e.paise; else expense += e.paise;
            if (e.time >= Format.startOfDay(today)) now.add(e);
            else if (earlier.size() < LIMIT) earlier.add(e);
        }
        // Same rule as Collection: only expense, only income, or both with a balance.
        boolean both = income > 0 && expense > 0;
        ((TextView) v.findViewById(R.id.hero_label)).setText(
                both ? "Balance" : income > 0 ? "Total income" : "Total expenses");
        ((TextView) v.findViewById(R.id.total)).setText(
                Format.money(both ? income - expense : income > 0 ? income : expense));
        LinearLayout heroTotals = v.findViewById(R.id.hero_totals);
        heroTotals.setVisibility(both ? View.VISIBLE : View.GONE);
        if (both) Boxes.totals(heroTotals, income, expense, false);
        ((TextView) v.findViewById(R.id.period)).setText(Format.date(from) + " to " + Format.date(today));
        Ui.face(v.findViewById(R.id.avatar), new Prefs(requireContext()));

        LinearLayout box = v.findViewById(R.id.list);
        box.removeAllViews();
        if (!now.isEmpty()) Boxes.heading(box, "Today", null);
        for (Entry e : now) Boxes.expense(Boxes.card(box), e, this::refresh);
        if (!earlier.isEmpty()) Boxes.heading(box, "Earlier", null);
        for (Entry e : earlier) Boxes.expense(Boxes.card(box), e, this::refresh);
        if (list.isEmpty()) Boxes.note(box, "Nothing here yet. Tap + to add an expense or income.");
        if (list.size() > now.size() + earlier.size()) Boxes.note(box, "Older entries are in History.");
        showProposal(v, repo);
    }

    /** Pending SMS proposals also appear here, in case the notification was missed. */
    private void showProposal(View v, Repo repo) {
        List<Entry> pending = repo.pendingProposals();
        View card = v.findViewById(R.id.proposal);
        card.setVisibility(pending.isEmpty() ? View.GONE : View.VISIBLE);
        if (pending.isEmpty()) return;
        Entry p = pending.get(0);
        ((TextView) v.findViewById(R.id.proposal_text)).setText(
                (pending.size() > 1 ? pending.size() + " waiting. " : "") + "Possible " + (p.isIncome() ? "income" : "expense") + ": " + Format.money(p.paise) + " "
                        + SmsParser.where(p.isIncome(), p.note)
                        + "\n" + Format.dateTimeText(p.time));
        v.findViewById(R.id.agree).setOnClickListener(x -> decide(p.id, true));
        v.findViewById(R.id.reject).setOnClickListener(x -> decide(p.id, false));
    }

    private void decide(long id, boolean agree) {
        new Repo(requireContext()).decideProposal(id, agree);
        refresh();
    }
}
