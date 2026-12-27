package it.essential.calendar;

import android.Manifest;
import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** Asks for the calendar permission and shows which calendars are on the phone. */
public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        findViewById(R.id.permission).setOnClickListener(
                v -> requestPermissions(new String[] {Manifest.permission.READ_CALENDAR}, 0));
        findViewById(R.id.accounts).setOnClickListener(
                v -> startActivity(new Intent(Settings.ACTION_SYNC_SETTINGS)));
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        View add = findViewById(R.id.add);
        add.setVisibility(manager.isRequestPinAppWidgetSupported() ? View.VISIBLE : View.GONE);
        add.setOnClickListener(v -> manager.requestPinAppWidget(
                new ComponentName(this, CalendarWidget.class), null, null));
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean allowed = Events.allowed(this);
        findViewById(R.id.permission).setVisibility(allowed ? View.GONE : View.VISIBLE);
        TextView status = findViewById(R.id.status);
        if (allowed) {
            List<String> calendars = Events.calendars(this);
            status.setText(calendars.isEmpty() ? getString(R.string.no_calendars)
                    : getString(R.string.calendars, String.join("\n", calendars)));
        } else {
            status.setText(R.string.permission_off);
        }
        CalendarWidget.refresh(this, () -> {});
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        // After two refusals Android does not ask any more: the settings are the only way.
        if (results.length > 0 && results[0] != PackageManager.PERMISSION_GRANTED
                && !shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR)) {
            Toast.makeText(this, R.string.permission_settings, Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", getPackageName(), null)));
        }
    }
}
