package it.essential.calendar;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** One occurrence of an event. The days are both included; the times are in milliseconds. */
record Event(long id, String title, long begin, long end, boolean allDay, LocalDate first, LocalDate last) {

    boolean on(LocalDate day) {
        return !day.isBefore(first) && !day.isAfter(last);
    }

    /** All-day events are stored in UTC, so only their days are reliable. */
    private long localBegin(ZoneId zone) {
        return allDay ? first.atStartOfDay(zone).toInstant().toEpochMilli() : begin;
    }

    /** When the event stops being current. */
    long localEnd(ZoneId zone) {
        return allDay ? last.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() : end;
    }

    /** The events that are not over yet, in order. */
    static List<Event> upcoming(List<Event> events, long now, ZoneId zone) {
        List<Event> result = new ArrayList<>();
        for (Event event : events) {
            if (event.localEnd(zone) > now) result.add(event);
        }
        result.sort(Comparator.comparingLong(event -> event.localBegin(zone)));
        return result;
    }
}
