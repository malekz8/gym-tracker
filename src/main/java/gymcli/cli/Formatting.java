package gymcli.cli;

import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.Locale;

final class Formatting {
    private Formatting() {
    }

    /** Shows 60 instead of 60.0 but keeps 62.5, since most weights are whole numbers. */
    static String weight(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }

    static String dayName(DayOfWeek day) {
        return day.getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }
}