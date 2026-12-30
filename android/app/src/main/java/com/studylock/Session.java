package com.studylock;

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

    static boolean isBlocked(Context c, String pkg) {
        return remaining(c) > 0 && !pkg.equals(c.getPackageName()) && blocked(c).contains(pkg);
    }
}
