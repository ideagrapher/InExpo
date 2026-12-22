package com.inexpo.app.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DbHelper extends SQLiteOpenHelper {
    private static DbHelper instance;

    public static synchronized DbHelper get(Context c) {
        if (instance == null) instance = new DbHelper(c.getApplicationContext());
        return instance;
    }

    private DbHelper(Context c) { super(c, "inexpo.db", null, 3); }

    @Override public void onConfigure(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE expense (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " amount_paise INTEGER NOT NULL CHECK (amount_paise > 0),"
                + " category TEXT NOT NULL, txn_time INTEGER NOT NULL, note TEXT NOT NULL DEFAULT '',"
                + " type TEXT NOT NULL DEFAULT 'EXPENSE' CHECK (type IN ('INCOME','EXPENSE')))");
        db.execSQL("CREATE TABLE collection (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " name TEXT NOT NULL UNIQUE COLLATE NOCASE, description TEXT NOT NULL DEFAULT '',"
                + " updated_at INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE collection_txn (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " collection_id INTEGER NOT NULL REFERENCES collection(id) ON DELETE CASCADE,"
                + " type TEXT NOT NULL CHECK (type IN ('INCOME','EXPENSE')),"
                + " amount_paise INTEGER NOT NULL CHECK (amount_paise > 0),"
                + " txn_time INTEGER NOT NULL, note TEXT NOT NULL DEFAULT '')");
        db.execSQL("CREATE TABLE sms_proposal (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " amount_paise INTEGER NOT NULL, merchant TEXT NOT NULL,"
                + " txn_time INTEGER NOT NULL, status TEXT NOT NULL DEFAULT 'PENDING',"
                + " type TEXT NOT NULL DEFAULT 'EXPENSE', category TEXT NOT NULL DEFAULT 'Other')");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Version 2: Home can hold income too. Old rows stay expenses.
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE expense ADD COLUMN type TEXT NOT NULL DEFAULT 'EXPENSE'");
        }
        // Version 3: SMS proposals can be income (credit SMS).
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE sms_proposal ADD COLUMN type TEXT NOT NULL DEFAULT 'EXPENSE'");
            db.execSQL("ALTER TABLE sms_proposal ADD COLUMN category TEXT NOT NULL DEFAULT 'Other'");
        }
    }
}
