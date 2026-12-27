package it.essential.calendar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

public class CalendarTest {
    private static final ZoneId ROME = ZoneId.of("Europe/Rome");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 27);

    private static long at(int hour) {
        return TODAY.atTime(hour, 0).atZone(ROME).toInstant().toEpochMilli();
    }

    private static Event timed(long id, int from, int to) {
        return new Event(id, "", at(from), at(to), false, TODAY, TODAY);
    }

    private static Event allDay(long id, LocalDate first, LocalDate last) {
        return new Event(id, "", LocalDateTime.of(first, java.time.LocalTime.MIDNIGHT).toInstant(ZoneOffset.UTC).toEpochMilli(),
                last.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(), true, first, last);
    }

    private static List<Long> ids(List<Event> events) {
        return events.stream().map(Event::id).toList();
    }

    @Test
    public void monthStartsOnTheRightColumn() {
        MonthGrid monday = new MonthGrid(YearMonth.of(2026, 12), DayOfWeek.MONDAY);
        assertNull(monday.day(0, 0));
        assertEquals(LocalDate.of(2026, 12, 1), monday.day(0, 1));
        assertEquals(LocalDate.of(2026, 12, 31), monday.day(4, 3));
        assertNull(monday.day(4, 4));
        assertEquals(LocalDate.of(2026, 12, 1), new MonthGrid(YearMonth.of(2026, 12), DayOfWeek.SUNDAY).day(0, 2));
    }

    @Test
    public void monthHasFourToSixWeeks() {
        assertEquals(4, new MonthGrid(YearMonth.of(2027, 2), DayOfWeek.MONDAY).weeks());
        assertEquals(5, new MonthGrid(YearMonth.of(2026, 12), DayOfWeek.MONDAY).weeks());
        assertEquals(6, new MonthGrid(YearMonth.of(2026, 8), DayOfWeek.MONDAY).weeks());
    }

    @Test
    public void upcomingSkipsFinishedEventsAndSorts() {
        List<Event> events = List.of(timed(1, 15, 16), timed(2, 8, 9), timed(3, 9, 11));
        assertEquals(List.of(3L, 1L), ids(Event.upcoming(events, at(10), ROME)));
    }

    @Test
    public void allDayEventLastsUntilLocalMidnight() {
        List<Event> events = List.of(timed(1, 9, 10), allDay(2, TODAY, TODAY), allDay(3, TODAY.minusDays(1), TODAY.minusDays(1)));
        // At 00:30 in Rome yesterday's event is not over yet in UTC.
        assertEquals(List.of(2L, 1L), ids(Event.upcoming(events, at(0) + 30 * 60 * 1000, ROME)));
        assertEquals(List.of(2L), ids(Event.upcoming(events, at(23), ROME)));
    }

    @Test
    public void longEventCoversEveryDay() {
        Event event = allDay(1, TODAY, TODAY.plusDays(2));
        assertEquals(false, event.on(TODAY.minusDays(1)));
        assertEquals(true, event.on(TODAY.plusDays(2)));
        assertEquals(false, event.on(TODAY.plusDays(3)));
    }
}
