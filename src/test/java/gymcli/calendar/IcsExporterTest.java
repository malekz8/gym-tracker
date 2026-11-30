package gymcli.calendar;

import gymcli.model.Exercise;
import gymcli.model.WorkoutTemplate;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class IcsExporterTest {
    private static final LocalDate SUNDAY = LocalDate.of(2026, 11, 29);
    private static final Instant NOW = Instant.parse("2026-11-29T12:00:00Z");
    private final IcsExporter exporter = new IcsExporter();

    @Test
    void createsWeeklyEventStartingOnNextMatchingDay() {
        WorkoutTemplate push = new WorkoutTemplate(1, "Push Day",
                List.of(new Exercise(1, "Bench Press", 3, 8, 12, 2.5)));
        String ics = exporter.export(Map.of(DayOfWeek.MONDAY, push), SUNDAY, NOW);

        assertTrue(ics.contains("DTSTART;VALUE=DATE:20261130\r\n"));
        assertTrue(ics.contains("RRULE:FREQ=WEEKLY;BYDAY=MO\r\n"));
        assertTrue(ics.contains("SUMMARY:Push Day\r\n"));
        assertTrue(ics.contains("DESCRIPTION:Bench Press: 3 x 8-12\r\n"));
    }

    @Test
    void workoutScheduledForTodayStartsToday() {
        WorkoutTemplate legs = new WorkoutTemplate(2, "Legs", List.of());
        String ics = exporter.export(Map.of(DayOfWeek.SUNDAY, legs), SUNDAY, NOW);
        assertTrue(ics.contains("DTSTART;VALUE=DATE:20261129\r\n"));
    }

    @Test
    void escapesCommasAndSemicolonsInNames() {
        WorkoutTemplate template = new WorkoutTemplate(3, "Push, Pull; Legs", List.of());
        String ics = exporter.export(Map.of(DayOfWeek.MONDAY, template), SUNDAY, NOW);
        assertTrue(ics.contains("SUMMARY:Push\\, Pull\\; Legs\r\n"));
    }

    @Test
    void foldsLinesLongerThan75Characters() {
        WorkoutTemplate template = new WorkoutTemplate(4, "A".repeat(200), List.of());
        String ics = exporter.export(Map.of(DayOfWeek.MONDAY, template), SUNDAY, NOW);
        for (String line : ics.split("\r\n")) {
            assertTrue(line.length() <= 75, "line too long: " + line.length());
        }
    }
}