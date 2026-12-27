package it.essential.doppioclick;

import android.accessibilityservice.AccessibilityService;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

/**
 * Riconosce il doppio click del pulsante Essential.
 * Android riattiva da solo il servizio dopo ogni riavvio, finché resta acceso
 * nelle impostazioni di accessibilità.
 */
public class KeyService extends AccessibilityService {
    /** Il pulsante non ha un keyCode Android: si riconosce dal codice hardware. */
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
        return false; // nessun tasto viene bloccato
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}
}
