package com.inexpo.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.inexpo.app.R;

/** Icon + title rows for the Account, Data management and About pages. */
final class Menus {
    private Menus() { }

    /** icon 0 hides the icon; an empty subtitle hides that line. */
    static void add(LinearLayout list, int icon, String title, String subtitle, boolean danger, Runnable action) {
        View row = LayoutInflater.from(list.getContext()).inflate(R.layout.item_menu, list, false);
        ImageView image = row.findViewById(R.id.menu_icon);
        if (icon == 0) {
            image.setVisibility(View.GONE);
        } else {
            image.setImageResource(icon);
            image.setColorFilter(Boxes.color(list.getContext(), danger ? R.color.expense : R.color.purple));
        }
        TextView t = row.findViewById(R.id.menu_title);
        t.setText(title);
        if (danger) t.setTextColor(Boxes.color(list.getContext(), R.color.expense));
        TextView sub = row.findViewById(R.id.menu_sub);
        sub.setText(subtitle);
        sub.setVisibility(subtitle.isEmpty() ? View.GONE : View.VISIBLE);
        row.setOnClickListener(v -> action.run());
        list.addView(row);
    }
}
