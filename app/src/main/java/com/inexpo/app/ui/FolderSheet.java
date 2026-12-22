package com.inexpo.app.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.inexpo.app.R;
import com.inexpo.app.data.Folder;
import com.inexpo.app.data.Repo;

public final class FolderSheet {
    private FolderSheet() { }

    public static void show(Context c, Folder existing, Runnable onSaved) {
        Folder f = existing != null ? existing : new Folder();
        View v = LayoutInflater.from(c).inflate(R.layout.sheet_folder, null);
        BottomSheetDialog dialog = Ui.sheet(c, v);
        Ui.header(v, R.drawable.ic_folder, existing == null ? "New folder" : "Edit folder",
                "Folder income and expenses stay separate from Home");
        EditText name = v.findViewById(R.id.folder_name);
        EditText desc = v.findViewById(R.id.folder_desc);
        TextView error = v.findViewById(R.id.error);
        name.setText(f.name);
        desc.setText(f.description);
        v.findViewById(R.id.save).setOnClickListener(x -> {
            String n = name.getText().toString().trim();
            Repo repo = new Repo(c);
            if (n.isEmpty()) {
                Ui.error(error, "Enter a folder name.");
            } else if (repo.folderNameTaken(n, f.id)) {
                Ui.error(error, "A folder with this name already exists.");
            } else {
                f.name = n;
                f.description = desc.getText().toString().trim();
                repo.saveFolder(f);
                dialog.dismiss();
                onSaved.run();
            }
        });
        dialog.show();
    }
}
