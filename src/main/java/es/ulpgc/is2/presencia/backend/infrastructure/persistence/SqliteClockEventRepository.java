package es.ulpgc.is2.presencia.backend.infrastructure.persistence;

import es.ulpgc.is2.presencia.backend.application.port.out.ClockEventRepository;
import es.ulpgc.is2.presencia.backend.domain.ClockEvent;
import es.ulpgc.is2.presencia.backend.domain.ClockLog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;

public class SqliteClockEventRepository implements ClockEventRepository {
    private static final String SELECT_IN_FORCE = """
            SELECT id, person_id, timestamp, type, origin FROM clock_event
            WHERE person_id = ?
              AND id NOT IN (SELECT event_id FROM corrected_event WHERE action = 'VOIDED')
            ORDER BY timestamp""";

    private final SqliteDatabase database;

    public SqliteClockEventRepository(SqliteDatabase database) {
        this.database = Objects.requireNonNull(database, "Database cannot be null");
    }

    @Override
    public void save(ClockEvent event) {
        try (Connection connection = database.connect()) {
            ClockEventTable.insert(connection, event);
        } catch (SQLException e) {
            throw new PersistenceException("Failed to save clock event " + event.id(), e);
        }
    }

    @Override
    public ClockLog findLogOf(String personId) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(SELECT_IN_FORCE)) {
            statement.setString(1, personId);
            try (ResultSet rows = statement.executeQuery()) {
                ClockLog log = ClockLog.emptyFor(personId);
                while (rows.next()) {
                    log = log.with(ClockEventTable.toClockEvent(rows));
                }
                return log;
            }
        } catch (SQLException e) {
            throw new PersistenceException("Failed to read the clock events of person " + personId, e);
        }
    }
}
