package com.inexpo.app.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.LinkedHashMap;
import java.util.Map;
import com.inexpo.app.R;
import com.inexpo.app.Screen;
import com.inexpo.app.data.Entry;
import com.inexpo.app.data.Repo;
import com.inexpo.app.util.Format;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HistoryFragment extends Fragment implements Screen {
    private static final int LIMIT = 200;
    private LocalDate from, to;
    private String query = "";

    @Override public View onCreateView(@NonNull LayoutInflater in, ViewGroup parent, Bundle state) {
        View v = in.inflate(R.layout.fragment_history, parent, false);
        EditText search = v.findViewById(R.id.search);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                query = s.toString().trim().toLowerCase(Locale.ROOT);
                refresh();
            }
        });
        v.findViewById(R.id.from).setOnClickListener(x -> pick(true));
        v.findViewById(R.id.to).setOnClickListener(x -> pick(false));
        v.findViewById(R.id.clear).setOnClickListener(x -> {
            from = to = null;
            search.setText("");
            refresh();
        });
        return v;
    }

    private void pick(boolean isFrom) {
        LocalDate current = isFrom ? from : to;
        CalendarDialog.show(requireContext(), current == null ? LocalDate.now() : current, d -> {
            if (isFrom) from = d; else to = d;
            if (from != null && to != null && from.isAfter(to)) {
                LocalDate t = from;
                from = to;
                to = t;
            }
            refresh();
        });
    }

    @Override public void onResume() {
        super.onResume();
        refresh();
    }

    @Override public void refresh() {
        View v = getView();
        if (v == null) return;
        ((TextView) v.findViewById(R.id.from)).setText("From: " + (from == null ? "any" : Format.date(from)));
        ((TextView) v.findViewById(R.id.to)).setText("To: " + (to == null ? "any" : Format.date(to)));
        v.findViewById(R.id.clear).setVisibility(
                from != null || to != null || !query.isEmpty() ? View.VISIBLE : View.GONE);
        long start = from == null ? 0 : Format.startOfDay(from);
        long end = Format.endOfDay(to == null ? LocalDate.now() : to);
        Map<LocalDate, List<Entry>> days = new LinkedHashMap<>();
        for (Entry e : new Repo(requireContext()).expenses(start, end)) {
            String text = (e.note + " " + e.category + " " + e.type + " " + BigDecimal.valueOf(e.paise, 2).toPlainString())
                    .toLowerCase(Locale.ROOT);
            if (!text.contains(query)) continue;
            LocalDate day = Format.dateTime(e.time).toLocalDate();
            if (!days.containsKey(day)) days.put(day, new ArrayList<>());
            days.get(day).add(e);
        }
        LinearLayout box = v.findViewById(R.id.list);
        box.removeAllViews();
        if (days.isEmpty()) Boxes.note(box, "No matching entries.");
        int shown = 0;
        for (Map.Entry<LocalDate, List<Entry>> day : days.entrySet()) {
            if (shown >= LIMIT) {
                Boxes.note(box, "Use search or dates to see older entries.");
                break;
            }
            long in = 0, out = 0;
            for (Entry e : day.getValue()) { if (e.isIncome()) in += e.paise; else out += e.paise; }
            String total = in > 0 && out > 0 ? "In " + Format.money(in) + " · Out " + Format.money(out)
                    : in > 0 ? "+" + Format.money(in) : Format.money(out);
            Boxes.heading(box, Format.date(day.getKey()), total);
            LinearLayout card = Boxes.card(box);
            for (Entry e : day.getValue()) Boxes.expense(card, e, this::refresh);
            shown += day.getValue().size();
        }
    }
}
