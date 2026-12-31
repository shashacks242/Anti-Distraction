package com.studylock;

import android.app.*;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.*;
import android.widget.Toast;

/** Runs during a session and sends the user home when a blocked app is on screen. */
public class BlockService extends Service {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String current = "";
    private long since;

    private final Runnable check = new Runnable() {
        @Override public void run() {
            if (Session.remaining(BlockService.this) == 0) {
                Session.restoreSound(BlockService.this);
                stopSelf();
                return;
            }
            long now = System.currentTimeMillis();
            UsageEvents events = getSystemService(UsageStatsManager.class).queryEvents(since, now);
            UsageEvents.Event e = new UsageEvents.Event();
            while (events.getNextEvent(e)) {
                if (e.getEventType() == UsageEvents.Event.ACTIVITY_RESUMED) current = e.getPackageName();
            }
            since = now - 2000;
            if (Session.isBlocked(BlockService.this, current)) {
                startActivity(new Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_HOME)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                Toast.makeText(BlockService.this, "Blocked. Keep studying.", Toast.LENGTH_SHORT).show();
            }
            handler.postDelayed(this, 700);
        }
    };

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(
                "session", "Study session", NotificationManager.IMPORTANCE_LOW));
        Notification note = new Notification.Builder(this, "session")
                .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
                .setContentTitle("StudyLock is on")
                .setContentText("Stay focused")
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, note);
        }
        since = System.currentTimeMillis() - 10_000;
        handler.removeCallbacks(check);
        handler.post(check);
        return START_STICKY;
    }

    @Override public void onDestroy() { handler.removeCallbacks(check); }
    @Override public IBinder onBind(Intent intent) { return null; }
}
