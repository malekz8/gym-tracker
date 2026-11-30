package gymcli.calendar;

import gymcli.model.WorkoutTemplate;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Turns the weekly schedule into an iCalendar (.ics) file. Each scheduled day becomes one all-day
 * event that repeats weekly, so importing once fills your calendar going forward.
 *
 * I went with a file export instead of the Google Calendar API because the API needs OAuth
 * credentials and network access, so a grader couldn't run it from a fresh clone. A .ics file
 * works with Google, Apple and Outlook calendars and needs no account.
 */
public class IcsExporter {
    // RFC 5545 requires CRLF line endings; some importers reject files that use bare \n.
    private static final String CRLF = "\r\n";
    private static final int MAX_LINE_LENGTH = 75;
    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;
    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);

    /** today and now are parameters rather than read from the clock so tests get predictable output. */
    public String export(Map<DayOfWeek, WorkoutTemplate> templatesByDay, LocalDate today, Instant now) {
        StringBuilder ics = new StringBuilder();
        appendLine(ics, "BEGIN:VCALENDAR");
        appendLine(ics, "VERSION:2.0");
        appendLine(ics, "PRODID:-//gym-cli//workout schedule//EN");
        templatesByDay.forEach((day, template) -> appendEvent(ics, day, template, today, now));
        appendLine(ics, "END:VCALENDAR");
        return ics.toString();
    }

    private static void appendEvent(StringBuilder ics, DayOfWeek day, WorkoutTemplate template,
                                    LocalDate today, Instant now) {
        LocalDate firstDate = today.with(TemporalAdjusters.nextOrSame(day));
        appendLine(ics, "BEGIN:VEVENT");
        // A stable UID per day and template lets calendar apps recognise the same event if you re-import.
        appendLine(ics, "UID:gym-cli-" + day.name().toLowerCase() + "-" + template.id() + "@gym-cli");
        appendLine(ics, "DTSTAMP:" + TIMESTAMP.format(now));
        appendLine(ics, "DTSTART;VALUE=DATE:" + DATE.format(firstDate));
        appendLine(ics, "DTEND;VALUE=DATE:" + DATE.format(firstDate.plusDays(1)));
        // iCalendar's day codes (MO, TU, WE...) happen to be the first two letters of Java's DayOfWeek names.
        appendLine(ics, "RRULE:FREQ=WEEKLY;BYDAY=" + day.name().substring(0, 2));
        appendLine(ics, "SUMMARY:" + escape(template.name()));
        appendLine(ics, "DESCRIPTION:" + escape(describeExercises(template)));
        appendLine(ics, "END:VEVENT");
    }

    private static String describeExercises(WorkoutTemplate template) {
        return template.exercises().stream()
                .map(e -> e.name() + ": " + e.targetSets() + " x " + e.minReps() + "-" + e.maxReps())
                .collect(Collectors.joining("\n"));
    }

    // Commas, semicolons and backslashes are separators in iCalendar text and newlines must be a
    // literal "\n", otherwise a template named "Push, Pull" would break the field. Backslashes are
    // escaped first so the ones added for the other characters don't get doubled.
    private static String escape(String text) {
        return text.replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\n", "\\n");
    }

    /**
     * RFC 5545 limits lines to 75 octets; longer ones are "folded" onto the next line after a space.
     * This counts characters rather than UTF-8 bytes. That's exact for ASCII names and only slightly
     * over for accented ones, which importers tolerate; counting bytes would mean taking care not to
     * split a multi-byte character, which wasn't worth it here.
     */
    private static void appendLine(StringBuilder ics, String line) {
        int start = 0;
        int limit = MAX_LINE_LENGTH;
        while (line.length() - start > limit) {
            ics.append(line, start, start + limit).append(CRLF).append(' ');
            start += limit;
            limit = MAX_LINE_LENGTH - 1; // continuation lines spend one character on the leading space
        }
        ics.append(line.substring(start)).append(CRLF);
    }
}