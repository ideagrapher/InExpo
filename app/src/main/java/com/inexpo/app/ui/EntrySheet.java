package com.inexpo.app.ui;

import android.app.TimePickerDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.fragment.app.FragmentActivity;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.inexpo.app.R;
import com.inexpo.app.data.Entry;
import com.inexpo.app.data.Repo;
import com.inexpo.app.util.Format;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.function.Consumer;

/** Add or edit a main expense (collectionId 0) or a collection entry. */
public final class EntrySheet {
    public static final String[] CATEGORIES =
            {"Food", "Travel", "Shopping", "Bills", "Health", "Education", "Other"};
    public static final String[] INCOME_CATEGORIES = {"Salary", "Allowance", "Gift", "Refund", "Other"};
    private static final String[] TYPES = {"EXPENSE", "INCOME"};

    private EntrySheet() { }

    public static void show(Context c, Entry existing, long collectionId, Runnable onSaved) {
        boolean inFolder = collectionId != 0;
        Entry e = existing != null ? existing : new Entry();
        e.collectionId = collectionId;

        View v = LayoutInflater.from(c).inflate(R.layout.sheet_entry, null);
        BottomSheetDialog dialog = Ui.sheet(c, v);
        int red = Boxes.color(c, R.color.expense);
        int green = Boxes.color(c, R.color.income);
        int[] type = {e.isIncome() ? 1 : 0};
        Runnable retitle = () -> Ui.header(v, existing == null ? R.drawable.ic_plus : R.drawable.ic_edit,
                (existing == null ? "Add " : "Edit ") + (inFolder ? "entry" : type[0] == 1 ? "income" : "expense"),
                inFolder ? "Income or expense inside this folder" : "Saved only on this phone");
        retitle.run();

        EditText amount = v.findViewById(R.id.amount);
        EditText note = v.findViewById(R.id.note);
        TextView dateValue = v.findViewById(R.id.date_value);
        TextView timeValue = v.findViewById(R.id.time_value);
        TextView error = v.findViewById(R.id.error);
        View amountBox = v.findViewById(R.id.amount_box);
        amount.setOnFocusChangeListener((x, focused) -> amountBox.setActivated(focused));
        amount.setTextColor(type[0] == 1 ? green : red);

        // Home and folders both choose Expense / Income. Only Home has categories.
        ChipGroup chips = v.findViewById(R.id.chips);
        v.findViewById(R.id.type_group).setVisibility(View.VISIBLE);
        v.findViewById(R.id.category_group).setVisibility(inFolder ? View.GONE : View.VISIBLE);
        if (!inFolder) fillChips(chips, type[0] == 1, e.category);
        Segment.bind(v.findViewById(R.id.seg_type), new String[]{"Expense", "Income"}, type[0],
                new int[]{red, green}, i -> {
                    type[0] = i;
                    amount.setTextColor(i == 1 ? green : red);
                    if (!inFolder) fillChips(chips, i == 1, null);
                    retitle.run();
                });

        LocalDateTime start = existing == null ? LocalDateTime.now() : Format.dateTime(e.time);
        LocalDate[] date = {start.toLocalDate()};
        LocalTime[] time = {start.toLocalTime().withSecond(0).withNano(0)};
        if (existing != null) amount.setText(BigDecimal.valueOf(e.paise, 2).toPlainString());
        note.setText(e.note);
        dateValue.setText(Format.date(date[0]));
        timeValue.setText(time[0].toString());

        v.findViewById(R.id.date).setOnClickListener(x -> CalendarDialog.show(c, date[0], d -> {
            date[0] = d;
            dateValue.setText(Format.date(d));
        }));
        v.findViewById(R.id.time).setOnClickListener(x -> pickTime(c, time[0], t -> {
            time[0] = t;
            timeValue.setText(t.toString());
        }));

        v.findViewById(R.id.save).setOnClickListener(x -> {
            long paise = Format.parsePaise(amount.getText().toString());
            if (paise < 0) {
                Ui.error(error, "Enter an amount above 0, with up to 2 decimals.");
                return;
            }
            LocalDateTime when = LocalDateTime.of(date[0], time[0]);
            if (when.isAfter(LocalDateTime.now())) {
                Ui.error(error, "Date and time cannot be in the future.");
                return;
            }
            e.paise = paise;
            e.time = Format.millis(when);
            e.note = note.getText().toString().trim();
            Repo repo = new Repo(c);
            e.type = TYPES[type[0]];
            if (inFolder) {
                repo.saveTxn(e);
            } else {
                Chip picked = chips.findViewById(chips.getCheckedChipId());
                e.category = picked == null ? "Other" : (String) picked.getTag();
                repo.saveExpense(e);
            }
            dialog.dismiss();
            Toast.makeText(c, "Saved", Toast.LENGTH_SHORT).show();
            onSaved.run();
        });
        dialog.show();
    }

    private static void fillChips(ChipGroup chips, boolean income, String selected) {
        chips.removeAllViews();
        String[] names = income ? INCOME_CATEGORIES : CATEGORIES;
        LayoutInflater in = LayoutInflater.from(chips.getContext());
        boolean found = false;
        for (String name : names) {
            Chip chip = (Chip) in.inflate(R.layout.item_chip, chips, false);
            chip.setId(View.generateViewId());
            chip.setText(name);
            chip.setTag(name);
            chip.setChipIconResource(Cat.icon(name, income));
            chip.setChipIconVisible(true);
            chip.setCheckedIconVisible(false);
            chip.setChipIconSize(Boxes.dp(chips.getContext(), 18));
            chip.setChipIconTint(android.content.res.ColorStateList.valueOf(Boxes.color(chips.getContext(), R.color.purple)));
            chips.addView(chip);
            if (name.equals(selected)) {
                chip.setChecked(true);
                found = true;
            }
        }
        // "Other" is always the last chip.
        if (!found) ((Chip) chips.getChildAt(names.length - 1)).setChecked(true);
    }

    private static void pickTime(Context c, LocalTime now, Consumer<LocalTime> out) {
        FragmentActivity activity = Ui.activity(c);
        if (activity == null) {
            new TimePickerDialog(c, (picker, h, m) -> out.accept(LocalTime.of(h, m)),
                    now.getHour(), now.getMinute(), true).show();
            return;
        }
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(now.getHour())
                .setMinute(now.getMinute())
                .setTitleText("Select time")
                .build();
        picker.addOnPositiveButtonClickListener(x -> out.accept(LocalTime.of(picker.getHour(), picker.getMinute())));
        picker.show(activity.getSupportFragmentManager(), "time");
    }
}
