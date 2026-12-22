package com.inexpo.app.ui;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import com.inexpo.app.R;
import com.inexpo.app.Screen;
import com.inexpo.app.data.Entry;
import com.inexpo.app.data.Repo;
import com.inexpo.app.util.Format;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;

/** Charts for expenses or for income, switched at the top. */
public class AnalysisFragment extends Fragment implements Screen {
    private int mode = 0;   // 0 expense, 1 income

    @Override public View onCreateView(@NonNull LayoutInflater in, ViewGroup parent, Bundle state) {
        View v = in.inflate(R.layout.fragment_analysis, parent, false);
        if (state != null) mode = state.getInt("mode", 0);
        Segment.bind(v.findViewById(R.id.seg_type), new String[]{"Expense", "Income"}, mode,
                new int[]{Boxes.color(requireContext(), R.color.expense), Boxes.color(requireContext(), R.color.income)},
                i -> { mode = i; refresh(); });
        return v;
    }

    @Override public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("mode", mode);
    }

    @Override public void onResume() {
        super.onResume();
        refresh();
    }

    @Override public void refresh() {
        View v = getView();
        if (v == null) return;
        boolean income = mode == 1;
        String[] names = income ? EntrySheet.INCOME_CATEGORIES : EntrySheet.CATEGORIES;
        int green = Boxes.color(requireContext(), R.color.income), red = Boxes.color(requireContext(), R.color.expense);

        YearMonth first = YearMonth.now().minusMonths(5);
        long[] months = new long[6];
        String[] labels = new String[6];
        for (int i = 0; i < 6; i++) labels[i] = first.plusMonths(i).format(DateTimeFormatter.ofPattern("MMM"));
        long[] categories = new long[names.length];
        long total = 0, otherMonth = 0;
        for (Entry e : new Repo(requireContext())
                .expenses(Format.startOfDay(first.atDay(1)), Format.endOfDay(LocalDate.now()))) {
            YearMonth m = YearMonth.from(Format.dateTime(e.time));
            if (e.isIncome() != income) {
                if (m.equals(first.plusMonths(5))) otherMonth += e.paise;
                continue;
            }
            for (int i = 0; i < 6; i++) if (first.plusMonths(i).equals(m)) months[i] += e.paise;
            int c = Arrays.asList(names).indexOf(e.category);
            categories[c < 0 ? categories.length - 1 : c] += e.paise;
            total += e.paise;
        }

        ((TextView) v.findViewById(R.id.empty)).setText(income
                ? "No income yet. Add income on Home, or accept a credit SMS."
                : "Not enough expense data yet.");
        v.findViewById(R.id.empty).setVisibility(total == 0 ? View.VISIBLE : View.GONE);
        v.findViewById(R.id.charts).setVisibility(total == 0 ? View.GONE : View.VISIBLE);

        ((TextView) v.findViewById(R.id.label_main)).setText(income ? "Earned this month" : "Spent this month");
        ((TextView) v.findViewById(R.id.label_top)).setText(income ? "Top source" : "Top category");
        ((TextView) v.findViewById(R.id.label_other)).setText(income ? "Spent this month" : "Income this month");
        ((TextView) v.findViewById(R.id.label_left)).setText(income ? "Saved this month" : "Left this month");
        ((TextView) v.findViewById(R.id.title_bars)).setText(income ? "Month-wise income" : "Month-wise expense");
        ((TextView) v.findViewById(R.id.title_donut)).setText(income
                ? "Source-wise, last 6 months" : "Category-wise, last 6 months");

        ChartView bars = v.findViewById(R.id.bars);
        bars.barColor(income ? green : 0);
        bars.bars(months, labels);
        ((ChartView) v.findViewById(R.id.donut)).donut(categories);

        int best = 0;
        for (int i = 1; i < categories.length; i++) if (categories[i] > categories[best]) best = i;
        TextView main = v.findViewById(R.id.this_month);
        main.setText(Format.money(months[5]));
        main.setTextColor(income ? green : Boxes.color(requireContext(), R.color.fg));
        v.findViewById(R.id.income_row).setVisibility(otherMonth > 0 ? View.VISIBLE : View.GONE);
        TextView other = v.findViewById(R.id.income_month);
        other.setText(Format.money(otherMonth));
        other.setTextColor(income ? red : green);
        ((TextView) v.findViewById(R.id.left_month)).setText(Format.money(income ? months[5] - otherMonth : otherMonth - months[5]));
        ((TextView) v.findViewById(R.id.top_category)).setText(total == 0 ? "None" : names[best]);

        LinearLayout legend = v.findViewById(R.id.legend);
        legend.removeAllViews();
        for (int i = 0; i < categories.length && total > 0; i++) {
            if (categories[i] == 0) continue;
            int percent = (int) Math.round(100.0 * categories[i] / total);
            View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_category, legend, false);
            TextView name = row.findViewById(R.id.cat_name);
            name.setText(names[i]);
            name.setCompoundDrawablePadding(Boxes.dp(requireContext(), 8));
            name.setCompoundDrawablesRelativeWithIntrinsicBounds(Cat.icon(names[i], income), 0, 0, 0);
            name.setCompoundDrawableTintList(ColorStateList.valueOf(ChartView.COLORS[i]));
            ((TextView) row.findViewById(R.id.cat_value)).setText(Format.money(categories[i]) + " · " + percent + "%");
            ProgressBar bar = row.findViewById(R.id.cat_bar);
            bar.setProgress(percent);
            bar.setProgressTintList(ColorStateList.valueOf(ChartView.COLORS[i]));
            legend.addView(row);
        }
    }
}
