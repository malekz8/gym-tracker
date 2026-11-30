package gymcli.repository;

import gymcli.db.Database;
import gymcli.model.Exercise;
import gymcli.model.WorkoutTemplate;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import java.util.Optional;

public class TemplateRepository {
    private final Database database;
    private final Connection connection;

    public TemplateRepository(Database database) {
        this.database = database;
        this.connection = database.connection();
    }

    public boolean nameExists(String name) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT 1 FROM templates WHERE name = ?")) {
            statement.setString(1, name);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    public int create(String name, List<Exercise> exercises) throws SQLException {
        return database.inTransaction(() -> {
            int templateId;
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO templates (name) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, name);
                statement.executeUpdate();
                templateId = Database.generatedId(statement);
            }
            for (Exercise exercise : exercises) {
                addExercise(templateId, exercise);
            }
            return templateId;
        });
    }

    public void addExercise(int templateId, Exercise exercise) throws SQLException {
        database.execute("""
                INSERT INTO template_exercises
                    (template_id, name, target_sets, min_reps, max_reps, weight_increment)
                VALUES (?, ?, ?, ?, ?, ?)""",
                templateId, exercise.name(), exercise.targetSets(),
                exercise.minReps(), exercise.maxReps(), exercise.weightIncrement());
    }

    public List<WorkoutTemplate> findAll() throws SQLException {
        List<WorkoutTemplate> result = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("SELECT id, name FROM templates ORDER BY name");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                int id = rows.getInt("id");
                result.add(new WorkoutTemplate(id, rows.getString("name"), findExercises(id)));
            }
        }
        return result;
    }

    private List<Exercise> findExercises(int templateId) throws SQLException {
        List<Exercise> exercises = new ArrayList<>();
        // Ordering by id keeps exercises in the order they were added, which is the order you do them in.
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, name, target_sets, min_reps, max_reps, weight_increment
                FROM template_exercises
                WHERE template_id = ?
                ORDER BY id""")) {
            statement.setInt(1, templateId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    exercises.add(new Exercise(
                            rows.getInt("id"),
                            rows.getString("name"),
                            rows.getInt("target_sets"),
                            rows.getInt("min_reps"),
                            rows.getInt("max_reps"),
                            rows.getDouble("weight_increment")));
                }
            }
        }
        return exercises;
    }

    public Optional<WorkoutTemplate> findById(int templateId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT name FROM templates WHERE id = ?")) {
            statement.setInt(1, templateId);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return Optional.empty();
                }
                return Optional.of(new WorkoutTemplate(templateId, rows.getString("name"), findExercises(templateId)));
            }
        }
    }

    public void rename(int templateId, String newName) throws SQLException {
        database.execute("UPDATE templates SET name = ? WHERE id = ?", newName, templateId);
    }

    public void updateExercise(int exerciseId, Exercise updated) throws SQLException {
        database.execute("""
                UPDATE template_exercises
                SET name = ?, target_sets = ?, min_reps = ?, max_reps = ?, weight_increment = ?
                WHERE id = ?""",
                updated.name(), updated.targetSets(), updated.minReps(),
                updated.maxReps(), updated.weightIncrement(), exerciseId);
    }

    public void removeExercise(int exerciseId) throws SQLException {
        database.execute("DELETE FROM template_exercises WHERE id = ?", exerciseId);
    }

    /** Also removes everything that belongs to the template, via ON DELETE CASCADE in the schema. */
    public void delete(int templateId) throws SQLException {
        database.execute("DELETE FROM templates WHERE id = ?", templateId);
    }
}