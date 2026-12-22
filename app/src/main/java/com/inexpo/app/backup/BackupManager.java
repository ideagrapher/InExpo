package com.inexpo.app.backup;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import com.inexpo.app.data.Prefs;
import com.inexpo.app.data.Repo;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Versioned JSON backup. Restore is one database transaction: all of it or none. */
public final class BackupManager {
    private static final int VERSION = 1;
    private static final String[] TABLES = {"expense", "collection", "collection_txn"};

    private BackupManager() { }

    public static void export(Context c, Uri uri) throws IOException, JSONException {
        SQLiteDatabase db = new Repo(c).database();
        Prefs p = new Prefs(c);
        JSONObject root = new JSONObject();
        root.put("version", VERSION);
        root.put("profile", new JSONObject().put("name", p.name()).put("photo", p.photo())
                .put("phone", p.phone()).put("email", p.email()));
        root.put("settings", new JSONObject().put("theme", p.theme())
                .put("font", p.fontScale()).put("sms", p.smsOn()));
        for (String table : TABLES) {
            JSONArray rows = new JSONArray();
            try (Cursor cur = db.rawQuery("SELECT * FROM " + table, null)) {
                while (cur.moveToNext()) {
                    JSONObject row = new JSONObject();
                    for (int i = 0; i < cur.getColumnCount(); i++) {
                        row.put(cur.getColumnName(i), cur.getType(i) == Cursor.FIELD_TYPE_INTEGER
                                ? (Object) cur.getLong(i) : cur.getString(i));
                    }
                    rows.put(row);
                }
            }
            root.put(table, rows);
        }
        try (OutputStream out = c.getContentResolver().openOutputStream(uri, "wt")) {
            if (out == null) throw new IOException("Cannot write file");
            out.write(root.toString().getBytes(StandardCharsets.UTF_8));
        }
    }

    public static void restore(Context c, Uri uri) throws IOException, JSONException {
        JSONObject root = new JSONObject(read(c, uri));
        if (root.getInt("version") != VERSION) throw new JSONException("Unsupported version");
        // Read everything before touching local data.
        JSONObject profile = root.getJSONObject("profile");
        JSONObject settings = root.getJSONObject("settings");
        String name = profile.getString("name");
        String photo = profile.getString("photo");
        int theme = settings.getInt("theme");
        float font = (float) settings.getDouble("font");
        boolean sms = settings.getBoolean("sms");
        if (theme < 0 || theme > 2 || font < 0.8f || font > 1.3f) throw new JSONException("Bad settings");

        long now = System.currentTimeMillis();
        Repo repo = new Repo(c);
        SQLiteDatabase db = repo.database();
        db.beginTransaction();
        try {
            repo.clearAll();
            JSONArray rows = root.getJSONArray("expense");
            for (int i = 0; i < rows.length(); i++) {
                JSONObject r = rows.getJSONObject(i);
                ContentValues v = common(r, now);
                v.put("category", r.getString("category"));
                // Backups made before version 2.2 have no type: those rows are expenses.
                String type = r.optString("type", "EXPENSE");
                if (!type.equals("EXPENSE") && !type.equals("INCOME")) throw new JSONException("Bad type");
                v.put("type", type);
                db.insertOrThrow("expense", null, v);
            }
            rows = root.getJSONArray("collection");
            for (int i = 0; i < rows.length(); i++) {
                JSONObject r = rows.getJSONObject(i);
                ContentValues v = new ContentValues();
                v.put("id", r.getLong("id"));
                v.put("name", r.getString("name"));
                v.put("description", r.getString("description"));
                v.put("updated_at", r.getLong("updated_at"));
                db.insertOrThrow("collection", null, v);
            }
            rows = root.getJSONArray("collection_txn");
            for (int i = 0; i < rows.length(); i++) {
                JSONObject r = rows.getJSONObject(i);
                ContentValues v = common(r, now);
                v.put("collection_id", r.getLong("collection_id"));
                v.put("type", r.getString("type"));
                db.insertOrThrow("collection_txn", null, v);   // SQL checks type and folder
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        Prefs p = new Prefs(c);
        p.setProfile(name, photo);
        // Version 1.0 backups have no phone or email.
        p.setContact(profile.optString("phone", ""), profile.optString("email", ""));
        p.setFontScale(font);
        p.setSmsOn(sms);
        p.setTheme(theme);
    }

    private static ContentValues common(JSONObject r, long now) throws JSONException {
        long paise = r.getLong("amount_paise");
        long time = r.getLong("txn_time");
        if (paise <= 0 || time > now) throw new JSONException("Bad record");
        ContentValues v = new ContentValues();
        v.put("id", r.getLong("id"));
        v.put("amount_paise", paise);
        v.put("txn_time", time);
        v.put("note", r.getString("note"));
        return v;
    }

    private static String read(Context c, Uri uri) throws IOException {
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("Cannot read file");
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0; ) {
                out.write(buf, 0, n);
                if (out.size() > 20_000_000) throw new IOException("File too large");
            }
            return out.toString("UTF-8");
        }
    }
}
