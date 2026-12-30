package com.studylock;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

public class BlockService extends AccessibilityService {
    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        CharSequence pkg = event.getPackageName();
        if (pkg != null && Session.isBlocked(this, pkg.toString())) {
            performGlobalAction(GLOBAL_ACTION_HOME);
            long minutes = (Session.remaining(this) + 59_999) / 60_000;
            Toast.makeText(this, "Blocked. Keep studying: " + minutes + " min left", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onInterrupt() { }
}
