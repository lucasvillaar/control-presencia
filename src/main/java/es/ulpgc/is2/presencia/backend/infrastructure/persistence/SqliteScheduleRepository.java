package es.ulpgc.is2.presencia.backend.infrastructure.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.ulpgc.is2.presencia.backend.application.port.out.ScheduleRepository;
import es.ulpgc.is2.presencia.backend.domain.Schedule;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class SqliteScheduleRepository implements ScheduleRepository {
    private static final String INSERT = "INSERT INTO schedule (id, name, definition) VALUES (?, ?, ?)";
    private static final String SELECT_BY_ID = "SELECT id, name, definition FROM schedule WHERE id = ?";
    private static final String SELECT_ALL = "SELECT id, name, definition FROM schedule ORDER BY name, id";

    private final SqliteDatabase database;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public SqliteScheduleRepository(SqliteDatabase database) {
        this.database = Objects.requireNonNull(database, "Database cannot be null");
    }

    @Override
    public void save(Schedule schedule) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(INSERT)) {
            statement.setString(1, schedule.id());
            statement.setString(2, schedule.name());
            statement.setString(3, objectMapper.writeValueAsString(StoredSchedule.fromDomain(schedule)));
            statement.executeUpdate();
        } catch (SQLException | JsonProcessingException e) {
            throw new PersistenceException("Failed to save schedule " + schedule.id(), e);
        }
    }

    @Override
    public Optional<Schedule> findById(String scheduleId) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_ID)) {
            statement.setString(1, scheduleId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(toSchedule(rows)) : Optional.empty();
            }
        } catch (SQLException | JsonProcessingException e) {
            throw new PersistenceException("Failed to read schedule " + scheduleId, e);
        }
    }

    @Override
    public List<Schedule> findAll() {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL);
             ResultSet rows = statement.executeQuery()) {
            List<Schedule> schedules = new ArrayList<>();
            while (rows.next()) {
                schedules.add(toSchedule(rows));
            }
            return List.copyOf(schedules);
        } catch (SQLException | JsonProcessingException e) {
            throw new PersistenceException("Failed to read the schedules", e);
        }
    }

    private Schedule toSchedule(ResultSet row) throws SQLException, JsonProcessingException {
        return objectMapper.readValue(row.getString("definition"), StoredSchedule.class)
                .toDomain(row.getString("id"), row.getString("name"));
    }
}
