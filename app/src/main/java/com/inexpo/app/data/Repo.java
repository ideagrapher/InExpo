package com.inexpo.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.util.ArrayList;
import java.util.List;

/** All SQL lives here. Main expenses and collection entries never share a query. */
public class Repo {
    private final SQLiteDatabase db;

    public Repo(Context c) { db = DbHelper.get(c).getWritableDatabase(); }

    // ---- Home entries: expenses and income (Entry.type) ----
    public List<Entry> expenses(long from, long to) {
        List<Entry> out = new ArrayList<>();
        try (Cursor c = db.rawQuery("SELECT id, amount_paise, category, txn_time, note, type FROM expense"
                + " WHERE txn_time BETWEEN ? AND ? ORDER BY txn_time DESC, id DESC",
                new String[]{String.valueOf(from), String.valueOf(to)})) {
            while (c.moveToNext()) {
                Entry e = new Entry();
                e.id = c.getLong(0);
                e.paise = c.getLong(1);
                e.category = c.getString(2);
                e.time = c.getLong(3);
                e.note = c.getString(4);
                e.type = c.getString(5);
                out.add(e);
            }
        }
        return out;
    }

    public void saveExpense(Entry e) {
        ContentValues v = new ContentValues();
        v.put("amount_paise", e.paise);
        v.put("category", e.category);
        v.put("type", e.type);
        v.put("txn_time", e.time);
        v.put("note", e.note);
        if (e.id == 0) db.insertOrThrow("expense", null, v);
        else db.update("expense", v, "id = ?", args(e.id));
    }

    public void deleteExpense(long id) { db.delete("expense", "id = ?", args(id)); }

    // ---- collections ----
    public List<Folder> folders() {
        List<Folder> out = new ArrayList<>();
        try (Cursor c = db.rawQuery("SELECT c.id, c.name, c.description, c.updated_at,"
                + " COALESCE(SUM(CASE t.type WHEN 'INCOME' THEN t.amount_paise ELSE 0 END), 0),"
                + " COALESCE(SUM(CASE t.type WHEN 'EXPENSE' THEN t.amount_paise ELSE 0 END), 0)"
                + " FROM collection c LEFT JOIN collection_txn t ON t.collection_id = c.id"
                + " GROUP BY c.id ORDER BY c.updated_at DESC", null)) {
            while (c.moveToNext()) {
                Folder f = new Folder();
                f.id = c.getLong(0);
                f.name = c.getString(1);
                f.description = c.getString(2);
                f.updatedAt = c.getLong(3);
                f.income = c.getLong(4);
                f.expense = c.getLong(5);
                out.add(f);
            }
        }
        return out;
    }

    public Folder folder(long id) {
        for (Folder f : folders()) if (f.id == id) return f;
        return null;
    }

    public boolean folderNameTaken(String name, long exceptId) {
        for (Folder f : folders()) if (f.id != exceptId && f.name.equalsIgnoreCase(name)) return true;
        return false;
    }

    public void saveFolder(Folder f) {
        ContentValues v = new ContentValues();
        v.put("name", f.name);
        v.put("description", f.description);
        v.put("updated_at", System.currentTimeMillis());
        if (f.id == 0) db.insertOrThrow("collection", null, v);
        else db.update("collection", v, "id = ?", args(f.id));
    }

    public void deleteFolder(long id) { db.delete("collection", "id = ?", args(id)); }

    public List<Entry> txns(long collectionId) {
        List<Entry> out = new ArrayList<>();
        try (Cursor c = db.rawQuery("SELECT id, amount_paise, type, txn_time, note FROM collection_txn"
                + " WHERE collection_id = ? ORDER BY txn_time DESC, id DESC", args(collectionId))) {
            while (c.moveToNext()) {
                Entry e = new Entry();
                e.id = c.getLong(0);
                e.collectionId = collectionId;
                e.paise = c.getLong(1);
                e.type = c.getString(2);
                e.time = c.getLong(3);
                e.note = c.getString(4);
                out.add(e);
            }
        }
        return out;
    }

    public void saveTxn(Entry e) {
        ContentValues v = new ContentValues();
        v.put("collection_id", e.collectionId);
        v.put("type", e.type);
        v.put("amount_paise", e.paise);
        v.put("txn_time", e.time);
        v.put("note", e.note);
        if (e.id == 0) db.insertOrThrow("collection_txn", null, v);
        else db.update("collection_txn", v, "id = ?", args(e.id));
        touch(e.collectionId);
    }

    public void deleteTxn(Entry e) {
        db.delete("collection_txn", "id = ?", args(e.id));
        touch(e.collectionId);
    }

    private void touch(long collectionId) {
        ContentValues v = new ContentValues();
        v.put("updated_at", System.currentTimeMillis());
        db.update("collection", v, "id = ?", args(collectionId));
    }

    // ---- SMS proposals ----
    public long addProposal(long paise, String merchant, long time, boolean income, String category) {
        // The same SMS can arrive by the receiver and by the recent-SMS check.
        try (Cursor c = db.rawQuery("SELECT 1 FROM sms_proposal WHERE amount_paise = ? AND type = ? AND txn_time BETWEEN ? AND ?",
                new String[]{String.valueOf(paise), income ? "INCOME" : "EXPENSE",
                        String.valueOf(time - 120_000), String.valueOf(time + 120_000)})) {
            if (c.moveToFirst()) return -1;
        }
        ContentValues v = new ContentValues();
        v.put("amount_paise", paise);
        v.put("merchant", merchant);
        v.put("txn_time", time);
        v.put("type", income ? "INCOME" : "EXPENSE");
        v.put("category", category);
        return db.insertOrThrow("sms_proposal", null, v);
    }

    /** Returns {id, paise} rows with merchant names, newest first. */
    public List<Entry> pendingProposals() {
        List<Entry> out = new ArrayList<>();
        try (Cursor c = db.rawQuery("SELECT id, amount_paise, merchant, txn_time, type, category FROM sms_proposal"
                + " WHERE status = 'PENDING' ORDER BY id DESC", null)) {
            while (c.moveToNext()) {
                Entry e = new Entry();
                e.id = c.getLong(0);
                e.paise = c.getLong(1);
                e.note = c.getString(2);
                e.time = c.getLong(3);
                e.type = c.getString(4);
                e.category = c.getString(5);
                out.add(e);
            }
        }
        return out;
    }

    /** Agree or Cancel. Only a PENDING proposal can be decided, so it is never saved twice. */
    public void decideProposal(long id, boolean agree) {
        db.beginTransaction();
        try {
            for (Entry p : pendingProposals()) {
                if (p.id != id) continue;
                ContentValues v = new ContentValues();
                v.put("status", agree ? "AGREED" : "CANCELLED");
                db.update("sms_proposal", v, "id = ?", args(id));
                if (agree) {
                    p.id = 0;
                    if (p.isIncome()) p.note = "Unknown".equals(p.note) ? "Money received" : "From " + p.note;
                    saveExpense(p);
                }
                break;
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ---- bulk ----
    public void clearAll() {
        db.beginTransaction();
        try {
            db.delete("collection_txn", null, null);
            db.delete("collection", null, null);
            db.delete("expense", null, null);
            db.delete("sms_proposal", null, null);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public SQLiteDatabase database() { return db; }

    private static String[] args(long id) { return new String[]{String.valueOf(id)}; }
}
