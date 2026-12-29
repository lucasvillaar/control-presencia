package es.ulpgc.is2.presencia.backend.infrastructure.persistence;

import org.sqlite.SQLiteConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/** Opens connections to the database file and creates its tables the first time. */
public class SqliteDatabase {
    /** Always writes the seconds, so that the alphabetical order is also the chronological one. */
    static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final List<String> SCHEMA = List.of(
            """
            CREATE TABLE IF NOT EXISTS person (
                id   TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                team TEXT NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS clock_event (
                id        TEXT PRIMARY KEY,
                person_id TEXT NOT NULL REFERENCES person (id),
                timestamp TEXT NOT NULL,
                type      TEXT NOT NULL,
                origin    TEXT NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS clock_correction (
                id          TEXT PRIMARY KEY,
                person_id   TEXT NOT NULL REFERENCES person (id),
                reason      TEXT NOT NULL,
                author      TEXT NOT NULL,
                recorded_at TEXT NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS corrected_event (
                event_id      TEXT NOT NULL REFERENCES clock_event (id),
                action        TEXT NOT NULL,
                correction_id TEXT NOT NULL REFERENCES clock_correction (id),
                PRIMARY KEY (event_id, action)
            )""",
            """
            CREATE TABLE IF NOT EXISTS schedule (
                id         TEXT PRIMARY KEY,
                name       TEXT NOT NULL,
                definition TEXT NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS schedule_assignment (
                id          TEXT PRIMARY KEY,
                schedule_id TEXT NOT NULL REFERENCES schedule (id),
                person_id   TEXT REFERENCES person (id),
                team        TEXT,
                start_date  TEXT NOT NULL,
                end_date    TEXT,
                CHECK ((person_id IS NULL) <> (team IS NULL))
            )""",
            """
            CREATE TABLE IF NOT EXISTS assignment_cancellation (
                assignment_id TEXT PRIMARY KEY REFERENCES schedule_assignment (id),
                reason        TEXT NOT NULL,
                author        TEXT NOT NULL,
                recorded_at   TEXT NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS holiday (
                date TEXT PRIMARY KEY,
                name TEXT NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS justification (
                id            TEXT PRIMARY KEY,
                person_id     TEXT NOT NULL REFERENCES person (id),
                incident_type TEXT NOT NULL,
                slot_start    TEXT NOT NULL,
                reason        TEXT NOT NULL,
                author        TEXT NOT NULL,
                recorded_at   TEXT NOT NULL
            )""",
            "CREATE INDEX IF NOT EXISTS clock_event_by_person ON clock_event (person_id, timestamp)"
    );

    private final Path file;

    public SqliteDatabase(Path file) {
        this.file = Objects.requireNonNull(file, "Database file cannot be null");
        createParentFolder();
        createSchema();
    }

    /** SQLite only checks foreign keys on the connections that ask for it. */
    Connection connect() throws SQLException {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        return config.createConnection("jdbc:sqlite:" + file);
    }

    private void createParentFolder() {
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
        } catch (IOException e) {
            throw new PersistenceException("Failed to create the folder of the database: " + file, e);
        }
    }

    private void createSchema() {
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            for (String sentence : SCHEMA) {
                statement.execute(sentence);
            }
        } catch (SQLException e) {
            throw new PersistenceException("Failed to create the database schema: " + file, e);
        }
    }
}
