package es.ulpgc.is2.presencia.backend.application;

import es.ulpgc.is2.presencia.backend.application.dto.AssignmentCancellationDto;
import es.ulpgc.is2.presencia.backend.application.dto.AssignmentDto;
import es.ulpgc.is2.presencia.backend.application.dto.AssignmentRequest;
import es.ulpgc.is2.presencia.backend.application.dto.NewSchedule;
import es.ulpgc.is2.presencia.backend.application.service.AssignmentNotFoundException;
import es.ulpgc.is2.presencia.backend.application.service.ConflictException;
import es.ulpgc.is2.presencia.backend.application.service.PersonNotFoundException;
import es.ulpgc.is2.presencia.backend.application.service.ScheduleNotFoundException;
import es.ulpgc.is2.presencia.backend.application.service.ScheduleService;
import es.ulpgc.is2.presencia.backend.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleServiceTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 1, 5);
    private static final TimeSlot MORNING = new TimeSlot(LocalTime.of(8, 0), LocalTime.of(15, 0));
    private static final TimeSlot EVENING = new TimeSlot(LocalTime.of(17, 0), LocalTime.of(20, 0));
    private static final WorkingDays MONDAYS = new WorkingDays(Set.of(DayOfWeek.MONDAY));
    private static final Assignee PERSON = new Assignee.Individual("P001");
    private static final Assignee TEAM = new Assignee.Team("Equipo A");

    private final FakePersonRepository people = new FakePersonRepository();
    private final FakeScheduleRepository schedules = new FakeScheduleRepository();
    private final FakeScheduleAssignmentRepository assignments = new FakeScheduleAssignmentRepository();
    private final AdjustableClock clock = new AdjustableClock(MONDAY.atTime(9, 0));
    private final ScheduleService service = new ScheduleService(schedules, assignments, people, clock);
    private String office;

    @BeforeEach
    void setUp() {
        people.save(new Person("P001", "Persona Uno", "Equipo A"));
        office = service.createSchedule(new NewSchedule.Continuous("Oficina", MONDAYS, MORNING)).id();
    }

    @Test
    void createsEveryTypeOfSchedule() {
        service.createSchedule(new NewSchedule.Split("Tienda", MONDAYS, List.of(MORNING, EVENING)));
        service.createSchedule(new NewSchedule.Rotating("Hospital", MONDAY, List.of(Shift.working("Tarde", EVENING), Shift.dayOff())));
        service.createSchedule(new NewSchedule.OnCall("Guardias", List.of(new Guard(MONDAY, EVENING))));

        assertEquals(List.of(ContinuousSchedule.class, SplitSchedule.class, RotatingShiftSchedule.class, GuardSchedule.class),
                schedules.findAll().stream().map(Object::getClass).toList());
        assertEquals(4, service.listSchedules().stream().map(schedule -> schedule.id()).distinct().count());
    }

    @Test
    void doesNotSaveAnInvalidSchedule() {
        assertThrows(DomainException.class,
                () -> service.createSchedule(new NewSchedule.Split("Tienda", MONDAYS, List.of(MORNING))));

        assertEquals(1, service.listSchedules().size());
    }

    @Test
    void assignsAScheduleToAPersonAndToATeam() {
        AssignmentDto personal = assign(PERSON);
        AssignmentDto ofTheTeam = assign(TEAM);

        assertEquals("P001", personal.personId());
        assertNull(personal.team());
        assertEquals("Equipo A", ofTheTeam.team());
        assertNull(ofTheTeam.personId());
        assertEquals(List.of(personal, ofTheTeam), service.listAssignments());
    }

    @Test
    void rejectsUnknownSchedulesAndPeople() {
        assertThrows(ScheduleNotFoundException.class,
                () -> service.assign(new AssignmentRequest("H9", PERSON, Period.startingOn(MONDAY))));
        assertThrows(PersonNotFoundException.class, () -> assign(new Assignee.Individual("P999")));
        assertTrue(service.listAssignments().isEmpty());
    }

    @Test
    void aWrongAssignmentCanBeReplacedOnceCancelled() {
        AssignmentDto wrong = assign(PERSON);
        assertThrows(ConflictException.class, () -> assign(PERSON));

        service.cancel(wrong.id(), "Horario equivocado", "Persona Responsable");
        AssignmentDto right = assign(PERSON);

        assertEquals(List.of(right), service.listAssignments());
        assertEquals(List.of(new AssignmentCancellationDto(
                        wrong, "Horario equivocado", "Persona Responsable", "2026-01-05T09:00")),
                service.listCancellations());
    }

    @Test
    void rejectsACancellationWithoutReasonOrRepeated() {
        AssignmentDto assignment = assign(PERSON);

        assertThrows(DomainException.class, () -> service.cancel(assignment.id(), " ", "Persona Responsable"));
        assertEquals(List.of(assignment), service.listAssignments());

        service.cancel(assignment.id(), "Error", "Persona Responsable");
        assertThrows(AssignmentNotFoundException.class,
                () -> service.cancel(assignment.id(), "Error", "Persona Responsable"));
    }

    @Test
    void savesASingleAssignmentWhenSeveralRequestsArriveAtOnce() {
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 50; i++) {
                executor.submit(() -> assign(PERSON));
            }
        }

        assertEquals(1, service.listAssignments().size());
    }

    private AssignmentDto assign(Assignee assignee) {
        return service.assign(new AssignmentRequest(office, assignee, Period.startingOn(MONDAY)));
    }
}
