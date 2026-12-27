package it.essential.calendar;

import android.Manifest;
import android.content.ContentUris;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract.Attendees;
import android.provider.CalendarContract.Calendars;
import android.provider.CalendarContract.Instances;

import java.time.LocalDate;
import java.time.temporal.JulianFields;
import java.util.ArrayList;
import java.util.List;

/** Reads the phone calendar, which Android keeps in sync with the accounts. */
final class Events {
    private static final String[] COLUMNS = {Instances.EVENT_ID, Instances.TITLE, Instances.BEGIN,
            Instances.END, Instances.ALL_DAY, Instances.START_DAY, Instances.END_DAY};
    // Only calendars turned on in the calendar app, without cancelled or declined events.
    private static final String FILTER = Instances.VISIBLE + "=1 AND ("
            + Instances.STATUS + " IS NULL OR " + Instances.STATUS + "!=" + Instances.STATUS_CANCELED
            + ") AND (" + Instances.SELF_ATTENDEE_STATUS + " IS NULL OR "
            + Instances.SELF_ATTENDEE_STATUS + "!=" + Attendees.ATTENDEE_STATUS_DECLINED + ")";

    private Events() {}

    static boolean allowed(Context context) {
        return context.checkSelfPermission(Manifest.permission.READ_CALENDAR)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** The events between two days, both included. */
    static List<Event> between(Context context, LocalDate first, LocalDate last) {
        List<Event> events = new ArrayList<>();
        if (!allowed(context)) return events;
        Uri.Builder uri = Instances.CONTENT_BY_DAY_URI.buildUpon();
        ContentUris.appendId(uri, first.getLong(JulianFields.JULIAN_DAY));
        ContentUris.appendId(uri, last.getLong(JulianFields.JULIAN_DAY));
        try (Cursor cursor = context.getContentResolver().query(
                uri.build(), COLUMNS, FILTER, null, Instances.BEGIN)) {
            while (cursor != null && cursor.moveToNext()) {
                String title = cursor.getString(1);
                events.add(new Event(cursor.getLong(0), title == null ? "" : title,
                        cursor.getLong(2), cursor.getLong(3), cursor.getInt(4) != 0,
                        date(cursor.getLong(5)), date(cursor.getLong(6))));
            }
        }
        return events;
    }

    private static LocalDate date(long julianDay) {
        return LocalDate.ofEpochDay(0).with(JulianFields.JULIAN_DAY, julianDay);
    }

    /** One line for each calendar on the phone, to check that the account is there. */
    static List<String> calendars(Context context) {
        List<String> names = new ArrayList<>();
        try (Cursor cursor = context.getContentResolver().query(Calendars.CONTENT_URI,
                new String[] {Calendars.ACCOUNT_NAME, Calendars.CALENDAR_DISPLAY_NAME, Calendars.VISIBLE},
                null, null, Calendars.ACCOUNT_NAME)) {
            while (cursor != null && cursor.moveToNext()) {
                String name = cursor.getString(0) + " – " + cursor.getString(1);
                names.add(cursor.getInt(2) != 0 ? name : context.getString(R.string.hidden, name));
            }
        }
        return names;
    }
}
