package com.inexpo.app.sms;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import androidx.core.app.NotificationCompat;
import com.inexpo.app.MainActivity;
import com.inexpo.app.R;
import com.inexpo.app.util.Format;

final class Notifier {
    private static final String CHANNEL = "proposals";

    private Notifier() { }

    static void show(Context c, long id, SmsParser.Result r) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(
                CHANNEL, "SMS proposals", NotificationManager.IMPORTANCE_HIGH));
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_wallet)
                .setContentTitle(r.income ? "Possible income detected" : "Possible expense detected")
                .setContentText(Format.money(r.paise) + " " + SmsParser.where(r.income, r.merchant))
                .setContentIntent(open)
                .setAutoCancel(true)
                .addAction(0, "Agree", action(c, id, true))
                .addAction(0, "Cancel", action(c, id, false));
        // Does nothing if the notification permission is off; Home still shows the proposal.
        nm.notify((int) id, b.build());
    }

    private static PendingIntent action(Context c, long id, boolean agree) {
        Intent i = new Intent(c, ProposalActionReceiver.class)
                .putExtra("id", id)
                .putExtra("agree", agree);
        int code = (int) id * 2 + (agree ? 1 : 0);
        return PendingIntent.getBroadcast(c, code, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
