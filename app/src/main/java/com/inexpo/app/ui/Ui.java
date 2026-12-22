package com.inexpo.app.ui;

import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.fragment.app.FragmentActivity;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.inexpo.app.R;
import com.inexpo.app.data.Prefs;
import java.util.Locale;

/** Shared bottom sheets: the three-dot menu, delete confirmation, headers, and the profile picture. */
public final class Ui {
    private Ui() { }

    /** Wraps a layout in a rounded bottom sheet. Close and Cancel buttons are wired automatically. */
    static BottomSheetDialog sheet(Context c, View content) {
        BottomSheetDialog d = new BottomSheetDialog(c);
        d.setContentView(content);
        d.getBehavior().setSkipCollapsed(true);
        d.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        if (d.getWindow() != null) {
            d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        View close = content.findViewById(R.id.close);
        if (close != null) close.setOnClickListener(x -> d.dismiss());
        View cancel = content.findViewById(R.id.cancel);
        if (cancel != null) cancel.setOnClickListener(x -> d.dismiss());
        return d;
    }

    /** Fills the icon tile, title and subtitle from sheet_header.xml. */
    static void header(View root, int icon, String title, String subtitle) {
        ImageView image = root.findViewById(R.id.sheet_icon);
        image.setImageResource(icon);
        ((TextView) root.findViewById(R.id.sheet_title)).setText(title);
        TextView sub = root.findViewById(R.id.sheet_sub);
        sub.setText(subtitle);
        sub.setVisibility(subtitle.isEmpty() ? View.GONE : View.VISIBLE);
    }

    static void error(TextView box, String message) {
        box.setText(message);
        box.setVisibility(View.VISIBLE);
    }

    static FragmentActivity activity(Context c) {
        while (c instanceof ContextWrapper) {
            if (c instanceof FragmentActivity) return (FragmentActivity) c;
            c = ((ContextWrapper) c).getBaseContext();
        }
        return null;
    }

    public static void menu(View anchor, Runnable edit, Runnable delete) {
        Context c = anchor.getContext();
        View v = LayoutInflater.from(c).inflate(R.layout.sheet_menu, null);
        BottomSheetDialog dialog = sheet(c, v);
        header(v, R.drawable.ic_more, "Options", "Choose what to do");
        LinearLayout list = v.findViewById(R.id.menu_list);
        Menus.add(list, R.drawable.ic_edit, "Edit", "Change the details", false,
                () -> { dialog.dismiss(); edit.run(); });
        Menus.add(list, R.drawable.ic_delete, "Delete", "Remove it permanently", true,
                () -> { dialog.dismiss(); delete.run(); });
        dialog.show();
    }

    public static void confirmDelete(Context c, String message, Runnable onDelete) {
        View v = LayoutInflater.from(c).inflate(R.layout.sheet_confirm, null);
        BottomSheetDialog dialog = sheet(c, v);
        ((ImageView) v.findViewById(R.id.confirm_icon)).setColorFilter(Boxes.color(c, R.color.expense));
        ((TextView) v.findViewById(R.id.confirm_msg)).setText(message + " This cannot be undone.");
        v.findViewById(R.id.confirm).setOnClickListener(x -> { dialog.dismiss(); onDelete.run(); });
        dialog.show();
    }

    private static Bitmap decode(String base64) {
        if (base64.isEmpty()) return null;
        try {
            byte[] b = Base64.decode(base64, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(b, 0, b.length);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static void showPhoto(ImageView view, String base64) {
        Bitmap bmp = decode(base64);
        if (bmp != null) view.setImageBitmap(bmp);
        else view.setImageResource(R.drawable.ic_person);
    }

    /** Photo if there is one, otherwise the first letter of the name. */
    public static void face(View frame, Prefs prefs) {
        TextView initial = frame.findViewById(R.id.initial);
        ImageView image = frame.findViewById(R.id.face_image);
        String name = prefs.name();
        initial.setText(name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT));
        Bitmap bmp = decode(prefs.photo());
        image.setImageBitmap(bmp);
        image.setVisibility(bmp == null ? View.GONE : View.VISIBLE);
    }
}
