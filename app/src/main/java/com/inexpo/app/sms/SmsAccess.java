package com.inexpo.app.sms;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Build;
import android.provider.Telephony;
import androidx.core.content.ContextCompat;
import com.inexpo.app.data.Repo;

/** Permission checks and the "check recent SMS" scan. */
public final class SmsAccess {
    private SmsAccess() { }

    public static String[] permissions() {
        if (Build.VERSION.SDK_INT >= 33) {
            return new String[]{Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS,
                    Manifest.permission.POST_NOTIFICATIONS};
        }
        return new String[]{Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS};
    }

    public static boolean granted(Context c, String permission) {
        return ContextCompat.checkSelfPermission(c, permission) == PackageManager.PERMISSION_GRANTED;
    }

    /** Adds a proposal for each debit or credit SMS of the last days that was not seen before. */
    public static int scanRecent(Context c, int days) {
        long since = System.currentTimeMillis() - days * 86_400_000L;
        Repo repo = new Repo(c);
        int added = 0;
        try (Cursor cur = c.getContentResolver().query(Telephony.Sms.Inbox.CONTENT_URI,
                new String[]{Telephony.Sms.BODY, Telephony.Sms.DATE},
                Telephony.Sms.DATE + " > ?", new String[]{String.valueOf(since)},
                Telephony.Sms.DATE + " ASC")) {
            while (cur != null && cur.moveToNext()) {
                SmsParser.Result r = SmsParser.parse(cur.getString(0));
                if (r != null && repo.addProposal(r.paise, r.merchant, cur.getLong(1), r.income, r.category) > 0) added++;
            }
        }
        return added;
    }
}
