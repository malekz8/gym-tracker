package gymcli.model;

import java.time.DayOfWeek;

public record ScheduledWorkout(DayOfWeek day, int templateId, String templateName) {
}