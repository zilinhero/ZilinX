package io.github.zilinhero.zilinx;

import android.content.SharedPreferences;

final class SpeedSettings {
    static final String LOCAL = "settings";
    static final String GROUP = "playback";
    static final String RESCAN = "rescan_token";
    static final String KEY = "speed_percent";
    static final int DEFAULT = 200;
    static int read(SharedPreferences prefs) {
        int value = prefs == null ? DEFAULT : prefs.getInt(KEY, DEFAULT);
        return switch (value) { case 100, 125, 150, 200 -> value; default -> DEFAULT; };
    }
    static String enumName(int percent) {
        return switch (percent) { case 100 -> "X1"; case 125 -> "X1_25"; case 150 -> "X1_5"; default -> "X2"; };
    }
    private SpeedSettings() {}
}
