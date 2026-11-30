package gymcli.repository;

import gymcli.db.Database;
import gymcli.model.ScheduledWorkout;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

public class ScheduleRepository {
    private final Database database;

    public ScheduleRepository(Database database) {
        this.database = database;
    }

    public void assign(DayOfWeek day, int templateId) throws SQLException {
        // One template per day: assigning to a day that already has one replaces it.
        database.execute("""
                INSERT INTO schedule (day_of_week, template_id) VALUES (?, ?)
                ON CONFLICT (day_of_week) DO UPDATE SET template_id = excluded.template_id""",
                day.name(), templateId);
    }

    public void clear(DayOfWeek day) throws SQLException {
        database.execute("DELETE FROM schedule WHERE day_of_week = ?", day.name());
    }

    /**
     * Returned as an EnumMap so iterating goes Monday to Sunday. Sorting in SQL wouldn't work,
     * because days are stored as text and would come back alphabetically (FRIDAY first).
     */
    public Map<DayOfWeek, ScheduledWorkout> findWeek() throws SQLException {
        Map<DayOfWeek, ScheduledWorkout> week = new EnumMap<>(DayOfWeek.class);
        try (PreparedStatement statement = database.connection().prepareStatement("""
                SELECT s.day_of_week, s.template_id, t.name
                FROM schedule s
                JOIN templates t ON t.id = s.template_id""");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                DayOfWeek day = DayOfWeek.valueOf(rows.getString("day_of_week"));
                week.put(day, new ScheduledWorkout(day, rows.getInt("template_id"), rows.getString("name")));
            }
        }
        return week;
    }

    public Optional<ScheduledWorkout> findForDay(DayOfWeek day) throws SQLException {
        return Optional.ofNullable(findWeek().get(day));
    }
}