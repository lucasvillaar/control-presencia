package es.ulpgc.is2.presencia.backend.domain;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Hospital schedule: a cycle of shifts, one per day, that repeats regardless of
 * the day of the week. The reference date is a day on which the cycle begins.
 */
public record RotatingShiftSchedule(String id, String name, LocalDate referenceDate, List<Shift> cycle) implements Schedule {

    public RotatingShiftSchedule {
        id = RequiredText.of(id, "Schedule id");
        name = RequiredText.of(name, "Schedule name");
        if (referenceDate == null) {
            throw new DomainException("Rotation reference date is required");
        }
        if (cycle == null || cycle.stream().allMatch(Shift::isDayOff)) {
            throw new DomainException("A rotation needs at least one working shift");
        }
        cycle = List.copyOf(cycle);
        requireNoOverlaps(cycle);
    }

    @Override
    public boolean observesHolidays() {
        return false;
    }

    @Override
    public List<TimeSlot> slotsOn(LocalDate date) {
        return shiftOn(date).slots();
    }

    public Shift shiftOn(LocalDate date) {
        long daysSinceReference = ChronoUnit.DAYS.between(referenceDate, date);
        return cycle.get(Math.floorMod(daysSinceReference, cycle.size()));
    }

    private static void requireNoOverlaps(List<Shift> cycle) {
        for (int i = 0; i < cycle.size(); i++) {
            Shift next = cycle.get((i + 1) % cycle.size());
            if (cycle.get(i).overlapsNextDay(next)) {
                throw new DomainException("Shift " + cycle.get(i).name() + " overlaps the shift of the next day");
            }
        }
    }
}
