package es.ulpgc.is2.presencia.backend.infrastructure.persistence;

import es.ulpgc.is2.presencia.backend.application.port.out.ClockEventRepository;
import es.ulpgc.is2.presencia.backend.domain.ClockEvent;
import es.ulpgc.is2.presencia.backend.domain.ClockLog;
import es.ulpgc.is2.presencia.backend.domain.ClockOrigin;
import es.ulpgc.is2.presencia.backend.domain.ClockType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/** Events are only inserted: a recorded one is never updated or deleted. */
public class SqliteClockEventRepository implements ClockEventRepository {
    /** Always writes the seconds, so that the alphabetical order is also the chronological one. */
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final String INSERT =
            "INSERT INTO clock_event (id, person_id, timestamp, type, origin) VALUES (?, ?, ?, ?, ?)";
    private static final String SELECT_BY_PERSON = """
            SELECT id, person_id, timestamp, type, origin FROM clock_event
            WHERE person_id = ? ORDER BY timestamp""";

    private final SqliteDatabase database;

    public SqliteClockEventRepository(SqliteDatabase database) {
        this.database = Objects.requireNonNull(database, "Database cannot be null");
    }

    @Override
    public void save(ClockEvent event) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(INSERT)) {
            statement.setString(1, event.id());
            statement.setString(2, event.personId());
            statement.setString(3, TIMESTAMP.format(event.timestamp()));
            statement.setString(4, event.type().name());
            statement.setString(5, event.origin().name());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to save clock event " + event.id(), e);
        }
    }

    @Override
    public ClockLog findLogOf(String personId) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_PERSON)) {
            statement.setString(1, personId);
            try (ResultSet rows = statement.executeQuery()) {
                ClockLog log = ClockLog.emptyFor(personId);
                while (rows.next()) {
                    log = log.with(toClockEvent(rows));
                }
                return log;
            }
        } catch (SQLException e) {
            throw new PersistenceException("Failed to read the clock events of person " + personId, e);
        }
    }

    private static ClockEvent toClockEvent(ResultSet row) throws SQLException {
        return new ClockEvent(
                row.getString("id"),
                row.getString("person_id"),
                LocalDateTime.parse(row.getString("timestamp"), TIMESTAMP),
                ClockType.valueOf(row.getString("type")),
                ClockOrigin.valueOf(row.getString("origin"))
        );
    }
}
