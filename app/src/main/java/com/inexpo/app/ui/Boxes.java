package com.inexpo.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.inexpo.app.R;
import com.inexpo.app.data.Entry;
import com.inexpo.app.data.Repo;
import com.inexpo.app.util.Format;
import java.util.function.Consumer;

/** Builds the boxed cards, rows and total boxes used on every page. */
final class Boxes {
    private Boxes() { }

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static int color(Context c, int res) { return ContextCompat.getColor(c, res); }

    static LinearLayout card(LinearLayout parent) {
        Context c = parent.getContext();
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundResource(R.drawable.bg_card);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(c, 8);
        parent.addView(box, p);
        return box;
    }

    static void heading(LinearLayout parent, String left, String right) {
        Context c = parent.getContext();
        LinearLayout line = new LinearLayout(c);
        line.setPadding(dp(c, 4), dp(c, 10), dp(c, 4), dp(c, 6));
        TextView l = small(c, left);
        line.addView(l, new LinearLayout.LayoutParams(0, -2, 1f));
        if (right != null) line.addView(small(c, right));
        parent.addView(line);
    }

    static TextView note(LinearLayout parent, String text) {
        Context c = parent.getContext();
        TextView t = small(c, text);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 16), dp(c, 24), dp(c, 16), dp(c, 24));
        parent.addView(t, new LinearLayout.LayoutParams(-1, -2));
        return t;
    }

    private static TextView small(Context c, String text) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(12);
        t.setTextColor(color(c, R.color.mut));
        return t;
    }

    static void row(LinearLayout box, String tile, int tileColor, String title, String subtitle,
                    String amount, int amountColor, Runnable click, Consumer<View> more) {
        build(box, tile, 0, tileColor, title, subtitle, amount, amountColor, click, more);
    }

    /** Same row, but the coloured tile shows an icon instead of a letter. */
    static void rowIcon(LinearLayout box, int icon, int tileColor, String title, String subtitle,
                        String amount, int amountColor, Runnable click, Consumer<View> more) {
        build(box, "", icon, tileColor, title, subtitle, amount, amountColor, click, more);
    }

    private static void build(LinearLayout box, String tile, int icon, int tileColor, String title, String subtitle,
                              String amount, int amountColor, Runnable click, Consumer<View> more) {
        Context c = box.getContext();
        if (box.getChildCount() > 0) {
            View line = new View(c);
            line.setBackgroundColor(color(c, R.color.line));
            box.addView(line, new LinearLayout.LayoutParams(-1, dp(c, 1)));
        }
        View v = LayoutInflater.from(c).inflate(R.layout.item_row, box, false);
        TextView t = v.findViewById(R.id.row_tile);
        t.setText(tile);
        t.setBackgroundTintList(ColorStateList.valueOf(tileColor));
        android.widget.ImageView image = v.findViewById(R.id.row_icon);
        if (icon != 0) {
            image.setImageResource(icon);
            image.setColorFilter(0xFFFFFFFF);
            image.setVisibility(View.VISIBLE);
        }
        ((TextView) v.findViewById(R.id.row_title)).setText(title);
        TextView sub = v.findViewById(R.id.row_subtitle);
        sub.setText(subtitle);
        sub.setVisibility(subtitle.isEmpty() ? View.GONE : View.VISIBLE);
        TextView a = v.findViewById(R.id.row_amount);
        a.setText(amount);
        if (amountColor != 0) a.setTextColor(color(c, amountColor));
        View dots = v.findViewById(R.id.row_more);
        if (more == null) dots.setVisibility(View.GONE);
        else dots.setOnClickListener(more::accept);
        if (click != null) v.setOnClickListener(x -> click.run());
        box.addView(v);
    }

    static void expense(LinearLayout box, Entry e, Runnable reload) {
        Context c = box.getContext();
        boolean in = e.isIncome();
        int index = EntrySheet.CATEGORIES.length - 1;
        for (int i = 0; i < EntrySheet.CATEGORIES.length; i++) {
            if (EntrySheet.CATEGORIES[i].equals(e.category)) index = i;
        }
        int tile = in ? color(c, R.color.income) : ChartView.COLORS[index];
        rowIcon(box, Cat.icon(e.category, in), tile,
                e.note.isEmpty() ? e.category : e.note,
                e.category + " · " + Format.dateTimeText(e.time),
                (in ? "+" : "") + Format.money(e.paise), in ? R.color.income : R.color.expense, null,
                anchor -> Ui.menu(anchor,
                        () -> EntrySheet.show(c, e, 0, reload),
                        () -> Ui.confirmDelete(c, "Delete this " + (in ? "income" : "expense") + " of "
                                + Format.money(e.paise) + "?", () -> {
                            new Repo(c).deleteExpense(e.id);
                            reload.run();
                        })));
    }

    /** Only income: income total. Only expense: expense total. Both: income, expense and balance. */
    static void totals(LinearLayout into, long income, long expense) { totals(into, income, expense, true); }

    static void totals(LinearLayout into, long income, long expense, boolean withBalance) {
        into.removeAllViews();
        if (income > 0) stat(into, "↓ Income", income, R.color.income);
        if (expense > 0) stat(into, "↑ Expense", expense, R.color.expense);
        if (withBalance && income > 0 && expense > 0) stat(into, "Balance", income - expense, R.color.fg);
        if (income == 0 && expense == 0) note(into, "No entries yet");
    }

    private static void stat(LinearLayout into, String label, long paise, int valueColor) {
        Context c = into.getContext();
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundResource(R.drawable.bg_stat);
        box.setPadding(dp(c, 6), dp(c, 8), dp(c, 6), dp(c, 8));
        TextView l = small(c, label);
        l.setGravity(Gravity.CENTER);
        TextView value = new TextView(c);
        value.setText(Format.money(paise));
        value.setTextSize(15);
        value.setTypeface(value.getTypeface(), android.graphics.Typeface.BOLD);
        value.setTextColor(color(c, valueColor));
        value.setGravity(Gravity.CENTER);
        box.addView(l, new LinearLayout.LayoutParams(-1, -2));
        box.addView(value, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
        if (into.getChildCount() > 0) p.setMarginStart(dp(c, 8));
        into.addView(box, p);
    }
}
