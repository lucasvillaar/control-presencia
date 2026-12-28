package es.ulpgc.is2.presencia.backend.domain;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/** On-call schedule: guards on specific dates that follow no weekly or cyclic pattern. */
public record GuardSchedule(String id, String name, List<Guard> guards) implements Schedule {

    public GuardSchedule {
        id = RequiredText.of(id, "Schedule id");
        name = RequiredText.of(name, "Schedule name");
        if (guards == null || guards.isEmpty()) {
            throw new DomainException("At least one guard is required");
        }
        guards = guards.stream().sorted(Comparator.comparing(Guard::start)).toList();
        requireNoOverlaps(guards);
    }

    @Override
    public boolean observesHolidays() {
        return false;
    }

    @Override
    public List<TimeSlot> slotsOn(LocalDate date) {
        return guards.stream()
                .filter(guard -> guard.date().equals(date))
                .map(Guard::slot)
                .toList();
    }

    private static void requireNoOverlaps(List<Guard> guards) {
        for (int i = 1; i < guards.size(); i++) {
            if (guards.get(i - 1).end().isAfter(guards.get(i).start())) {
                throw new DomainException("Guard on " + guards.get(i).date() + " overlaps the previous one");
            }
        }
    }
}
