package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RotatingShiftScheduleTest {
    private static final LocalDate START = LocalDate.of(2026, 1, 5);
    private static final Shift MORNING = shift("Mañana", "07:00", "15:00");
    private static final Shift EVENING = shift("Tarde", "15:00", "23:00");
    private static final Shift NIGHT = shift("Noche", "23:00", "07:00");
    private static final Shift OFF = Shift.dayOff();

    @Test
    void followsTheCycleDayByDay() {
        RotatingShiftSchedule hospital = rotation(MORNING, EVENING, NIGHT, OFF);

        assertEquals(MORNING, hospital.shiftOn(START));
        assertEquals(EVENING, hospital.shiftOn(START.plusDays(1)));
        assertEquals(NIGHT, hospital.shiftOn(START.plusDays(2)));
        assertEquals(OFF, hospital.shiftOn(START.plusDays(3)));
    }

    @Test
    void repeatsTheCycleRegardlessOfTheDayOfTheWeek() {
        RotatingShiftSchedule hospital = rotation(MORNING, EVENING, NIGHT, OFF);

        assertEquals(MORNING, hospital.shiftOn(START.plusDays(4)));
        assertEquals(NIGHT, hospital.shiftOn(START.plusDays(402)));
    }

    @Test
    void extendsTheCycleBeforeTheReferenceDate() {
        RotatingShiftSchedule hospital = rotation(MORNING, EVENING, NIGHT, OFF);

        assertEquals(OFF, hospital.shiftOn(START.minusDays(1)));
        assertEquals(MORNING, hospital.shiftOn(START.minusDays(4)));
    }

    @Test
    void exposesTheSlotsOfTheShiftAndNoneOnDaysOff() {
        Schedule hospital = rotation(NIGHT, OFF);

        assertEquals(NIGHT.slots(), hospital.slotsOn(START));
        assertTrue(hospital.slotsOn(START.plusDays(1)).isEmpty());
    }

    @Test
    void rejectsAShiftThatOverlapsTheNextDay() {
        Shift longNight = shift("Noche larga", "23:00", "08:00");

        assertThrows(DomainException.class, () -> rotation(longNight, MORNING));
        assertThrows(DomainException.class, () -> rotation(MORNING, longNight));
        assertDoesNotThrow(() -> rotation(NIGHT, MORNING));
        assertDoesNotThrow(() -> rotation(longNight, OFF, MORNING, OFF));
    }

    @Test
    void rejectsIncompleteData() {
        assertThrows(DomainException.class, RotatingShiftScheduleTest::rotation);
        assertThrows(DomainException.class, () -> rotation(OFF, OFF));
        assertThrows(DomainException.class, () -> new RotatingShiftSchedule("H3", "Hospital", START, null));
        assertThrows(DomainException.class, () -> new RotatingShiftSchedule("H3", "Hospital", null, List.of(MORNING)));
        assertThrows(DomainException.class, () -> Shift.working("Mañana", null));
        assertThrows(DomainException.class, () -> Shift.working(" ", new TimeSlot(LocalTime.NOON, LocalTime.MIDNIGHT)));
    }

    private static RotatingShiftSchedule rotation(Shift... cycle) {
        return new RotatingShiftSchedule("H3", "Hospital", START, List.of(cycle));
    }

    private static Shift shift(String name, String start, String end) {
        return Shift.working(name, new TimeSlot(LocalTime.parse(start), LocalTime.parse(end)));
    }
}
