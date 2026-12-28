package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;

import static es.ulpgc.is2.presencia.backend.domain.IncidentType.*;
import static org.junit.jupiter.api.Assertions.*;

class AttendanceEvaluatorTest {
    private static final LocalDate FRIDAY = LocalDate.of(2026, 1, 9);
    private static final LocalDate SATURDAY = FRIDAY.plusDays(1);
    private static final LocalDateTime LATER = FRIDAY.plusDays(5).atStartOfDay();
    private static final WorkingDays WEEKDAYS = new WorkingDays(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY));

    private static final Schedule OFFICE =
            new ContinuousSchedule("H1", "Oficina", WEEKDAYS, slot("08:00", "15:00"));
    private static final Schedule RESTAURANT =
            new SplitSchedule("H2", "Restaurante", WEEKDAYS, List.of(slot("10:00", "14:00"), slot("17:00", "21:00")));
    private static final Schedule NIGHTS =
            new RotatingShiftSchedule("H3", "Hospital", FRIDAY, List.of(Shift.working("Noche", slot("23:00", "07:00")), Shift.dayOff()));
    private static final Schedule GUARD =
            new GuardSchedule("H4", "Guardias", List.of(new Guard(SATURDAY, slot("08:00", "08:00"))));

    private final AttendanceEvaluator evaluator = new AttendanceEvaluator(Duration.ofMinutes(5));

    @Test
    void aCorrectOfficeDayHasNoIncidents() {
        DailyAttendance day = evaluate(OFFICE, LATER, at(FRIDAY, "07:58"), at(FRIDAY, "15:03"));

        assertEquals(List.of(), day.incidents());
        assertEquals(Duration.ofHours(7), day.expected());
        assertEquals(Duration.ofMinutes(5), day.balance());
    }

    @Test
    void toleratesSmallDeviationsButNotLargerOnes() {
        assertIncidents(evaluate(OFFICE, LATER, at(FRIDAY, "08:05"), at(FRIDAY, "14:55")));

        assertIncidents(evaluate(OFFICE, LATER, at(FRIDAY, "08:06"), at(FRIDAY, "14:54")),
                new Incident(LATE_ARRIVAL, at(FRIDAY, "08:00"), Duration.ofMinutes(6)),
                new Incident(EARLY_DEPARTURE, at(FRIDAY, "08:00"), Duration.ofMinutes(6)));
    }

    @Test
    void reportsAnAbsenceOnlyWhenTheSlotIsOver() {
        assertIncidents(evaluate(OFFICE, at(FRIDAY, "07:00")));
        assertIncidents(evaluate(OFFICE, at(FRIDAY, "09:00")),
                new Incident(LATE_ARRIVAL, at(FRIDAY, "08:00"), Duration.ofHours(1)));
        assertIncidents(evaluate(OFFICE, at(FRIDAY, "15:00")),
                new Incident(ABSENCE, at(FRIDAY, "08:00"), Duration.ofHours(7)));
    }

    @Test
    void reportsAPendingExitOnceTheSlotIsOver() {
        assertIncidents(evaluate(OFFICE, at(FRIDAY, "12:00"), at(FRIDAY, "08:00")));
        assertIncidents(evaluate(OFFICE, at(FRIDAY, "16:00"), at(FRIDAY, "08:00")),
                new Incident(PENDING_EXIT, at(FRIDAY, "08:00"), Duration.ofHours(1)));
    }

    @Test
    void aForgottenExitDoesNotCountAsPresenceOnTheNextDay() {
        LocalDate thursday = FRIDAY.minusDays(1);

        assertIncidents(evaluate(OFFICE, LATER, at(thursday, "08:00")),
                new Incident(ABSENCE, at(FRIDAY, "08:00"), Duration.ofHours(7)));
    }

    @Test
    void evaluatesEachSlotOfASplitDay() {
        assertIncidents(evaluate(RESTAURANT, LATER, at(FRIDAY, "10:20"), at(FRIDAY, "14:00")),
                new Incident(LATE_ARRIVAL, at(FRIDAY, "10:00"), Duration.ofMinutes(20)),
                new Incident(ABSENCE, at(FRIDAY, "17:00"), Duration.ofHours(4)));
    }

    @Test
    void reportsASinglePendingExitForASplitDay() {
        DailyAttendance day = evaluate(RESTAURANT, at(FRIDAY, "22:00"), at(FRIDAY, "10:00"));

        assertEquals(List.of(PENDING_EXIT), day.incidents().stream().map(Incident::type).toList());
    }

    @Test
    void evaluatesANightShiftAcrossMidnight() {
        assertIncidents(evaluate(NIGHTS, LATER, at(FRIDAY, "23:00"), at(SATURDAY, "06:00")),
                new Incident(EARLY_DEPARTURE, at(FRIDAY, "23:00"), Duration.ofHours(1)));
    }

    @Test
    void evaluatesAFullDayGuard() {
        ClockLog log = log(at(SATURDAY, "08:30"), at(SATURDAY.plusDays(1), "08:00"));

        assertIncidents(evaluator.evaluate(GUARD, log, SATURDAY, LATER),
                new Incident(LATE_ARRIVAL, at(SATURDAY, "08:00"), Duration.ofMinutes(30)));
    }

    @Test
    void aDayOffHasNoIncidentsAndItsWorkIsExtra() {
        ClockLog log = log(at(SATURDAY, "09:00"), at(SATURDAY, "11:00"));

        DailyAttendance day = evaluator.evaluate(OFFICE, log, SATURDAY, LATER);

        assertIncidents(day);
        assertEquals(Duration.ofHours(2), day.balance());
    }

    @Test
    void rejectsANegativeTolerance() {
        assertThrows(DomainException.class, () -> new AttendanceEvaluator(Duration.ofMinutes(-1)));
        assertThrows(DomainException.class, () -> new AttendanceEvaluator(null));
    }

    private DailyAttendance evaluate(Schedule schedule, LocalDateTime now, LocalDateTime... timestamps) {
        return evaluator.evaluate(schedule, log(timestamps), FRIDAY, now);
    }

    private static void assertIncidents(DailyAttendance day, Incident... expected) {
        assertEquals(List.of(expected), day.incidents());
    }

    private static LocalDateTime at(LocalDate date, String time) {
        return date.atTime(LocalTime.parse(time));
    }

    private static TimeSlot slot(String start, String end) {
        return new TimeSlot(LocalTime.parse(start), LocalTime.parse(end));
    }

    private static ClockLog log(LocalDateTime... timestamps) {
        ClockLog log = ClockLog.emptyFor("P001");
        for (int i = 0; i < timestamps.length; i++) {
            ClockType type = i % 2 == 0 ? ClockType.IN : ClockType.OUT;
            log = log.with(new ClockEvent("F" + i, "P001", timestamps[i], type, ClockOrigin.CLOCK_APP));
        }
        return log;
    }
}
