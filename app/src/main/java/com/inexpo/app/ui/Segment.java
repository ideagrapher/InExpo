package com.inexpo.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.inexpo.app.R;

/** A rounded segmented switch (Theme, Font size, Expense / Income). */
final class Segment {
    interface OnPick { void pick(int index); }

    private Segment() { }

    /** colors may be null (purple for every option) or one colour per option. */
    static void bind(LinearLayout row, String[] labels, int selected, int[] colors, OnPick onPick) {
        Context c = row.getContext();
        row.removeAllViews();
        for (int i = 0; i < labels.length; i++) {
            TextView t = new TextView(c);
            t.setText(labels[i]);
            t.setGravity(Gravity.CENTER);
            t.setTextSize(14);
            t.setTypeface(null, Typeface.BOLD);
            row.addView(t, new LinearLayout.LayoutParams(0, Boxes.dp(c, 44), 1f));
            final int index = i;
            t.setOnClickListener(x -> {
                paint(row, index, colors);
                onPick.pick(index);
            });
        }
        paint(row, selected, colors);
    }

    private static void paint(LinearLayout row, int selected, int[] colors) {
        Context c = row.getContext();
        for (int i = 0; i < row.getChildCount(); i++) {
            TextView t = (TextView) row.getChildAt(i);
            if (i == selected) {
                t.setBackgroundResource(R.drawable.bg_pill);
                int fill = colors == null ? Boxes.color(c, R.color.purple) : colors[i];
                t.setBackgroundTintList(ColorStateList.valueOf(fill));
                t.setTextColor(Boxes.color(c, R.color.on_purple));
            } else {
                t.setBackground(null);
                t.setTextColor(Boxes.color(c, R.color.mut));
            }
        }
    }
}
