package es.ulpgc.is2.presencia.backend.infrastructure.persistence;

import es.ulpgc.is2.presencia.backend.application.port.out.ClockCorrectionRepository;
import es.ulpgc.is2.presencia.backend.domain.ClockCorrection;
import es.ulpgc.is2.presencia.backend.domain.ClockEvent;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class SqliteClockCorrectionRepository implements ClockCorrectionRepository {
    private static final String INSERT = """
            INSERT INTO clock_correction (id, person_id, reason, author, recorded_at)
            VALUES (?, ?, ?, ?, ?)""";
    private static final String INSERT_LINK =
            "INSERT INTO corrected_event (event_id, action, correction_id) VALUES (?, ?, ?)";
    private static final String SELECT_BY_PERSON = """
            SELECT id, person_id, reason, author, recorded_at FROM clock_correction
            WHERE person_id = ? ORDER BY recorded_at, rowid""";
    private static final String SELECT_EVENTS = """
            SELECT id, person_id, timestamp, type, origin
            FROM clock_event JOIN corrected_event ON event_id = id
            WHERE correction_id = ? AND action = ? ORDER BY timestamp""";

    private final SqliteDatabase database;

    public SqliteClockCorrectionRepository(SqliteDatabase database) {
        this.database = Objects.requireNonNull(database, "Database cannot be null");
    }

    /** Closing the connection without a commit discards everything. */
    @Override
    public void save(ClockCorrection correction) {
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            insert(connection, correction);
            for (ClockEvent event : correction.voided()) {
                insertLink(connection, event, Action.VOIDED, correction);
            }
            for (ClockEvent event : correction.added()) {
                ClockEventTable.insert(connection, event);
                insertLink(connection, event, Action.ADDED, correction);
            }
            connection.commit();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to save correction " + correction.id(), e);
        }
    }

    @Override
    public List<ClockCorrection> findByPerson(String personId) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_PERSON)) {
            statement.setString(1, personId);
            try (ResultSet rows = statement.executeQuery()) {
                List<ClockCorrection> corrections = new ArrayList<>();
                while (rows.next()) {
                    corrections.add(toCorrection(connection, rows));
                }
                return List.copyOf(corrections);
            }
        } catch (SQLException e) {
            throw new PersistenceException("Failed to read the corrections of person " + personId, e);
        }
    }

    private static void insert(Connection connection, ClockCorrection correction) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT)) {
            statement.setString(1, correction.id());
            statement.setString(2, correction.personId());
            statement.setString(3, correction.reason());
            statement.setString(4, correction.author());
            statement.setString(5, ClockEventTable.TIMESTAMP.format(correction.recordedAt()));
            statement.executeUpdate();
        }
    }

    private static void insertLink(Connection connection, ClockEvent event, Action action,
                                   ClockCorrection correction) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_LINK)) {
            statement.setString(1, event.id());
            statement.setString(2, action.name());
            statement.setString(3, correction.id());
            statement.executeUpdate();
        }
    }

    private static ClockCorrection toCorrection(Connection connection, ResultSet row) throws SQLException {
        String id = row.getString("id");
        return new ClockCorrection(
                id,
                row.getString("person_id"),
                eventsOf(connection, id, Action.VOIDED),
                eventsOf(connection, id, Action.ADDED),
                row.getString("reason"),
                row.getString("author"),
                LocalDateTime.parse(row.getString("recorded_at"), ClockEventTable.TIMESTAMP)
        );
    }

    private static List<ClockEvent> eventsOf(Connection connection, String correctionId, Action action) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SELECT_EVENTS)) {
            statement.setString(1, correctionId);
            statement.setString(2, action.name());
            try (ResultSet rows = statement.executeQuery()) {
                List<ClockEvent> events = new ArrayList<>();
                while (rows.next()) {
                    events.add(ClockEventTable.toClockEvent(rows));
                }
                return events;
            }
        }
    }

    private enum Action { VOIDED, ADDED }
}
