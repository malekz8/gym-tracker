package gymcli.repository;

import gymcli.db.Database;
import gymcli.model.LoggedSet;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class WorkoutLogRepository {
    private final Database database;
    private final Connection connection;

    public WorkoutLogRepository(Database database) {
        this.database = database;
        this.connection = database.connection();
    }

    public void saveSession(int templateId, LocalDate date, Map<Integer, List<LoggedSet>> setsByExerciseId)
            throws SQLException {
        database.inTransaction(() -> {
            int sessionId;
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO workout_sessions (template_id, performed_on) VALUES (?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                statement.setInt(1, templateId);
                statement.setString(2, date.toString());
                statement.executeUpdate();
                sessionId = Database.generatedId(statement);
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO set_logs (session_id, exercise_id, set_number, weight, reps) VALUES (?, ?, ?, ?, ?)")) {
                for (Map.Entry<Integer, List<LoggedSet>> entry : setsByExerciseId.entrySet()) {
                    for (LoggedSet set : entry.getValue()) {
                        statement.setInt(1, sessionId);
                        statement.setInt(2, entry.getKey());
                        statement.setInt(3, set.setNumber());
                        statement.setDouble(4, set.weight());
                        statement.setInt(5, set.reps());
                        statement.addBatch();
                    }
                }
                statement.executeBatch();
            }
            return sessionId;
        });
    }

    /** Sets from the most recent session that included this exercise, or an empty list if there is none. */
    public List<LoggedSet> findLastSessionSets(int exerciseId) throws SQLException {
        // Two sessions can share a date (e.g. you redo a workout the same day), so the session id
        // breaks the tie in favour of the one saved last.
        String sql = """
                SELECT set_number, weight, reps
                FROM set_logs
                WHERE exercise_id = ?
                  AND session_id = (
                      SELECT s.id
                      FROM workout_sessions s
                      JOIN set_logs l ON l.session_id = s.id
                      WHERE l.exercise_id = ?
                      ORDER BY s.performed_on DESC, s.id DESC
                      LIMIT 1)
                ORDER BY set_number""";
        List<LoggedSet> sets = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, exerciseId);
            statement.setInt(2, exerciseId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    sets.add(new LoggedSet(rows.getInt("set_number"), rows.getDouble("weight"), rows.getInt("reps")));
                }
            }
        }
        return sets;
    }
}