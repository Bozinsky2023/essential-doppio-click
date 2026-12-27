package it.essential.calendar;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;

/** Places the days of a month in weeks. */
record MonthGrid(YearMonth month, DayOfWeek firstDay) {

    private int offset() {
        return Math.floorMod(month.atDay(1).getDayOfWeek().getValue() - firstDay.getValue(), 7);
    }

    int weeks() {
        return (offset() + month.lengthOfMonth() + 6) / 7;
    }

    /** The date in a cell, or null when the cell is outside the month. */
    LocalDate day(int week, int column) {
        int day = week * 7 + column - offset() + 1;
        return day < 1 || day > month.lengthOfMonth() ? null : month.atDay(day);
    }
}
