package es.ulpgc.is2.presencia.backend.infrastructure.persistence;

import es.ulpgc.is2.presencia.backend.application.port.out.HolidayRepository;
import es.ulpgc.is2.presencia.backend.domain.Holiday;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class SqliteHolidayRepository implements HolidayRepository {
    private static final String INSERT = "INSERT INTO holiday (date, name) VALUES (?, ?)";
    private static final String SELECT_ALL = "SELECT date, name FROM holiday ORDER BY date";

    private final SqliteDatabase database;

    public SqliteHolidayRepository(SqliteDatabase database) {
        this.database = Objects.requireNonNull(database, "Database cannot be null");
    }

    @Override
    public void save(Holiday holiday) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(INSERT)) {
            statement.setString(1, holiday.date().toString());
            statement.setString(2, holiday.name());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to save the holiday on " + holiday.date(), e);
        }
    }

    @Override
    public List<Holiday> findAll() {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL);
             ResultSet rows = statement.executeQuery()) {
            List<Holiday> holidays = new ArrayList<>();
            while (rows.next()) {
                holidays.add(new Holiday(LocalDate.parse(rows.getString("date")), rows.getString("name")));
            }
            return List.copyOf(holidays);
        } catch (SQLException e) {
            throw new PersistenceException("Failed to read the holidays", e);
        }
    }
}
