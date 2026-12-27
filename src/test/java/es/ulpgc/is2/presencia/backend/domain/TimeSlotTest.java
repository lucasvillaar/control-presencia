package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class TimeSlotTest {
    private static final LocalDate LAST_DAY_OF_JANUARY = LocalDate.of(2026, 1, 31);

    @Test
    void officeSlotStaysWithinTheDay() {
        TimeSlot office = slot("08:00", "15:00");

        assertFalse(office.crossesMidnight());
        assertEquals(Duration.ofHours(7), office.duration());
        assertEquals(LocalDateTime.of(2026, 1, 31, 8, 0), office.startOn(LAST_DAY_OF_JANUARY));
        assertEquals(LocalDateTime.of(2026, 1, 31, 15, 0), office.endOn(LAST_DAY_OF_JANUARY));
    }

    @Test
    void nightShiftEndsOnTheFollowingDay() {
        TimeSlot night = slot("22:00", "06:00");

        assertTrue(night.crossesMidnight());
        assertEquals(Duration.ofHours(8), night.duration());
        assertEquals(LocalDateTime.of(2026, 2, 1, 6, 0), night.endOn(LAST_DAY_OF_JANUARY));
    }

    @Test
    void slotEndingAtMidnightEndsOnTheFollowingDay() {
        TimeSlot evening = slot("16:00", "00:00");

        assertEquals(Duration.ofHours(8), evening.duration());
        assertEquals(LocalDateTime.of(2026, 2, 1, 0, 0), evening.endOn(LAST_DAY_OF_JANUARY));
    }

    @Test
    void equalTimesDescribeATwentyFourHourGuard() {
        TimeSlot guard = slot("08:00", "08:00");

        assertTrue(guard.crossesMidnight());
        assertEquals(Duration.ofHours(24), guard.duration());
        assertEquals(LocalDateTime.of(2026, 2, 1, 8, 0), guard.endOn(LAST_DAY_OF_JANUARY));
    }

    @Test
    void rejectsMissingTimes() {
        assertThrows(DomainException.class, () -> new TimeSlot(null, LocalTime.NOON));
        assertThrows(DomainException.class, () -> new TimeSlot(LocalTime.NOON, null));
    }

    private static TimeSlot slot(String start, String end) {
        return new TimeSlot(LocalTime.parse(start), LocalTime.parse(end));
    }
}
