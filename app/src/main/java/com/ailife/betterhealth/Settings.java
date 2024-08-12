package com.ailife.betterhealth;

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.Toast;

public class Settings {
    int intervalStorage=2;
    int modeStorage=1;
    boolean backgroundEnabledStorage=true;
    private static Settings settings;

    public void setInterval(int interval){
        intervalStorage=interval;
    }
    public int getInterval(){
        return intervalStorage;
    }
    public void setMode(int mode){
        modeStorage=mode;
    }
    public int getMode(){
        return modeStorage;
    }
    public void setBackgroundEnable(boolean enabled){
        backgroundEnabledStorage=enabled;
    }
    public boolean getBackgroundEnable(){
        return backgroundEnabledStorage;
    }
    public void saveSettings(Context context){
        SharedPreferences pref = context.getSharedPreferences("Settings", Context.MODE_PRIVATE);
        pref.edit()
                .putBoolean("backgroundEnabled", backgroundEnabledStorage)
                .putInt("interval", intervalStorage)
                .putInt("mode", modeStorage)
                .apply();
        Toast.makeText(context, "Settings saved", Toast.LENGTH_SHORT).show();
    }
    public void restoreSettings(Context context){
        backgroundEnabledStorage = context.getSharedPreferences("Settings", Context.MODE_PRIVATE).getBoolean("backgroundEnabled", false);
        intervalStorage = context.getSharedPreferences("Settings", Context.MODE_PRIVATE).getInt("interval", 15);
        modeStorage = context.getSharedPreferences("Settings", Context.MODE_PRIVATE).getInt("mode", 1);
    }
    public static Settings getInstance() {
        if (settings == null) {
            synchronized (Settings.class) {
                if (settings == null) {
                    settings = new Settings();
                }
            }
        }
        return settings;
    }
}
