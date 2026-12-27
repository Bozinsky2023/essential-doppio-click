package it.essential.calendar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.format.DateFormat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Draws the widget. The row weights are the same as in the row_*.xml layouts. */
final class Renderer {
    static final float PADDING = 12;
    private static final float HEADER = 1.3f;
    private static final float WEEKDAYS = 0.8f;
    private static final float TODAY = 3;
    private static final int RED = 0xFFD71921;

    private final Context context;
    private final WidgetState state;
    private final Locale locale;
    private final float width;
    private final float height;
    private final int strong;
    private final int weak;
    private final Paint shape = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint dots = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint plain = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private Canvas canvas;

    /** The size is in dp. */
    Renderer(Context context, WidgetState state, float width, float height, boolean night) {
        this.context = context;
        this.state = state;
        this.width = width;
        this.height = height;
        locale = context.getResources().getConfiguration().getLocales().get(0);
        strong = night ? 0xFFFFFFFF : 0xFF000000;
        weak = night ? 0xFF9A9A9E : 0xFF6A6A6E;
        dots.setTypeface(context.getResources().getFont(R.font.doto));
        dots.setFontVariationSettings("'wght' 900, 'ROND' 100");
        plain.setTypeface(Typeface.SANS_SERIF);
    }

    Bitmap draw() {
        float scale = Math.min(3, context.getResources().getDisplayMetrics().density);
        Bitmap bitmap = Bitmap.createBitmap(Math.max(1, Math.round(width * scale)),
                Math.max(1, Math.round(height * scale)), Bitmap.Config.ARGB_8888);
        canvas = new Canvas(bitmap);
        canvas.scale(scale, scale);
        if (WidgetState.compact(width, height)) drawCompact();
        else drawMonth();
        return bitmap;
    }

    private void drawMonth() {
        int events = state.eventRows(height);
        int weeks = state.grid().weeks();
        float unit = (height - 2 * PADDING) / (HEADER + WEEKDAYS + weeks + events);
        float column = (width - 2 * PADDING) / 7;
        float y = PADDING;

        float middle = y + unit * HEADER / 2;
        String title = state.month().getMonth().getDisplayName(TextStyle.FULL_STANDALONE, locale);
        if (state.month().getYear() != state.today().getYear()) title += " " + state.month().getYear();
        fit(dots, title.toUpperCase(locale), Math.min(24, unit * 0.8f), column * 5 - 8);
        text(dots, title.toUpperCase(locale), PADDING + 6, middle, strong, Paint.Align.LEFT);
        arrow(PADDING + column * 5.5f, middle, -1);
        arrow(PADDING + column * 6.5f, middle, 1);
        y += unit * HEADER;

        plain.setTextSize(Math.min(12, unit * 0.45f));
        for (int i = 0; i < 7; i++) {
            DayOfWeek day = state.grid().firstDay().plus(i);
            text(plain, day.getDisplayName(TextStyle.NARROW_STANDALONE, locale).toUpperCase(locale),
                    PADDING + column * (i + 0.5f), y + unit * WEEKDAYS / 2, weak, Paint.Align.CENTER);
        }
        y += unit * WEEKDAYS;

        float size = Math.min(18, Math.min(unit, column) * 0.55f);
        for (int week = 0; week < weeks; week++, y += unit) {
            for (int i = 0; i < 7; i++) {
                LocalDate day = state.grid().day(week, i);
                if (day == null) continue;
                float x = PADDING + column * (i + 0.5f);
                boolean today = day.equals(state.today());
                if (today) circle(x, y + unit / 2, Math.min(unit, column) * 0.48f, RED);
                dots.setTextSize(size);
                text(dots, String.format(locale, "%d", day.getDayOfMonth()), x, y + unit * 0.45f,
                        today ? 0xFFFFFFFF : weekend(day) ? weak : strong, Paint.Align.CENTER);
                if (!state.on(day).isEmpty()) {
                    circle(x, y + unit * 0.82f, Math.min(1.8f, unit * 0.06f), today ? 0xFFFFFFFF : RED);
                }
            }
        }

        if (events == 0) return;
        shape.setColor(weak);
        for (float x = PADDING + 6; x <= width - PADDING - 6; x += 5) canvas.drawCircle(x, y, 0.6f, shape);
        for (int i = 0; i < events; i++, y += unit) drawEvent(i, y + unit * 0.55f, Math.min(14, unit * 0.5f));
    }

