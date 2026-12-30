package es.ulpgc.is2.presencia.backend.infrastructure.persistence;

import es.ulpgc.is2.presencia.backend.application.port.out.PersonRepository;
import es.ulpgc.is2.presencia.backend.domain.Person;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class SqlitePersonRepository implements PersonRepository {
    private static final String UPSERT = """
            INSERT INTO person (id, name, team) VALUES (?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET name = excluded.name, team = excluded.team""";
    private static final String SELECT_BY_ID = "SELECT id, name, team FROM person WHERE id = ?";
    private static final String SELECT_ALL = "SELECT id, name, team FROM person ORDER BY name, id";

    private final SqliteDatabase database;

    public SqlitePersonRepository(SqliteDatabase database) {
        this.database = Objects.requireNonNull(database, "Database cannot be null");
    }

    @Override
    public void save(Person person) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(UPSERT)) {
            statement.setString(1, person.id());
            statement.setString(2, person.name());
            statement.setString(3, person.team());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to save person " + person.id(), e);
        }
    }

    @Override
    public Optional<Person> findById(String personId) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_ID)) {
            statement.setString(1, personId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(toPerson(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new PersistenceException("Failed to read person " + personId, e);
        }
    }

    @Override
    public List<Person> findAll() {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL);
             ResultSet rows = statement.executeQuery()) {
            List<Person> people = new ArrayList<>();
            while (rows.next()) {
                people.add(toPerson(rows));
            }
            return List.copyOf(people);
        } catch (SQLException e) {
            throw new PersistenceException("Failed to read the people", e);
        }
    }

    private static Person toPerson(ResultSet row) throws SQLException {
        return new Person(row.getString("id"), row.getString("name"), row.getString("team"));
    }
}
