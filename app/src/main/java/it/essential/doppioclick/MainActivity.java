package it.essential.doppioclick;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;

public class MainActivity extends Activity {
    private static final class App {
        final String label;
        final String pkg;

        App(String label, String pkg) {
            this.label = label;
            this.pkg = pkg;
        }

        @Override
        public String toString() {
            return label + "\n" + pkg;
        }
    }

    private List<App> apps = new ArrayList<>();
    private ArrayAdapter<App> adapter;
    private EditText name;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        name = findViewById(R.id.name);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, new ArrayList<>());
        ListView list = findViewById(R.id.list);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            name.setText(adapter.getItem(position).pkg);
            name.setSelection(name.length());
        });
        name.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                showApps();
            }
        });
        findViewById(R.id.accessibility).setOnClickListener(
                v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        findViewById(R.id.launch).setOnClickListener(v -> {
            if (!Target.launch(this, typed())) toast(getString(R.string.not_found));
        });
        findViewById(R.id.set).setOnClickListener(v -> {
            String pkg = typed();
            if (Target.launchIntent(this, pkg) == null) {
                toast(getString(R.string.not_found)); // la scelta precedente resta
                return;
            }
            Target.set(this, pkg);
            toast(getString(R.string.saved, pkg));
            showState();
        });
        loadApps();
    }

    @Override
    protected void onResume() {
        super.onResume();
        showState();
    }

    private String typed() {
        return name.getText().toString().trim();
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private void showState() {
        String pkg = Target.get(this);
        ((TextView) findViewById(R.id.current)).setText(
                getString(R.string.current, pkg.isEmpty() ? getString(R.string.none) : pkg));
        boolean on = serviceEnabled();
        ((TextView) findViewById(R.id.status)).setText(on ? R.string.service_on : R.string.service_off);
        findViewById(R.id.accessibility).setVisibility(on ? View.GONE : View.VISIBLE);
    }

    private boolean serviceEnabled() {
        String enabled = Settings.Secure.getString(
                getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (TextUtils.isEmpty(enabled)) return false;
        ComponentName service = new ComponentName(this, KeyService.class);
        for (String item : enabled.split(":")) {
            if (service.equals(ComponentName.unflattenFromString(item))) return true;
        }
        return false;
    }

    private void loadApps() {
        PackageManager pm = getPackageManager();
        new Thread(() -> {
            Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            TreeMap<String, App> sorted = new TreeMap<>();
            for (ResolveInfo info : pm.queryIntentActivities(main, 0)) {
                String pkg = info.activityInfo.packageName;
                String label = info.activityInfo.applicationInfo.loadLabel(pm).toString();
                sorted.put(label.toLowerCase(Locale.getDefault()) + "\n" + pkg, new App(label, pkg));
            }
            List<App> loaded = new ArrayList<>(sorted.values());
            runOnUiThread(() -> {
                apps = loaded;
                showApps();
            });
        }).start();
    }

    private void showApps() {
        String text = typed().toLowerCase(Locale.getDefault());
        adapter.clear();
        for (App app : apps) {
            if (app.toString().toLowerCase(Locale.getDefault()).contains(text)) adapter.add(app);
        }
    }
}
