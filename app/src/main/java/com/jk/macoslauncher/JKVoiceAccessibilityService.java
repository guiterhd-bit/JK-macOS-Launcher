package com.jk.macoslauncher;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

/**
 * Prototype hook for JK Voice visibility detection.
 * This is NOT a recovered copy of launcherT's original OverlayService.
 * Replace/merge with the original service implementation when its source is supplied.
 */
public class JKVoiceAccessibilityService extends AccessibilityService {
    private static final String JK_VOICE_PACKAGE = "com.jkvoice.assistant";
    private boolean wasVisible = false;
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getPackageName() == null) return;
        boolean visible = JK_VOICE_PACKAGE.contentEquals(event.getPackageName());
        if (visible != wasVisible) {
            wasVisible = visible;
            // Hook point: show/hide launcher overlay without covering JK Voice.
            // Intentionally no overlay window is drawn in this first build.
        }
    }
    @Override public void onInterrupt() { wasVisible = false; }
}
