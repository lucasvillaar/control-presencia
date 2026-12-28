package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WorkedTimeTest {
    private static final LocalDate FRIDAY = LocalDate.of(2026, 1, 9);

    @Test
    void addsUpTheSessionsOfASplitDay() {
        ClockLog log = log(FRIDAY.atTime(10, 0), FRIDAY.atTime(14, 0), FRIDAY.atTime(17, 0), FRIDAY.atTime(21, 30));

        assertEquals(2, log.sessions().size());
        assertEquals(Duration.ofMinutes(510), log.workedTimeIn(day(FRIDAY)));
    }

    @Test
    void assignsANightSessionToTheDayItStarts() {
        ClockLog log = log(FRIDAY.atTime(23, 0), FRIDAY.plusDays(1).atTime(7, 0));

        assertEquals(Duration.ofHours(8), log.workedTimeIn(day(FRIDAY)));
        assertEquals(Duration.ZERO, log.workedTimeIn(day(FRIDAY.plusDays(1))));
    }

    @Test
    void aPendingSessionAddsNoTime() {
        ClockLog log = log(FRIDAY.atTime(10, 0), FRIDAY.atTime(14, 0), FRIDAY.atTime(17, 0));

        assertEquals(WorkSession.pendingSince(FRIDAY.atTime(17, 0)), log.sessions().getLast());
        assertEquals(Duration.ofHours(4), log.workedTimeIn(day(FRIDAY)));
    }

    @Test
    void countsOnlyTheSessionsOfThePeriod() {
        LocalDate monday = FRIDAY.plusDays(3);
        ClockLog log = log(FRIDAY.atTime(8, 0), FRIDAY.atTime(15, 0), monday.atTime(8, 0), monday.atTime(14, 0));

        assertEquals(Duration.ofHours(7), log.workedTimeIn(day(FRIDAY)));
        assertEquals(Duration.ofHours(13), log.workedTimeIn(new Period(FRIDAY, monday)));
    }

    @Test
    void anEmptyLogHasNoWorkedTime() {
        assertEquals(List.of(), log().sessions());
        assertEquals(Duration.ZERO, log().workedTimeIn(day(FRIDAY)));
    }

    @Test
    void rejectsSessionsThatDoNotEndAfterTheyStart() {
        LocalDateTime eight = FRIDAY.atTime(8, 0);

        assertThrows(DomainException.class, () -> new WorkSession(eight, eight));
        assertThrows(DomainException.class, () -> new WorkSession(null, eight));
    }

    private static Period day(LocalDate date) {
        return new Period(date, date);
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
