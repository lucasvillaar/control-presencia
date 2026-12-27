package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PeriodTest {
    private static final LocalDate START = LocalDate.of(2026, 1, 1);
    private static final LocalDate END = LocalDate.of(2026, 1, 31);

    @Test
    void includesBothEnds() {
        Period january = new Period(START, END);

        assertTrue(january.contains(START));
        assertTrue(january.contains(END));
        assertFalse(january.contains(START.minusDays(1)));
        assertFalse(january.contains(END.plusDays(1)));
    }

    @Test
    void mayHaveNoEnd() {
        Period open = Period.startingOn(START);

        assertTrue(open.contains(START.plusYears(10)));
        assertFalse(open.contains(START.minusDays(1)));
    }

    @Test
    void mayLastASingleDay() {
        assertTrue(new Period(START, START).contains(START));
    }

    @Test
    void rejectsInvalidDates() {
        assertThrows(DomainException.class, () -> new Period(null, END));
        assertThrows(DomainException.class, () -> new Period(END, START));
    }
}
