package es.ulpgc.is2.presencia.backend.application;

import es.ulpgc.is2.presencia.backend.application.dto.CorrectionRequest;
import es.ulpgc.is2.presencia.backend.application.dto.DailyAttendanceDto;
import es.ulpgc.is2.presencia.backend.application.dto.IncidentDto;
import es.ulpgc.is2.presencia.backend.application.dto.IntervalDto;
import es.ulpgc.is2.presencia.backend.application.dto.JustificationRequest;
import es.ulpgc.is2.presencia.backend.application.service.AttendanceService;
import es.ulpgc.is2.presencia.backend.application.service.ClockingService;
import es.ulpgc.is2.presencia.backend.application.service.IncidentNotFoundException;
import es.ulpgc.is2.presencia.backend.application.service.PersonNotFoundException;
import es.ulpgc.is2.presencia.backend.application.service.ScheduleFinder;
import es.ulpgc.is2.presencia.backend.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AttendanceServiceTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 1, 5);
    private static final LocalDateTime EIGHT = MONDAY.atTime(8, 0);
    private static final WorkingDays WEEKDAYS = new WorkingDays(Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY));

    private final FakePersonRepository people = new FakePersonRepository();
    private final FakeClockStorage storage = new FakeClockStorage();
    private final FakeScheduleRepository schedules = new FakeScheduleRepository();
    private final FakeScheduleAssignmentRepository assignments = new FakeScheduleAssignmentRepository();
    private final FakeHolidayRepository holidays = new FakeHolidayRepository();
    private final AdjustableClock clock = new AdjustableClock(EIGHT);
    private final ClockingService clocking = new ClockingService(people, storage, storage, clock);
    private final AttendanceService service = new AttendanceService(people, storage, new FakeJustificationRepository(),
            new ScheduleFinder(schedules, assignments, holidays), new AttendanceEvaluator(Duration.ofMinutes(5)), clock);

    @BeforeEach
    void setUp() {
        people.save(new Person("P001", "Persona Uno", "Equipo A"));
        people.save(new Person("P002", "Persona Dos", "Equipo B"));
        schedules.save(new ContinuousSchedule("H1", "Oficina", WEEKDAYS, slot(8, 15)));
        schedules.save(new ContinuousSchedule("H2", "Tarde", WEEKDAYS, slot(16, 20)));
        assignments.save(new ScheduleAssignment("A1", "H1", new Assignee.Team("Equipo A"), Period.startingOn(MONDAY)));
    }

    @Test
    void explainsTheDayOfAPerson() {
        clockInAndOut(EIGHT.plusMinutes(20), EIGHT.plusHours(7));

        DailyAttendanceDto day = service.attendanceOn("P001", MONDAY);

        assertEquals("Persona Uno", day.personName());
        assertEquals("Oficina", day.schedule().name());
        assertEquals("LATE", day.status());
        assertEquals(List.of(new IntervalDto("2026-01-05T08:00", "2026-01-05T15:00")), day.slots());
        assertEquals(List.of(new IntervalDto("2026-01-05T08:20", "2026-01-05T15:00")), day.sessions());
        assertEquals(7 * 3600, day.expectedSeconds());
        assertEquals(-20 * 60, day.balanceSeconds());
        assertEquals("LATE_ARRIVAL", day.incidents().getFirst().type());
        assertFalse(day.incidents().getFirst().justified());
    }

    @Test
    void usesThePersonalAssignmentBeforeTheOneOfTheTeam() {
        assignments.save(new ScheduleAssignment("A2", "H2", new Assignee.Individual("P001"), Period.startingOn(MONDAY.plusDays(1))));

        assertEquals("Oficina", service.attendanceOn("P001", MONDAY).schedule().name());
        assertEquals("Tarde", service.attendanceOn("P001", MONDAY.plusDays(1)).schedule().name());
    }

    @Test
    void expectsNobodyOnAHoliday() {
        holidays.save(new Holiday(MONDAY, "Festivo local"));
        clock.moveTo(EIGHT.plusDays(1));

        DailyAttendanceDto day = service.attendanceOn("P001", MONDAY);

        assertEquals("DAY_OFF", day.status());
        assertTrue(day.slots().isEmpty());
        assertEquals("ABSENT", absentOnAWorkingDay().status());
    }

    @Test
    void aJustificationExplainsTheIncidentWithoutChangingTheDay() {
        clockInAndOut(EIGHT.plusMinutes(20), EIGHT.plusHours(7));
        DailyAttendanceDto before = service.attendanceOn("P001", MONDAY);

        service.justify(lateArrival("P001", EIGHT, "Cita médica"));
        IncidentDto incident = service.justify(lateArrival("P001", EIGHT, "Aporta justificante"));
        DailyAttendanceDto after = service.attendanceOn("P001", MONDAY);

        assertEquals(List.of("Cita médica", "Aporta justificante"),
                incident.justifications().stream().map(justification -> justification.reason()).toList());
        assertEquals(List.of(incident), after.incidents());
        assertTrue(incident.justified());
        assertEquals(before.status(), after.status());
        assertEquals(before.balanceSeconds(), after.balanceSeconds());
    }

    @Test
    void rejectsJustifyingAnIncidentThatDidNotHappen() {
        clockInAndOut(EIGHT, EIGHT.plusHours(7));

        assertThrows(IncidentNotFoundException.class, () -> service.justify(lateArrival("P001", EIGHT, "Cita médica")));
        assertThrows(DomainException.class, () -> service.justify(lateArrival("P001", null, "Cita médica")));
    }

    @Test
    void reflectsACorrectionWithoutRecalculatingAnythingByHand() {
        String wrongEntry = clockInAndOut(EIGHT.plusMinutes(20), EIGHT.plusHours(7));

        clocking.correct(new CorrectionRequest("P001", List.of(wrongEntry),
                List.of(new CorrectionRequest.NewEvent(ClockType.IN, EIGHT)), "Lector averiado", "Persona Responsable"));

        assertEquals("CLOCKED_OUT", service.attendanceOn("P001", MONDAY).status());
        assertEquals(0, service.attendanceOn("P001", MONDAY).balanceSeconds());
    }

    @Test
    void rejectsAnUnknownPersonOrOneWithoutSchedule() {
        assertThrows(PersonNotFoundException.class, () -> service.attendanceOn("P999", MONDAY));
        assertThrows(ScheduleNotAssignedException.class, () -> service.attendanceOn("P002", MONDAY));
    }

    private DailyAttendanceDto absentOnAWorkingDay() {
        clock.moveTo(EIGHT.plusDays(2));
        return service.attendanceOn("P001", MONDAY.plusDays(1));
    }

    private String clockInAndOut(LocalDateTime entry, LocalDateTime exit) {
        clock.moveTo(entry);
        String entryId = clocking.clockIn("P001").id();
        clock.moveTo(exit);
        clocking.clockOut("P001");
        return entryId;
    }

    private static JustificationRequest lateArrival(String personId, LocalDateTime slotStart, String reason) {
        return new JustificationRequest(personId, IncidentType.LATE_ARRIVAL, slotStart, reason, "Persona Responsable");
    }

    private static TimeSlot slot(int start, int end) {
        return new TimeSlot(LocalTime.of(start, 0), LocalTime.of(end, 0));
    }
}
