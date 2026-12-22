package com.inexpo.app.ui;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.inexpo.app.R;
import com.inexpo.app.Screen;
import com.inexpo.app.backup.BackupManager;
import com.inexpo.app.data.Entry;
import com.inexpo.app.data.Folder;
import com.inexpo.app.data.Prefs;
import com.inexpo.app.data.Repo;
import com.inexpo.app.export.CsvWriter;
import com.inexpo.app.export.ExportData;
import com.inexpo.app.export.PdfReport;
import com.inexpo.app.export.XlsxWriter;
import com.inexpo.app.util.Format;
import java.io.OutputStream;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DataFragment extends Fragment implements Screen {
    private final ActivityResultLauncher<String> createBackup =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"), uri -> {
                if (uri == null) return;
                try {
                    BackupManager.export(requireContext(), uri);
                    toast("Backup saved");
                } catch (Exception e) {
                    toast("Backup failed: " + e.getMessage());
                }
            });

    private final ActivityResultLauncher<String[]> openBackup =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) confirmRestore(uri);
            });

    private static final String[] FORMATS = {"CSV", "Excel", "PDF"};
    private static final String[] MIMES = {"text/csv",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/pdf"};
    private static final String[] EXTENSIONS = {"csv", "xlsx", "pdf"};
    private static final String[] PERIOD_LABELS = {"1 month", "3 months", "1 year", "All time"};

    private final ActivityResultLauncher<String> saveCsv = registerForActivityResult(
            new ActivityResultContracts.CreateDocument(MIMES[0]), uri -> finishExport(uri, 0));
    private final ActivityResultLauncher<String> saveXlsx = registerForActivityResult(
            new ActivityResultContracts.CreateDocument(MIMES[1]), uri -> finishExport(uri, 1));
    private final ActivityResultLauncher<String> savePdf = registerForActivityResult(
            new ActivityResultContracts.CreateDocument(MIMES[2]), uri -> finishExport(uri, 2));

    /** What the person chose, kept while the phone's Save window is open. */
    private String pendingPeriod, pendingInclude;

    @Override public View onCreateView(@NonNull LayoutInflater in, ViewGroup parent, Bundle state) {
        View v = in.inflate(R.layout.fragment_data, parent, false);
        v.findViewById(R.id.back).setOnClickListener(x -> getParentFragmentManager().popBackStack());
        LinearLayout list = v.findViewById(R.id.list);
        Menus.add(list, R.drawable.ic_file, "Export data", "Save as CSV, Excel or PDF", false, this::exportSheet);
        Menus.add(list, R.drawable.ic_upload, "Backup data", "Save a backup file", false,
                () -> createBackup.launch("InExpo-backup-" + LocalDate.now() + ".json"));
        Menus.add(list, R.drawable.ic_download, "Restore data", "Load a backup file", false,
                () -> openBackup.launch(new String[]{"application/json", "application/octet-stream", "text/plain"}));
        Menus.add(list, R.drawable.ic_delete, "Clear all data", "Delete everything in the app", true, () ->
                Ui.confirmDelete(requireContext(), "Delete every expense, folder and setting?", () -> {
                    new Repo(requireContext()).clearAll();
                    new Prefs(requireContext()).clear();
                    toast("All data cleared");
                    requireActivity().recreate();
                }));
        return v;
    }

    private void confirmRestore(Uri uri) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Restore data?")
                .setMessage("This replaces all data in the app with the backup.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Restore", (d, w) -> {
                    try {
                        BackupManager.restore(requireContext(), uri);
                        toast("Data restored");
                        requireActivity().recreate();
                    } catch (Exception e) {
                        toast("Invalid backup. Your data is unchanged.");
                    }
                }).show();
    }

    // ---------- export ----------

    private static ExportData load(Context c, String period, String include) {
        Repo repo = new Repo(c);
        List<Entry> home = repo.expenses(0, Long.MAX_VALUE);
        List<Folder> folders = repo.folders();
        Map<Long, List<Entry>> txns = new HashMap<>();
        for (Folder f : folders) txns.put(f.id, repo.txns(f.id));
        return ExportData.build(home, folders, txns, period, include, LocalDate.now());
    }

    private void exportSheet() {
        View v = LayoutInflater.from(requireContext()).inflate(R.layout.sheet_export, null);
        BottomSheetDialog dialog = Ui.sheet(requireContext(), v);
        Ui.header(v, R.drawable.ic_file, "Export data", "Choose where to save it next");
        int[] pick = {1, 0, 0};   // Excel, 1 month, Both
        TextView info = v.findViewById(R.id.export_info);
        TextView error = v.findViewById(R.id.error);
        Runnable update = () -> {
            error.setVisibility(View.GONE);
            ExportData d = load(requireContext(), PERIOD_LABELS[pick[1]], ExportData.INCLUDES[pick[2]]);
            info.setText(d.count() == 0 ? "No entries for this choice."
                    : d.count() + (d.count() == 1 ? " entry" : " entries") + "\nIncome " + Format.money(d.income())
                    + "   Expense " + Format.money(d.expense()) + "\nFile: " + d.baseName() + "." + EXTENSIONS[pick[0]]);
        };
        Segment.bind(v.findViewById(R.id.seg_format), FORMATS, pick[0], null, i -> { pick[0] = i; update.run(); });
        Segment.bind(v.findViewById(R.id.seg_period), PERIOD_LABELS, pick[1], null, i -> { pick[1] = i; update.run(); });
        Segment.bind(v.findViewById(R.id.seg_include), ExportData.INCLUDES, pick[2], null, i -> { pick[2] = i; update.run(); });
        update.run();
        v.findViewById(R.id.save).setOnClickListener(x -> {
            ExportData d = load(requireContext(), PERIOD_LABELS[pick[1]], ExportData.INCLUDES[pick[2]]);
            if (d.count() == 0) {
                Ui.error(error, "Nothing to export for this choice. Pick a longer period or another source.");
                return;
            }
            pendingPeriod = PERIOD_LABELS[pick[1]];
            pendingInclude = ExportData.INCLUDES[pick[2]];
            dialog.dismiss();
            String name = d.baseName() + "." + EXTENSIONS[pick[0]];
            (pick[0] == 0 ? saveCsv : pick[0] == 1 ? saveXlsx : savePdf).launch(name);
        });
        dialog.show();
    }

    /** Called after the person picked a place in the phone's Save window. */
    private void finishExport(Uri uri, int format) {
        if (uri == null) return;
        String period = pendingPeriod, include = pendingInclude;
        if (period == null || include == null) {
            toast("Please try the export again.");
            return;
        }
        Context app = requireContext().getApplicationContext();
        new Thread(() -> {
            String failure = null;
            try (OutputStream out = app.getContentResolver().openOutputStream(uri, "w")) {
                if (out == null) throw new java.io.IOException("Cannot open the file");
                ExportData d = load(app, period, include);
                if (format == 0) CsvWriter.write(out, d);
                else if (format == 1) XlsxWriter.write(out, d);
                else PdfReport.write(out, d);
            } catch (Exception e) {
                failure = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            }
            String problem = failure;
            if (!isAdded() || getActivity() == null) return;
            requireActivity().runOnUiThread(() -> {
                if (!isAdded() || getView() == null) return;
                if (problem != null) { toast("Export failed: " + problem); return; }
                Snackbar.make(requireView(), FORMATS[format] + " file saved", Snackbar.LENGTH_LONG)
                        .setAction("Open", a -> openFile(uri, format)).show();
            });
        }).start();
    }

    private void openFile(Uri uri, int format) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, MIMES[format])
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            toast("No app on this phone can open that file. Find it in your Files app.");
        }
    }

    private void toast(String s) { Toast.makeText(requireContext(), s, Toast.LENGTH_LONG).show(); }

    @Override public void refresh() { }
}
