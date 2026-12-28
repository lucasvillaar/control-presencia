package es.ulpgc.is2.presencia.backend.infrastructure.persistence;

import es.ulpgc.is2.presencia.backend.application.port.out.ScheduleAssignmentRepository;
import es.ulpgc.is2.presencia.backend.domain.Assignee;
import es.ulpgc.is2.presencia.backend.domain.Period;
import es.ulpgc.is2.presencia.backend.domain.ScheduleAssignment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class SqliteScheduleAssignmentRepository implements ScheduleAssignmentRepository {
    private static final String INSERT = """
            INSERT INTO schedule_assignment (id, schedule_id, person_id, team, start_date, end_date)
            VALUES (?, ?, ?, ?, ?, ?)""";
    private static final String SELECT_ALL = """
            SELECT id, schedule_id, person_id, team, start_date, end_date
            FROM schedule_assignment ORDER BY start_date, rowid""";

    private final SqliteDatabase database;

    public SqliteScheduleAssignmentRepository(SqliteDatabase database) {
        this.database = Objects.requireNonNull(database, "Database cannot be null");
    }

    @Override
    public void save(ScheduleAssignment assignment) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(INSERT)) {
            statement.setString(1, assignment.id());
            statement.setString(2, assignment.scheduleId());
            switch (assignment.assignee()) {
                case Assignee.Individual individual -> statement.setString(3, individual.personId());
                case Assignee.Team team -> statement.setString(4, team.name());
            }
            statement.setString(5, assignment.period().start().toString());
            LocalDate end = assignment.period().end();
            statement.setString(6, end != null ? end.toString() : null);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to save assignment " + assignment.id(), e);
        }
    }

    @Override
    public List<ScheduleAssignment> findAll() {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL);
             ResultSet rows = statement.executeQuery()) {
            List<ScheduleAssignment> assignments = new ArrayList<>();
            while (rows.next()) {
                assignments.add(toAssignment(rows));
            }
            return List.copyOf(assignments);
        } catch (SQLException e) {
            throw new PersistenceException("Failed to read the schedule assignments", e);
        }
    }

    private static ScheduleAssignment toAssignment(ResultSet row) throws SQLException {
        return new ScheduleAssignment(
                row.getString("id"), row.getString("schedule_id"), toAssignee(row), toPeriod(row));
    }

    private static Assignee toAssignee(ResultSet row) throws SQLException {
        String personId = row.getString("person_id");
        return personId != null ? new Assignee.Individual(personId) : new Assignee.Team(row.getString("team"));
    }

    private static Period toPeriod(ResultSet row) throws SQLException {
        String end = row.getString("end_date");
        return new Period(LocalDate.parse(row.getString("start_date")), end != null ? LocalDate.parse(end) : null);
    }
}
