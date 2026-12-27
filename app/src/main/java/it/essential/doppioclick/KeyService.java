package it.essential.doppioclick;

import android.accessibilityservice.AccessibilityService;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

/**
 * Detects a double click of the Essential key.
 * Android turns the service back on by itself after every reboot, as long as it stays enabled
 * in the accessibility settings.
 */
public class KeyService extends AccessibilityService {
    /** The key has no Android keyCode: it is recognised by its hardware code. */
    private static final int ESSENTIAL_SCAN_CODE = 250;
    private static final long DOUBLE_CLICK_MS = 500;

    private long lastDown = -DOUBLE_CLICK_MS;

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        if (event.getScanCode() == ESSENTIAL_SCAN_CODE
                && event.getAction() == KeyEvent.ACTION_DOWN
                && event.getRepeatCount() == 0) {
            long now = event.getEventTime();
            if (now - lastDown < DOUBLE_CLICK_MS) {
                lastDown = -DOUBLE_CLICK_MS;
                Target.launch(this, Target.get(this));
            } else {
                lastDown = now;
            }
        }
        return false; // no key is ever blocked
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}
}
