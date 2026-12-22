package com.inexpo.app.ui;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.ThumbnailUtils;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.inexpo.app.MainActivity;
import com.inexpo.app.R;
import com.inexpo.app.Screen;
import com.inexpo.app.data.Prefs;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class AccountFragment extends Fragment implements Screen {
    private ImageView sheetPhoto;
    private String newPhoto;

    private final ActivityResultLauncher<String> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onPhoto);

    @Override public View onCreateView(@NonNull LayoutInflater in, ViewGroup parent, Bundle state) {
        View v = in.inflate(R.layout.fragment_account, parent, false);
        v.findViewById(R.id.back).setOnClickListener(x -> getParentFragmentManager().popBackStack());
        v.findViewById(R.id.profile_card).setOnClickListener(x -> editProfile());
        LinearLayout list = v.findViewById(R.id.list);
        Menus.add(list, R.drawable.ic_palette, "Appearance", "Theme and font size", false, this::appearance);
        Menus.add(list, R.drawable.ic_sms, "SMS detection", "Permissions and testing", false,
                () -> open(new SmsFragment()));
        Menus.add(list, R.drawable.ic_storage, "Data management", "Backup, restore, clear data", false,
                () -> open(new DataFragment()));
        Menus.add(list, R.drawable.ic_info, "About", "Version 2.4", false, () -> open(new AboutFragment()));
        return v;
    }

    private void open(Fragment f) {
        ((MainActivity) requireActivity()).open(f);
    }

    @Override public void onResume() {
        super.onResume();
        refresh();
    }

    @Override public void refresh() {
        View v = getView();
        if (v == null) return;
        Prefs prefs = new Prefs(requireContext());
        ((TextView) v.findViewById(R.id.user_name)).setText(prefs.name());
        String about = prefs.phone();
        if (!prefs.email().isEmpty()) about += (about.isEmpty() ? "" : "\n") + prefs.email();
        ((TextView) v.findViewById(R.id.user_about)).setText(about.isEmpty() ? "Tap to add your details" : about);
        Ui.face(v.findViewById(R.id.photo), prefs);
    }

    private void editProfile() {
        Prefs prefs = new Prefs(requireContext());
        View v = LayoutInflater.from(requireContext()).inflate(R.layout.sheet_profile, null);
        BottomSheetDialog dialog = Ui.sheet(requireContext(), v);
        Ui.header(v, R.drawable.ic_person, "Profile details", "Stored only on this phone");
        EditText name = v.findViewById(R.id.name);
        EditText phone = v.findViewById(R.id.phone);
        EditText email = v.findViewById(R.id.email);
        TextView error = v.findViewById(R.id.error);
        name.setText(prefs.name());
        phone.setText(prefs.phone());
        email.setText(prefs.email());
        sheetPhoto = v.findViewById(R.id.sheet_photo);
        newPhoto = prefs.photo();
        Ui.showPhoto(sheetPhoto, newPhoto);
        v.findViewById(R.id.change_photo).setOnClickListener(x -> pickPhoto.launch("image/*"));
        v.findViewById(R.id.photo_frame).setOnClickListener(x -> pickPhoto.launch("image/*"));
        v.findViewById(R.id.save).setOnClickListener(x -> {
            String n = name.getText().toString().trim();
            String p = phone.getText().toString().trim();
            String m = email.getText().toString().trim();
            if (n.isEmpty()) {
                Ui.error(error, "Enter your name.");
            } else if (!p.isEmpty() && !p.matches("\\+?[0-9 ]{10,15}")) {
                Ui.error(error, "Enter a valid phone number, or leave it empty.");
            } else if (!m.isEmpty() && !m.matches("\\S+@\\S+\\.\\S+")) {
                Ui.error(error, "Enter a valid email, or leave it empty.");
            } else {
                prefs.setProfile(n, newPhoto);
                prefs.setContact(p, m);
                dialog.dismiss();
                refresh();
            }
        });
        dialog.show();
    }

    private void onPhoto(Uri uri) {
        if (uri == null || sheetPhoto == null) return;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream in = requireContext().getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(in, null, o);
            }
            o.inSampleSize = Math.max(1, Math.min(o.outWidth, o.outHeight) / 320);
            o.inJustDecodeBounds = false;
            Bitmap full;
            try (InputStream in = requireContext().getContentResolver().openInputStream(uri)) {
                full = BitmapFactory.decodeStream(in, null, o);
            }
            if (full == null) throw new IllegalStateException("not an image");
            Bitmap small = ThumbnailUtils.extractThumbnail(full, 160, 160);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            small.compress(Bitmap.CompressFormat.JPEG, 80, out);
            newPhoto = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
            Ui.showPhoto(sheetPhoto, newPhoto);
        } catch (Exception e) {
            toast("Could not read that image");
        }
    }

    private void appearance() {
        Prefs prefs = new Prefs(requireContext());
        View v = LayoutInflater.from(requireContext()).inflate(R.layout.sheet_appearance, null);
        BottomSheetDialog dialog = Ui.sheet(requireContext(), v);
        Ui.header(v, R.drawable.ic_palette, "Appearance", "Theme and font size");
        int[] theme = {prefs.theme()};
        int[] font = {prefs.fontScale() < 1f ? 0 : prefs.fontScale() > 1f ? 2 : 1};
        Segment.bind(v.findViewById(R.id.seg_theme), new String[]{"System", "Light", "Dark"}, theme[0], null,
                i -> theme[0] = i);
        Segment.bind(v.findViewById(R.id.seg_font), new String[]{"Small", "Normal", "Large"}, font[0], null,
                i -> font[0] = i);
        v.findViewById(R.id.save).setOnClickListener(x -> {
            float[] sizes = {0.9f, 1f, 1.15f};
            dialog.dismiss();
            prefs.setFontScale(sizes[font[0]]);
            prefs.setTheme(theme[0]);
            requireActivity().recreate();
        });
        dialog.show();
    }

    private void toast(String s) { Toast.makeText(requireContext(), s, Toast.LENGTH_LONG).show(); }
}
