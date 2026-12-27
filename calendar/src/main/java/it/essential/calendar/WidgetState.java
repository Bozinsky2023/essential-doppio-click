package it.essential.calendar;

import android.content.Context;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** What a widget shows. */
record WidgetState(LocalDate today, MonthGrid grid, List<Event> events, List<Event> upcoming, boolean allowed) {
    private static final int DAYS_AHEAD = 60;
    private static final int MAX_EVENTS = 3;

    static WidgetState load(Context context, YearMonth shown) {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);
        YearMonth month = shown == null ? YearMonth.from(today) : shown;
        Locale locale = context.getResources().getConfiguration().getLocales().get(0);
        return new WidgetState(today, new MonthGrid(month, WeekFields.of(locale).getFirstDayOfWeek()),
                Events.between(context, month.atDay(1), month.atEndOfMonth()),
                Event.upcoming(Events.between(context, today, today.plusDays(DAYS_AHEAD)),
                        System.currentTimeMillis(), zone),
                Events.allowed(context));
    }

    /** Too small for the month: only today and the next event. */
    static boolean compact(float width, float height) {
        return width < 220 || height < 220;
    }

    YearMonth month() {
        return grid.month();
    }

    List<Event> on(LocalDate day) {
        List<Event> result = new ArrayList<>();
        for (Event event : events) {
            if (event.on(day)) result.add(event);
        }
        return result;
    }

    /** How many event rows fit under the month. */
    int eventRows(float height) {
        int free = (int) ((height - 2 * Renderer.PADDING) / 30) - 2 - grid.weeks();
        int wanted = Math.max(1, upcoming.size());
        return Math.max(allowed ? 0 : 1, Math.min(Math.min(free, MAX_EVENTS), wanted));
    }
}
