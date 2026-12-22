package com.inexpo.app.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.GridLayout;
import android.widget.TextView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.inexpo.app.R;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

/** InExpo calendar as a bottom sheet. Dates after today cannot be selected. */
public final class CalendarDialog {
    private YearMonth month;
    private final LocalDate selected;
    private final Consumer<LocalDate> onPick;
    private final View root;
    private final BottomSheetDialog dialog;

    public static void show(Context c, LocalDate selected, Consumer<LocalDate> onPick) {
        new CalendarDialog(c, selected, onPick);
    }

    private CalendarDialog(Context c, LocalDate sel, Consumer<LocalDate> pick) {
        selected = sel;
        onPick = pick;
        month = YearMonth.from(sel);
        root = LayoutInflater.from(c).inflate(R.layout.sheet_calendar, null);
        dialog = Ui.sheet(c, root);
        Ui.header(root, R.drawable.ic_calendar, "Select date", "Future dates are locked");
        root.findViewById(R.id.cal_prev).setOnClickListener(v -> { month = month.minusMonths(1); draw(); });
        root.findViewById(R.id.cal_next).setOnClickListener(v -> { month = month.plusMonths(1); draw(); });
        root.findViewById(R.id.cal_today).setOnClickListener(v -> {
            onPick.accept(LocalDate.now());
            dialog.dismiss();
        });
        draw();
        dialog.show();
    }

    private void draw() {
        LocalDate today = LocalDate.now();
        ((TextView) root.findViewById(R.id.cal_title))
                .setText(month.format(DateTimeFormatter.ofPattern("MMMM yyyy")));
        boolean canGoNext = month.isBefore(YearMonth.from(today));
        View next = root.findViewById(R.id.cal_next);
        next.setEnabled(canGoNext);
        next.setAlpha(canGoNext ? 1f : 0.3f);

        GridLayout grid = root.findViewById(R.id.cal_grid);
        grid.removeAllViews();
        Context c = grid.getContext();
        for (String d : new String[]{"Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"}) {
            TextView head = cell(c, d);
            head.setTextSize(11);
            head.setTypeface(null, Typeface.BOLD);
            head.setTextColor(Boxes.color(c, R.color.mut));
            grid.addView(head);
        }
        int blanks = month.atDay(1).getDayOfWeek().getValue() % 7;
        for (int i = 0; i < blanks; i++) grid.addView(cell(c, ""));
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            LocalDate date = month.atDay(day);
            TextView t = cell(c, String.valueOf(day));
            t.setTextSize(14);
            t.setTextColor(Boxes.color(c, R.color.fg));
            if (date.isAfter(today)) {
                t.setAlpha(0.3f);
            } else {
                t.setOnClickListener(v -> {
                    onPick.accept(date);
                    dialog.dismiss();
                });
            }
            if (date.equals(selected)) {
                t.setBackgroundResource(R.drawable.bg_day_selected);
                t.setTextColor(Boxes.color(c, R.color.on_purple));
                t.setTypeface(null, Typeface.BOLD);
            } else if (date.equals(today)) {
                t.setBackgroundResource(R.drawable.bg_day_today);
            }
            grid.addView(t);
        }
    }

    private TextView cell(Context c, String text) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setGravity(Gravity.CENTER);
        GridLayout.LayoutParams p = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
        p.width = 0;
        p.height = Boxes.dp(c, 42);
        p.setMargins(Boxes.dp(c, 2), Boxes.dp(c, 2), Boxes.dp(c, 2), Boxes.dp(c, 2));
        t.setLayoutParams(p);
        return t;
    }
}
