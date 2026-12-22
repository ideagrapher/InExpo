package com.inexpo.app.data;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatDelegate;

public class Prefs {
    private final SharedPreferences p;

    public Prefs(Context c) { p = c.getSharedPreferences("inexpo", Context.MODE_PRIVATE); }

    public String name() { return p.getString("name", "User"); }
    public String photo() { return p.getString("photo", ""); }
    public boolean askedSms() { return p.getBoolean("askedSms", false); }
    public void setAskedSms() { p.edit().putBoolean("askedSms", true).apply(); }
    public String phone() { return p.getString("phone", ""); }
    public String email() { return p.getString("email", ""); }
    public int theme() { return p.getInt("theme", 0); }           // 0 system, 1 light, 2 dark
    public float fontScale() { return p.getFloat("font", 1f); }
    public boolean smsOn() { return p.getBoolean("sms", true); }

    public void setProfile(String name, String photo) {
        p.edit().putString("name", name).putString("photo", photo).apply();
    }
    public void setContact(String phone, String email) {
        p.edit().putString("phone", phone).putString("email", email).apply();
    }
    public void setTheme(int t) { p.edit().putInt("theme", t).apply(); applyTheme(); }
    public void setFontScale(float f) { p.edit().putFloat("font", f).apply(); }
    public void setSmsOn(boolean on) { p.edit().putBoolean("sms", on).apply(); }
    public void clear() { p.edit().clear().apply(); applyTheme(); }

    public void applyTheme() {
        int mode = theme() == 1 ? AppCompatDelegate.MODE_NIGHT_NO
                : theme() == 2 ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        AppCompatDelegate.setDefaultNightMode(mode);
    }
}
