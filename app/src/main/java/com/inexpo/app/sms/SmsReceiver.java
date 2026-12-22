package com.inexpo.app.sms;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import com.inexpo.app.data.Prefs;
import com.inexpo.app.data.Repo;

/** Turns a debit or credit SMS into a proposal. Nothing is saved as an expense here. */
public class SmsReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent intent) {
        if (!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())) return;
        if (!new Prefs(c).smsOn()) return;
        SmsMessage[] parts = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (parts == null) return;
        StringBuilder body = new StringBuilder();
        for (SmsMessage m : parts) body.append(m.getMessageBody());   // long SMS arrives in parts

        SmsParser.Result r = SmsParser.parse(body.toString());
        if (r == null) return;
        long id = new Repo(c).addProposal(r.paise, r.merchant, System.currentTimeMillis(), r.income, r.category);
        if (id > 0) Notifier.show(c, id, r);
    }
}
