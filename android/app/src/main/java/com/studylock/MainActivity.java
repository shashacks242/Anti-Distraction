package com.studylock;

import android.app.Activity;
import android.app.AppOpsManager;
import android.app.NotificationManager;
import android.net.Uri;
import android.os.Process;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final List<String> SOCIAL = Arrays.asList(
        "com.instagram.android", "com.facebook.katana", "com.facebook.orca",
        "com.whatsapp", "com.snapchat.android", "com.twitter.android",
        "com.google.android.youtube", "org.telegram.messenger", "com.reddit.frontpage",
        "com.discord", "com.instagram.barcelona", "com.pinterest");

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<CheckBox> boxes = new ArrayList<>();
    private static final int BG = 0xFF0F1226, CARD = 0xFF1B1F3B, TEXT = 0xFFF5F6FF,
            MUTED = 0xFF9AA0C3, ACCENT = 0xFF7C5CFF;

    private final List<Button> chips = new ArrayList<>();
    private Ring clock;
    private long total = 3_600_000L;
    private EditText minutes;
    private Button start;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            long ms = Session.remaining(MainActivity.this);
            long left = (ms + 999) / 1000;
            boolean idle = left == 0;
            clock.time = idle ? "Ready" : String.format(Locale.US, "%02d:%02d:%02d",
                    left / 3600, left / 60 % 60, left % 60);
            total = Math.max(total, ms);
            clock.progress = idle ? 1f : ms / (float) total;
            clock.invalidate();
            start.setText(idle ? "Start studying" : "Stay focused");
            start.setAlpha(idle ? 1f : 0.5f);
            for (Button c : chips) c.setEnabled(idle);
            start.setEnabled(idle);
            minutes.setEnabled(idle);
            for (CheckBox b : boxes) b.setEnabled(idle);
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(28), dp(20), dp(28));

        root.addView(label("StudyLock", 28, TEXT));
        root.addView(label("Pick a time and start focusing", 14, MUTED));
        clock = new Ring();
        root.addView(clock, new LinearLayout.LayoutParams(-1, dp(260)));

        LinearLayout row = new LinearLayout(this);
        for (int m : new int[] {25, 45, 60, 90}) {
            Button chip = button(row, m + " min", CARD, () -> minutes.setText(String.valueOf(m)));
            chip.setLayoutParams(new LinearLayout.LayoutParams(0, dp(46), 1));
            ((LinearLayout.LayoutParams) chip.getLayoutParams()).setMargins(dp(3), 0, dp(3), 0);
            chips.add(chip);
        }
        root.addView(row);

        minutes = new EditText(this);
        minutes.setInputType(InputType.TYPE_CLASS_NUMBER);
        minutes.setHint("Minutes");
        minutes.setText("60");
        minutes.setTextColor(TEXT);
        minutes.setHintTextColor(MUTED);
        minutes.setGravity(Gravity.CENTER);
        minutes.setBackground(rounded(CARD));
        minutes.setPadding(dp(12), dp(12), dp(12), dp(12));
        add(root, minutes);

        start = button(root, "Start studying", ACCENT, this::startSession);
        add(root, start);
        add(root, button(root, "1. Allow usage access", CARD,
                () -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))));
        add(root, button(root, "2. Allow display over other apps", CARD,
                () -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())))));
        add(root, button(root, "3. Allow Do Not Disturb", CARD,
                () -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))));

        TextView heading = label("Apps to block", 18, TEXT);
        heading.setPadding(0, dp(24), 0, dp(4));
        root.addView(heading);
        addApps(root);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.addView(root);
        setContentView(scroll);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable rounded(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(14));
        return d;
    }

    private TextView label(String text, int size, int color) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    /** Moves a view to the end of the column with space above it. */
    private void add(LinearLayout parent, View v) {
        parent.removeView(v);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(10);
        parent.addView(v, p);
    }

    private Button button(LinearLayout parent, String text, int color, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(TEXT);
        b.setBackground(rounded(color));
        b.setStateListAnimator(null);
        b.setOnClickListener(v -> action.run());
        parent.addView(b);
        return b;
    }

    /** Circular countdown. */
    private class Ring extends View {
        float progress = 1f;
        String time = "Ready";
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Ring() { super(MainActivity.this); }

        @Override protected void onDraw(Canvas canvas) {
            float x = getWidth() / 2f, y = getHeight() / 2f, r = Math.min(x, y) - dp(18);
            RectF box = new RectF(x - r, y - r, x + r, y + r);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(14));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(CARD);
            canvas.drawOval(box, paint);
            paint.setColor(ACCENT);
            canvas.drawArc(box, -90, 360 * progress, false, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(TEXT);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(dp(38));
            canvas.drawText(time, x, y + dp(13), paint);
        }
    }

    private void addApps(LinearLayout parent) {
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = getPackageManager().queryIntentActivities(launcher, 0);
        apps.sort(Comparator.comparing(a -> a.loadLabel(getPackageManager()).toString().toLowerCase()));
        Set<String> saved = Session.blocked(this);
        boolean firstRun = saved.isEmpty();
        Set<String> seen = new HashSet<>();
        for (ResolveInfo app : apps) {
            String pkg = app.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || !seen.add(pkg)) continue;
            CheckBox box = new CheckBox(this);
            box.setText(app.loadLabel(getPackageManager()));
            box.setTag(pkg);
            box.setTextColor(TEXT);
            box.setTextSize(16);
            box.setButtonTintList(ColorStateList.valueOf(ACCENT));
            Drawable icon = app.loadIcon(getPackageManager());
            icon.setBounds(0, 0, dp(32), dp(32));
            box.setCompoundDrawables(null, null, icon, null);
            box.setPadding(dp(10), dp(8), dp(10), dp(8));
            box.setBackground(rounded(CARD));
            box.setChecked(firstRun ? SOCIAL.contains(pkg) : saved.contains(pkg));
            boxes.add(box);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = dp(6);
            parent.addView(box, lp);
        }
    }

    private boolean permitted() {
        int usage = getSystemService(AppOpsManager.class).checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), getPackageName());
        return usage == AppOpsManager.MODE_ALLOWED && Settings.canDrawOverlays(this)
                && getSystemService(NotificationManager.class).isNotificationPolicyAccessGranted();
    }

    private void startSession() {
        if (Session.remaining(this) > 0) return;
        int mins;
        try {
            mins = Integer.parseInt(minutes.getText().toString());
        } catch (NumberFormatException e) {
            mins = 0;
        }
        if (mins < 1 || mins > 720) {
            toast("Enter 1 to 720 minutes");
            return;
        }
        if (!permitted()) {
            toast("Please allow all three permissions first");
            return;
        }
        Set<String> chosen = new HashSet<>();
        for (CheckBox b : boxes) if (b.isChecked()) chosen.add((String) b.getTag());
        if (chosen.isEmpty()) {
            toast("Select at least one app");
            return;
        }
        Session.saveBlocked(this, chosen);
        Session.start(this, mins);
        total = mins * 60_000L;
        Session.silence(this);
        startForegroundService(new Intent(this, BlockService.class));
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    @Override protected void onResume() {
        super.onResume();
        if (Session.remaining(this) > 0) startForegroundService(new Intent(this, BlockService.class));
        else Session.restoreSound(this);
        handler.post(tick);
    }
    @Override protected void onPause() { super.onPause(); handler.removeCallbacks(tick); }
}
