package it.essential.calendar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

/** Applies the widget as a launcher does. The pictures are saved in build/widget. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35)
public class WidgetTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 27);
    private final Context context = RuntimeEnvironment.getApplication();

    private static Event event(long id, String title, LocalDate day, int hour) {
        long begin = day.atTime(hour, 30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        return new Event(id, title, begin, begin + 3600_000, false, day, day);
    }

    private static WidgetState state(YearMonth month, boolean allowed) {
        List<Event> upcoming = allowed ? List.of(event(1, "Riunione", TODAY, 9),
                event(2, "Dentista", TODAY, 15),
                event(3, "Cena", TODAY.plusDays(3), 20)) : List.of();
        return new WidgetState(TODAY, new MonthGrid(month, DayOfWeek.MONDAY), upcoming, upcoming, allowed);
    }

    private View show(String name, WidgetState state, int width, int height) throws Exception {
        float density = context.getResources().getDisplayMetrics().density;
        FrameLayout parent = new FrameLayout(context);
        View view = CalendarWidget.views(context, 7, state, width, height).apply(context, parent);
        parent.addView(view);
        int w = Math.round(width * density);
        int h = Math.round(height * density);
        parent.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        parent.layout(0, 0, w, h);
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        parent.draw(new Canvas(bitmap));
        File folder = new File("build/widget");
        folder.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(folder, name + ".png"))) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        return view;
    }

    @Test
    @Config(qualifiers = "it-night-xxhdpi")
    public void monthAndEventsAtNight() throws Exception {
        View view = show("night", state(YearMonth.of(2026, 12), true), 360, 380);
        ViewGroup rows = view.findViewById(R.id.rows);
        assertEquals(2 + 5 + 3, rows.getChildCount());
        View today = rows.getChildAt(2 + 3).findViewById(R.id.day6);
        assertTrue(today.hasOnClickListeners());
        assertEquals("domenica 27 dicembre 2026, 2 eventi", today.getContentDescription().toString());
        assertEquals(false, rows.getChildAt(2).findViewById(R.id.day0).hasOnClickListeners());
    }

    @Test
    @Config(qualifiers = "it-notnight-xxhdpi")
    public void lightTheme() throws Exception {
        List<Event> events = List.of(event(1, "Un titolo molto lungo che non entra tutto nella riga del widget", TODAY, 9));
        WidgetState state = new WidgetState(TODAY, new MonthGrid(YearMonth.of(2026, 12), DayOfWeek.MONDAY),
                events, events, true);
        assertNotNull(show("light", state, 360, 380));
    }

    @Test
    @Config(qualifiers = "it-night-xxhdpi")
    public void smallShowsTodayAndNextEvent() throws Exception {
        View view = show("small", state(YearMonth.of(2026, 12), true), 170, 180);
        assertEquals(2, ((ViewGroup) view.findViewById(R.id.rows)).getChildCount());
    }

    @Test
    @Config(qualifiers = "it-night-xxhdpi")
    public void withoutPermissionTheRowOpensTheApp() throws Exception {
        View view = show("no-permission", state(YearMonth.of(2027, 8), false), 300, 230);
        assertTrue(view.findViewById(R.id.event).hasOnClickListeners());
    }
}