    private void drawCompact() {
        float unit = (height - 2 * PADDING) / (TODAY + 1);
        LocalDate today = state.today();
        String name = today.getDayOfWeek().getDisplayName(TextStyle.SHORT_STANDALONE, locale)
                + " " + today.getMonth().getDisplayName(TextStyle.SHORT, locale);
        fit(dots, name.toUpperCase(locale), Math.min(20, unit * 0.65f), width - 2 * PADDING - 24);
        text(dots, name.toUpperCase(locale), PADDING + 4, PADDING + unit * 0.4f, strong, Paint.Align.LEFT);
        circle(width - PADDING - 8, PADDING + unit * 0.4f, 4, RED);
        String number = String.format(locale, "%d", today.getDayOfMonth());
        fit(dots, number, unit * 2.4f, width - 2 * PADDING - 8);
        text(dots, number, PADDING + 4, PADDING + unit * 1.9f, strong, Paint.Align.LEFT);
        drawEvent(0, PADDING + unit * (TODAY + 0.55f), Math.min(14, unit * 0.5f));
    }

    private void drawEvent(int index, float middle, float size) {
        float left = PADDING + 6;
        float right = width - PADDING - 4;
        plain.setTextSize(size);
        List<Event> upcoming = state.upcoming();
        if (index >= upcoming.size()) {
            if (index == 0) {
                String empty = context.getString(state.allowed() ? R.string.no_events : R.string.allow);
                ellipsized(empty, left, right, middle, state.allowed() ? weak : strong);
            }
            return;
        }
        Event event = upcoming.get(index);
        circle(left + 1, middle, 2.5f, RED);
        dots.setTextSize(size);
        String when = when(event);
        text(dots, when, left + 10, middle, strong, Paint.Align.LEFT);
        ellipsized(event.title(), left + 10 + dots.measureText(when) + 8, right, middle, strong);
    }

    /** The time for today's events, the day for the later ones. */
    private String when(Event event) {
        if (event.first().isAfter(state.today())) {
            String day = event.first().getDayOfWeek().getDisplayName(TextStyle.SHORT, locale);
            return (day + " " + event.first().getDayOfMonth()).toUpperCase(locale);
        }
        if (event.allDay() || event.first().isBefore(state.today())) return context.getString(R.string.all_day);
        return DateFormat.getTimeFormat(context).format(new Date(event.begin()));
    }

    private static boolean weekend(LocalDate day) {
        return day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    private void arrow(float x, float y, int direction) {
        // Five dots in the shape of a chevron.
        for (int i = -2; i <= 2; i++) {
            circle(x + direction * (1 - Math.abs(i)) * 3f, y + i * 3f, 1.3f, strong);
        }
    }

    private void circle(float x, float y, float radius, int color) {
        shape.setColor(color);
        canvas.drawCircle(x, y, radius, shape);
    }

    private static void fit(TextPaint paint, String text, float size, float available) {
        paint.setTextSize(size);
        float measured = paint.measureText(text);
        if (measured > available) paint.setTextSize(size * available / measured);
    }

    private void ellipsized(String text, float left, float right, float middle, int color) {
        String line = text.replace('\n', ' ');
        float available = right - left;
        if (plain.measureText(line) > available) {
            int length = plain.breakText(line, true, Math.max(0, available - plain.measureText("…")), null);
            line = line.substring(0, length).trim() + "…";
        }
        text(plain, line, left, middle, color, Paint.Align.LEFT);
    }

    /** Draws the text with the capitals centred on the given height. */
    private void text(TextPaint paint, String text, float x, float middle, int color, Paint.Align align) {
        paint.setColor(color);
        paint.setTextAlign(align);
        canvas.drawText(text, x, middle + paint.getTextSize() * 0.35f, paint);
    }
}
