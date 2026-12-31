package com.studylock;

import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashSet;
import java.util.Set;

/** Saved state: which apps are blocked and when the session ends. */
final class Session {
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("studylock", Context.MODE_PRIVATE);
    }

    static long remaining(Context c) {
        return Math.max(0, prefs(c).getLong("end", 0) - System.currentTimeMillis());
    }

    static Set<String> blocked(Context c) {
        return new HashSet<>(prefs(c).getStringSet("blocked", new HashSet<>()));
    }

    static void saveBlocked(Context c, Set<String> apps) {
        prefs(c).edit().putStringSet("blocked", new HashSet<>(apps)).apply();
    }

    static void start(Context c, int minutes) {
        prefs(c).edit().putLong("end", System.currentTimeMillis() + minutes * 60_000L).apply();
    }

    /** Turns on Do Not Disturb, remembering the earlier setting. */
    static void silence(Context c) {
        NotificationManager n = c.getSystemService(NotificationManager.class);
        prefs(c).edit().putInt("filter", n.getCurrentInterruptionFilter()).apply();
        n.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY);
    }

    static void restoreSound(Context c) {
        int old = prefs(c).getInt("filter", 0);
        NotificationManager n = c.getSystemService(NotificationManager.class);
        if (old != 0 && n.isNotificationPolicyAccessGranted()) n.setInterruptionFilter(old);
        prefs(c).edit().remove("filter").apply();
    }

    static boolean isBlocked(Context c, String pkg) {
        return remaining(c) > 0 && !pkg.equals(c.getPackageName()) && blocked(c).contains(pkg);
    }
}
