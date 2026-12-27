package it.essential.doppioclick;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/** The app chosen for the double click, and launching an app by package name. */
final class Target {
    private static final String KEY = "package";

    private Target() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("target", Context.MODE_PRIVATE);
    }

    static String get(Context c) {
        return prefs(c).getString(KEY, "");
    }

    static void set(Context c, String pkg) {
        prefs(c).edit().putString(KEY, pkg).apply();
    }

    static Intent launchIntent(Context c, String pkg) {
        return pkg.isEmpty() ? null : c.getPackageManager().getLaunchIntentForPackage(pkg);
    }

    static boolean launch(Context c, String pkg) {
        Intent intent = launchIntent(c, pkg);
        if (intent == null) return false;
        try {
            c.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }
}
