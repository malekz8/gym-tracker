package gymcli.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Owns the single SQLite connection and makes sure the tables exist.
 * One connection is enough because the CLI only ever does one thing at a time.
 */
public class Database implements AutoCloseable {

    // CREATE TABLE IF NOT EXISTS lets a fresh clone and an existing gym.db start up the same way,
    // with no separate setup step. templates.name is COLLATE NOCASE so "push day" and "Push Day"
    // can't exist side by side. performed_on is ISO yyyy-MM-dd text: SQLite has no date type,
    // and ISO strings sort in date order.
    private static final String[] SCHEMA = {
            """
            CREATE TABLE IF NOT EXISTS templates (
                id   INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE COLLATE NOCASE
            )""",
            """
            CREATE TABLE IF NOT EXISTS template_exercises (
                id               INTEGER PRIMARY KEY AUTOINCREMENT,
                template_id      INTEGER NOT NULL REFERENCES templates (id) ON DELETE CASCADE,
                name             TEXT    NOT NULL,
                target_sets      INTEGER NOT NULL,
                min_reps         INTEGER NOT NULL,
                max_reps         INTEGER NOT NULL,
                weight_increment REAL    NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS workout_sessions (
                id           INTEGER PRIMARY KEY AUTOINCREMENT,
                template_id  INTEGER NOT NULL REFERENCES templates (id) ON DELETE CASCADE,
                performed_on TEXT    NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS set_logs (
                id          INTEGER PRIMARY KEY AUTOINCREMENT,
                session_id  INTEGER NOT NULL REFERENCES workout_sessions (id) ON DELETE CASCADE,
                exercise_id INTEGER NOT NULL REFERENCES template_exercises (id) ON DELETE CASCADE,
                set_number  INTEGER NOT NULL,
                weight      REAL    NOT NULL,
                reps        INTEGER NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS schedule (
                day_of_week TEXT    PRIMARY KEY,
                template_id INTEGER NOT NULL REFERENCES templates (id) ON DELETE CASCADE
            )"""

    };

    private final Connection connection;

    private Database(Connection connection) {
        this.connection = connection;
    }

    public static Database open(String filePath) throws SQLException {
        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + filePath);
        Database database = new Database(connection);
        try {
            // SQLite leaves foreign keys off by default (per connection, for backwards compatibility),
            // which would make every ON DELETE CASCADE in the schema silently do nothing.
            database.execute("PRAGMA foreign_keys = ON");
            for (String statement : SCHEMA) {
                database.execute(statement);
            }
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
        return database;
    }

    public Connection connection() {
        return connection;
    }

    /** Runs one statement with positional parameters; covers all the single INSERT/UPDATE/DELETE cases. */
    public void execute(String sql, Object... parameters) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) {
                statement.setObject(i + 1, parameters[i]);
            }
            statement.execute();
        }
    }

    /**
     * Runs several statements as one unit: all of them are saved or none are.
     * Used where a half-finished save would leave orphan rows, e.g. a template without its exercises.
     */
    public <T> T inTransaction(SqlWork<T> work) throws SQLException {
        connection.setAutoCommit(false);
        try {
            T result = work.run();
            connection.commit();
            return result;
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    public static int generatedId(PreparedStatement insert) throws SQLException {
        try (ResultSet keys = insert.getGeneratedKeys()) {
            if (!keys.next()) {
                throw new SQLException("Insert did not return a generated id");
            }
            return keys.getInt(1);
        }
    }

    @Override
    public void close() throws SQLException {
        connection.close();
    }

    @FunctionalInterface
    public interface SqlWork<T> {
        T run() throws SQLException;
    }
}