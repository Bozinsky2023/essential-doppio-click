package it.essential.doppioclick;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.provider.Settings;

import java.util.ArrayList;
import java.util.List;

/**
 * Frees the Essential key from its Nothing OS functions, or gives them back.
 *
 * The firmware uses the key in two places. Essential Voice reacts to a double or long press while
 * the keyboard is open, and each of the two has its own setting. Every other press goes to the
 * Essential Recorder app, which tells the gestures apart by itself: it can only be removed as a
 * whole, and only from a PC.
 */
final class EssentialKey {
    static final int SINGLE = 0;
    static final int DOUBLE = 1;
    static final int TRIPLE = 2;
    static final int LONG = 3;
    static final int PRESS_TYPES = 4;

    private static final String RECORDER = "com.nothing.ntessentialrecorder";
    private static final String VOICE_DOUBLE = "nt_essential_voice_action_double_click";
    private static final String VOICE_LONG = "nt_essential_voice_action_hold";
    private static final int VOICE_DOUBLE_DEFAULT = 1;
    private static final int VOICE_LONG_DEFAULT = 0;
    private static final int VOICE_OFF = 2;

    private EssentialKey() {}

    static boolean isFree(Context c, int press) {
        if (recorderActive(c)) return false;
        if (press == DOUBLE) return read(c, VOICE_DOUBLE, VOICE_DOUBLE_DEFAULT) == VOICE_OFF;
        if (press == LONG) return read(c, VOICE_LONG, VOICE_LONG_DEFAULT) == VOICE_OFF;
        return true;
    }

    /** Frees the selected presses. Returns the command left to run on a PC, or an empty string. */
    static String free(Context c, boolean[] selected) {
        List<String> commands = new ArrayList<>();
        if (selected[DOUBLE]) write(c, VOICE_DOUBLE, VOICE_OFF, commands);
        if (selected[LONG]) write(c, VOICE_LONG, VOICE_OFF, commands);
        if (recorderActive(c)) commands.add("pm uninstall --user 0 " + RECORDER);
        return toCommand(c, commands);
    }

    /** Restores the original functions. Returns the command left to run, or an empty string. */
    static String restore(Context c) {
        List<String> commands = new ArrayList<>();
        write(c, VOICE_DOUBLE, VOICE_DOUBLE_DEFAULT, commands);
        write(c, VOICE_LONG, VOICE_LONG_DEFAULT, commands);
        if (!recorderActive(c)) commands.add("cmd package install-existing " + RECORDER);
        return toCommand(c, commands);
    }

    private static boolean recorderActive(Context c) {
        try {
            return c.getPackageManager().getApplicationInfo(RECORDER, 0).enabled;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private static boolean canWrite(Context c) {
        return c.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private static int read(Context c, String key, int fallback) {
        try {
            return Settings.Secure.getInt(c.getContentResolver(), key, fallback);
        } catch (SecurityException e) {
            return fallback;
        }
    }

    /** Writes the setting now if the app is allowed to, otherwise adds it to the PC command. */
    private static void write(Context c, String key, int value, List<String> commands) {
        if (read(c, key, -1) == value) return;
        try {
            if (canWrite(c) && Settings.Secure.putInt(c.getContentResolver(), key, value)) return;
        } catch (SecurityException e) {
            // Falls back to the command.
        }
        commands.add("settings put secure " + key + " " + value);
    }

    private static String toCommand(Context c, List<String> commands) {
        if (commands.isEmpty()) return "";
        if (!canWrite(c)) {
            // Lets the app change the voice settings by itself from now on.
            commands.add(0, "pm grant " + c.getPackageName()
                    + " " + Manifest.permission.WRITE_SECURE_SETTINGS);
        }
        return "adb shell \"" + String.join("; ", commands) + "\"";
    }
}
