package es.ulpgc.is2.presencia.backend.infrastructure.persistence;

import es.ulpgc.is2.presencia.backend.application.port.out.JustificationRepository;
import es.ulpgc.is2.presencia.backend.domain.IncidentType;
import es.ulpgc.is2.presencia.backend.domain.Justification;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Incidents are calculated, not stored, so a justification points to one by its type and slot. */
public class SqliteJustificationRepository implements JustificationRepository {
    private static final String INSERT = """
            INSERT INTO justification (id, person_id, incident_type, slot_start, reason, author, recorded_at)
            VALUES (?, ?, ?, ?, ?, ?, ?)""";
    private static final String SELECT_BY_PERSON = """
            SELECT id, person_id, incident_type, slot_start, reason, author, recorded_at
            FROM justification WHERE person_id = ? ORDER BY recorded_at, rowid""";

    private final SqliteDatabase database;

    public SqliteJustificationRepository(SqliteDatabase database) {
        this.database = Objects.requireNonNull(database, "Database cannot be null");
    }

    @Override
    public void save(Justification justification) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(INSERT)) {
            statement.setString(1, justification.id());
            statement.setString(2, justification.personId());
            statement.setString(3, justification.type().name());
            statement.setString(4, SqliteDatabase.TIMESTAMP.format(justification.slotStart()));
            statement.setString(5, justification.reason());
            statement.setString(6, justification.author());
            statement.setString(7, SqliteDatabase.TIMESTAMP.format(justification.recordedAt()));
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to save justification " + justification.id(), e);
        }
    }

    @Override
    public List<Justification> findByPerson(String personId) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_PERSON)) {
            statement.setString(1, personId);
            try (ResultSet rows = statement.executeQuery()) {
                List<Justification> justifications = new ArrayList<>();
                while (rows.next()) {
                    justifications.add(toJustification(rows));
                }
                return List.copyOf(justifications);
            }
        } catch (SQLException e) {
            throw new PersistenceException("Failed to read the justifications of person " + personId, e);
        }
    }

    private static Justification toJustification(ResultSet row) throws SQLException {
        return new Justification(
                row.getString("id"),
                row.getString("person_id"),
                IncidentType.valueOf(row.getString("incident_type")),
                LocalDateTime.parse(row.getString("slot_start"), SqliteDatabase.TIMESTAMP),
                row.getString("reason"),
                row.getString("author"),
                LocalDateTime.parse(row.getString("recorded_at"), SqliteDatabase.TIMESTAMP)
        );
    }
}
