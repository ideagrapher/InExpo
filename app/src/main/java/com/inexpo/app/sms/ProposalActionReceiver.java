package com.inexpo.app.sms;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;
import com.inexpo.app.data.Repo;

public class ProposalActionReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent intent) {
        long id = intent.getLongExtra("id", -1);
        boolean agree = intent.getBooleanExtra("agree", false);
        new Repo(c).decideProposal(id, agree);
        c.getSystemService(NotificationManager.class).cancel((int) id);
        Toast.makeText(c, agree ? "Saved" : "Rejected", Toast.LENGTH_SHORT).show();
    }
}
