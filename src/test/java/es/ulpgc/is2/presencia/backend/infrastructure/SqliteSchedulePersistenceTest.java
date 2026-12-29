package es.ulpgc.is2.presencia.backend.infrastructure;

import es.ulpgc.is2.presencia.backend.domain.Assignee;
import es.ulpgc.is2.presencia.backend.domain.AssignmentCancellation;
import es.ulpgc.is2.presencia.backend.domain.ContinuousSchedule;
import es.ulpgc.is2.presencia.backend.domain.Guard;
import es.ulpgc.is2.presencia.backend.domain.GuardSchedule;
import es.ulpgc.is2.presencia.backend.domain.Period;
import es.ulpgc.is2.presencia.backend.domain.Person;
import es.ulpgc.is2.presencia.backend.domain.RotatingShiftSchedule;
import es.ulpgc.is2.presencia.backend.domain.Schedule;
import es.ulpgc.is2.presencia.backend.domain.ScheduleAssignment;
import es.ulpgc.is2.presencia.backend.domain.Shift;
import es.ulpgc.is2.presencia.backend.domain.SplitSchedule;
import es.ulpgc.is2.presencia.backend.domain.TimeSlot;
import es.ulpgc.is2.presencia.backend.domain.WorkingDays;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.PersistenceException;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteDatabase;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqlitePersonRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteScheduleAssignmentRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteScheduleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SqliteSchedulePersistenceTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 1, 5);
    private static final WorkingDays WEEKEND = new WorkingDays(Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY));
    private static final Schedule OFFICE = new ContinuousSchedule("H1", "Oficina", WEEKEND, slot("08:00", "15:00"));
    private static final Schedule SHOP = new SplitSchedule(
            "H2", "Tienda", WEEKEND, List.of(slot("09:00", "13:00"), slot("17:00", "00:30")));
    private static final Schedule HOSPITAL = new RotatingShiftSchedule("H3", "Hospital", MONDAY,
            List.of(Shift.working("Noche", slot("22:00", "06:00")), Shift.dayOff(), Shift.dayOff()));
    private static final Schedule ON_CALL = new GuardSchedule("H4", "Guardias",
            List.of(new Guard(MONDAY, slot("09:00", "09:00")), new Guard(MONDAY.plusDays(9), slot("20:00", "08:00"))));

    @TempDir
    Path folder;

    private SqlitePersonRepository people;
    private SqliteScheduleRepository schedules;
    private SqliteScheduleAssignmentRepository assignments;

    @BeforeEach
    void openDatabase() {
        SqliteDatabase database = new SqliteDatabase(folder.resolve("presencia.db"));
        people = new SqlitePersonRepository(database);
        schedules = new SqliteScheduleRepository(database);
        assignments = new SqliteScheduleAssignmentRepository(database);
    }

    @Test
    void keepsEveryTypeOfScheduleAfterARestart() {
        List.of(SHOP, OFFICE, HOSPITAL, ON_CALL).forEach(schedules::save);

        openDatabase();

        assertEquals(List.of(ON_CALL, HOSPITAL, OFFICE, SHOP), schedules.findAll());
        assertEquals(Optional.of(HOSPITAL), schedules.findById("H3"));
        assertTrue(schedules.findById("H9").isEmpty());
    }

    @Test
    void neverOverwritesASchedule() {
        schedules.save(OFFICE);

        assertThrows(PersistenceException.class,
                () -> schedules.save(new ContinuousSchedule("H1", "Otro", WEEKEND, slot("10:00", "12:00"))));
        assertEquals(List.of(OFFICE), schedules.findAll());
    }

    @Test
    void keepsPersonalAndTeamAssignmentsAfterARestart() {
        ScheduleAssignment personal = new ScheduleAssignment(
                "A1", "H1", new Assignee.Individual("P001"), new Period(MONDAY.plusDays(1), MONDAY.plusDays(30)));
        ScheduleAssignment ofTheTeam = new ScheduleAssignment(
                "A2", "H1", new Assignee.Team("Equipo A"), Period.startingOn(MONDAY));
        people.save(new Person("P001", "Persona Uno", "Equipo A"));
        schedules.save(OFFICE);
        assignments.save(personal);
        assignments.save(ofTheTeam);

        openDatabase();

        assertEquals(List.of(ofTheTeam, personal), assignments.findInForce());
    }

    @Test
    void rejectsAssignmentsToAScheduleOrPersonThatIsNotStored() {
        assertThrows(PersistenceException.class, () -> assignments.save(new ScheduleAssignment(
                "A1", "H9", new Assignee.Team("Equipo A"), Period.startingOn(MONDAY))));

        schedules.save(OFFICE);
        assertThrows(PersistenceException.class, () -> assignments.save(new ScheduleAssignment(
                "A2", "H1", new Assignee.Individual("P999"), Period.startingOn(MONDAY))));
        assertTrue(assignments.findInForce().isEmpty());
    }

    @Test
    void keepsACancelledAssignmentOnlyInItsCancellation() {
        ScheduleAssignment wrong = new ScheduleAssignment("A1", "H1", new Assignee.Team("Equipo A"), Period.startingOn(MONDAY));
        ScheduleAssignment right = new ScheduleAssignment("A2", "H1", new Assignee.Team("Equipo B"), Period.startingOn(MONDAY));
        AssignmentCancellation cancellation = new AssignmentCancellation(
                wrong, "Equipo equivocado", "Persona Responsable", MONDAY.atTime(9, 0));
        schedules.save(OFFICE);
        assignments.save(wrong);
        assignments.save(right);

        assignments.save(cancellation);
        openDatabase();

        assertEquals(List.of(right), assignments.findInForce());
        assertEquals(List.of(cancellation), assignments.findCancellations());
        assertThrows(PersistenceException.class, () -> assignments.save(cancellation));
    }

    private static TimeSlot slot(String start, String end) {
        return new TimeSlot(LocalTime.parse(start), LocalTime.parse(end));
    }
}
