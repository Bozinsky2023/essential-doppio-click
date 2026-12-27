package it.essential.doppioclick;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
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
        findViewById(R.id.free).setOnClickListener(v -> chooseFree());
        findViewById(R.id.restore).setOnClickListener(v -> showResult(EssentialKey.restore(this)));
        findViewById(R.id.launch).setOnClickListener(v -> {
            if (!Target.launch(this, typed())) toast(getString(R.string.not_found));
        });
        findViewById(R.id.set).setOnClickListener(v -> {
            String pkg = typed();
            if (Target.launchIntent(this, pkg) == null) {
                toast(getString(R.string.not_found)); // the previous choice stays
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

    private void chooseFree() {
        // The last item is "All".
        int all = EssentialKey.PRESS_TYPES;
        boolean[] checked = new boolean[all + 1];
        new AlertDialog.Builder(this)
                .setTitle(R.string.free_title)
                .setMultiChoiceItems(R.array.press_types, checked, (dialog, which, on) -> {
                    ListView items = ((AlertDialog) dialog).getListView();
                    if (which == all) {
                        for (int i = 0; i < all; i++) setChecked(items, checked, i, on);
                    } else {
                        boolean every = true;
                        for (int i = 0; i < all; i++) every &= checked[i];
                        setChecked(items, checked, all, every);
                    }
                })
                .setPositiveButton(R.string.free, (dialog, which) -> {
                    boolean any = false;
                    for (boolean on : checked) any |= on;
                    if (any) showResult(EssentialKey.free(this, checked));
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void setChecked(ListView items, boolean[] checked, int position, boolean on) {
        checked[position] = on;
        items.setItemChecked(position, on);
    }

    /** Shows the result: done, or the command that has to be run on a PC. */
    private void showResult(String command) {
        showState();
        if (command.isEmpty()) {
            toast(getString(R.string.done));
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.command_title)
                .setMessage(getString(R.string.command_message, command))
                .setPositiveButton(R.string.copy, (dialog, which) -> getSystemService(
                        ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("adb", command)))
                .setNeutralButton(R.string.share, (dialog, which) -> startActivity(
                        Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, command), null)))
                .setNegativeButton(R.string.close, null)
                .setOnDismissListener(dialog -> showState())
                .show();
    }

    private void showState() {
        String[] types = getResources().getStringArray(R.array.press_types);
        List<String> free = new ArrayList<>();
        for (int i = 0; i < EssentialKey.PRESS_TYPES; i++) {
            if (EssentialKey.isFree(this, i)) free.add(types[i]);
        }
        ((TextView) findViewById(R.id.freed)).setText(getString(R.string.freed,
                free.isEmpty() ? getString(R.string.no_press) : TextUtils.join(", ", free)));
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
