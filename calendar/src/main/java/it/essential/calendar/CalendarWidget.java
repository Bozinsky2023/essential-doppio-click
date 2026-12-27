package it.essential.calendar;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.util.SizeF;
import android.widget.RemoteViews;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CalendarWidget extends AppWidgetProvider {
    private static final String ACTION_MONTH = "it.essential.calendar.MONTH";
    private static final String ACTION_REFRESH = "it.essential.calendar.REFRESH";
    private static final String EXTRA_MONTH = "month";
    private static final long ALARM_WINDOW = 10 * 60 * 1000;
    private static final int[] DAYS = {R.id.day0, R.id.day1, R.id.day2, R.id.day3, R.id.day4, R.id.day5, R.id.day6};
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (AppWidgetManager.ACTION_APPWIDGET_DELETED.equals(action)
                || AppWidgetManager.ACTION_APPWIDGET_DISABLED.equals(action)
                || AppWidgetManager.ACTION_APPWIDGET_ENABLED.equals(action)) {
            super.onReceive(context, intent);
            return;
        }
        if (ACTION_MONTH.equals(action)) {
            int id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0);
            months(context).edit().putString(key(id), intent.getStringExtra(EXTRA_MONTH)).apply();
        }
        PendingResult result = goAsync();
        refresh(context, result::finish);
    }

    @Override
    public void onDeleted(Context context, int[] ids) {
        SharedPreferences.Editor editor = months(context).edit();
        for (int id : ids) editor.remove(key(id));
        editor.apply();
    }

    @Override
    public void onDisabled(Context context) {
        CalendarJob.cancel(context);
        context.getSystemService(AlarmManager.class).cancel(refreshIntent(context));
    }

    /** Draws every widget again in the background, then runs the given action. */
    static void refresh(Context context, Runnable done) {
        Context app = context.getApplicationContext();
        WORKER.execute(() -> {
            try {
                AppWidgetManager manager = AppWidgetManager.getInstance(app);
                int[] ids = manager.getAppWidgetIds(new ComponentName(app, CalendarWidget.class));
                if (ids.length == 0) return;
                CalendarJob.ensure(app);
                WidgetState state = null;
                for (int id : ids) {
                    state = WidgetState.load(app, shownMonth(app, id));
                    manager.updateAppWidget(id, views(app, id, state, manager.getAppWidgetOptions(id)));
                }
                scheduleRefresh(app, state);
            } finally {
                done.run();
            }
        });
    }

    private static SharedPreferences months(Context context) {
        return context.getSharedPreferences("months", Context.MODE_PRIVATE);
    }

    private static String key(int id) {
        return Integer.toString(id);
    }

    /** The month chosen with the arrows. It is valid only on the day of the choice. */
    private static YearMonth shownMonth(Context context, int id) {
        String saved = months(context).getString(key(id), null);
        if (saved == null) return null;
        String[] parts = saved.split("@");
        return parts[1].equals(LocalDate.now().toString()) ? YearMonth.parse(parts[0]) : null;
    }

    /** Next refresh: at midnight, or before that when a shown event ends. */
    private static void scheduleRefresh(Context context, WidgetState state) {
        ZoneId zone = ZoneId.systemDefault();
        long time = state.today().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli();
        for (Event event : state.upcoming()) time = Math.min(time, event.localEnd(zone));
        context.getSystemService(AlarmManager.class)
                .setWindow(AlarmManager.RTC, time, ALARM_WINDOW, refreshIntent(context));
    }

    private static PendingIntent refreshIntent(Context context) {
        return PendingIntent.getBroadcast(context, 0,
                new Intent(context, CalendarWidget.class).setAction(ACTION_REFRESH),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** One drawing for each size the launcher uses, for example portrait and landscape. */
    static RemoteViews views(Context context, int id, WidgetState state, Bundle options) {
        List<SizeF> sizes = options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
        if (sizes == null || sizes.isEmpty()) {
            sizes = new ArrayList<>();
            sizes.add(new SizeF(Math.max(110, options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320)),
                    Math.max(110, options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 320))));
        }
        Map<SizeF, RemoteViews> views = new HashMap<>();
        for (SizeF size : sizes) {
            if (views.size() < 4) views.put(size, views(context, id, state, size.getWidth(), size.getHeight()));
        }
        return new RemoteViews(views);
    }

    static RemoteViews views(Context context, int id, WidgetState state, float width, float height) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget);
        views.setIcon(R.id.picture, "setImageIcon",
                picture(context, state, width, height, false), picture(context, state, width, height, true));
        views.removeAllViews(R.id.rows);
        if (WidgetState.compact(width, height)) {
            RemoteViews today = row(context, R.layout.row_today);
            openDay(context, today, R.id.today, state, state.today());
            views.addView(R.id.rows, today);
            views.addView(R.id.rows, eventRow(context, state, 0));
            return views;
        }
        RemoteViews header = row(context, R.layout.row_header);
        header.setContentDescription(R.id.title, state.month().format(DateTimeFormatter.ofPattern("LLLL yyyy")));
        header.setOnClickPendingIntent(R.id.title, showMonth(context, id, YearMonth.from(state.today()), 0));
        header.setContentDescription(R.id.previous, context.getString(R.string.previous));
        header.setOnClickPendingIntent(R.id.previous, showMonth(context, id, state.month().minusMonths(1), 1));
        header.setContentDescription(R.id.next, context.getString(R.string.next));
        header.setOnClickPendingIntent(R.id.next, showMonth(context, id, state.month().plusMonths(1), 2));
        views.addView(R.id.rows, header);
        views.addView(R.id.rows, row(context, R.layout.row_weekdays));
        for (int week = 0; week < state.grid().weeks(); week++) {
            RemoteViews row = row(context, R.layout.row_week);
            for (int i = 0; i < 7; i++) {
                LocalDate day = state.grid().day(week, i);
                if (day != null) openDay(context, row, DAYS[i], state, day);
            }
            views.addView(R.id.rows, row);
        }
        for (int i = 0; i < state.eventRows(height); i++) views.addView(R.id.rows, eventRow(context, state, i));
        return views;
    }

    private static RemoteViews row(Context context, int layout) {
        return new RemoteViews(context.getPackageName(), layout);
    }

    /** A compressed picture: plain bitmaps for every size and theme would exceed the widget memory limit. */
    private static Icon picture(Context context, WidgetState state, float width, float height, boolean night) {
        Bitmap bitmap = new Renderer(context, state, width, height, night).draw();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        bitmap.recycle();
        return Icon.createWithData(out.toByteArray(), 0, out.size());
    }

    private static void openDay(Context context, RemoteViews views, int view, WidgetState state, LocalDate day) {
        int events = state.on(day).size();
        String text = day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL));
        if (events > 0) {
            text += ", " + context.getResources().getQuantityString(R.plurals.events, events, events);
        }
        views.setContentDescription(view, text);
        // Noon, so that the day stays the same if the calendar app uses another time zone.
        long time = day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        Uri.Builder uri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time");
        ContentUris.appendId(uri, time);
        views.setOnClickPendingIntent(view, open(context, new Intent(Intent.ACTION_VIEW, uri.build()), 0));
    }

    private static RemoteViews eventRow(Context context, WidgetState state, int index) {
        RemoteViews row = row(context, R.layout.row_event);
        if (!state.allowed()) {
            row.setContentDescription(R.id.event, context.getString(R.string.allow));
            row.setOnClickPendingIntent(R.id.event, open(context, new Intent(context, MainActivity.class), 0));
        } else if (index < state.upcoming().size()) {
            Event event = state.upcoming().get(index);
            row.setContentDescription(R.id.event, event.title());
            Intent intent = new Intent(Intent.ACTION_VIEW,
                    ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.id()))
                    .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.begin())
                    .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.end());
            // The repetitions of an event differ only in the times.
            row.setOnClickPendingIntent(R.id.event, open(context, intent, Long.hashCode(event.begin())));
        } else {
            row.setContentDescription(R.id.event, context.getString(R.string.no_events));
        }
        return row;
    }

    private static PendingIntent open(Context context, Intent intent, int code) {
        return PendingIntent.getActivity(context, code, intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private static PendingIntent showMonth(Context context, int id, YearMonth month, int button) {
        Intent intent = new Intent(context, CalendarWidget.class).setAction(ACTION_MONTH)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra(EXTRA_MONTH, month + "@" + LocalDate.now());
        return PendingIntent.getBroadcast(context, id * 3 + button, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
