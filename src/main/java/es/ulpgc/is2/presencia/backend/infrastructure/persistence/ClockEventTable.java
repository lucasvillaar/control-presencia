package es.ulpgc.is2.presencia.backend.infrastructure.persistence;

import es.ulpgc.is2.presencia.backend.domain.ClockEvent;
import es.ulpgc.is2.presencia.backend.domain.ClockOrigin;
import es.ulpgc.is2.presencia.backend.domain.ClockType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Translates events to rows. They are only inserted: a recorded one is never updated or deleted. */
final class ClockEventTable {
    /** Always writes the seconds, so that the alphabetical order is also the chronological one. */
    static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final String INSERT =
            "INSERT INTO clock_event (id, person_id, timestamp, type, origin) VALUES (?, ?, ?, ?, ?)";

    private ClockEventTable() {
    }

    static void insert(Connection connection, ClockEvent event) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT)) {
            statement.setString(1, event.id());
            statement.setString(2, event.personId());
            statement.setString(3, TIMESTAMP.format(event.timestamp()));
            statement.setString(4, event.type().name());
            statement.setString(5, event.origin().name());
            statement.executeUpdate();
        }
    }

    static ClockEvent toClockEvent(ResultSet row) throws SQLException {
        return new ClockEvent(
                row.getString("id"),
                row.getString("person_id"),
                LocalDateTime.parse(row.getString("timestamp"), TIMESTAMP),
                ClockType.valueOf(row.getString("type")),
                ClockOrigin.valueOf(row.getString("origin"))
        );
    }
}
