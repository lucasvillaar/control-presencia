package es.ulpgc.is2.presencia.backend.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Shop or restaurant schedule: several slots separated by breaks on every
 * working day. Only the last slot may cross midnight.
 */
public record SplitSchedule(String id, String name, Set<DayOfWeek> workingDays, List<TimeSlot> slots) implements Schedule {

    public SplitSchedule {
        id = RequiredText.of(id, "Schedule id");
        name = RequiredText.of(name, "Schedule name");
        if (workingDays == null || workingDays.isEmpty()) {
            throw new DomainException("At least one working day is required");
        }
        if (slots == null || slots.size() < 2) {
            throw new DomainException("A split schedule needs at least two slots");
        }
        workingDays = Set.copyOf(workingDays);
        slots = List.copyOf(slots);
        requireBreaksBetween(slots);
        requireRestBeforeNextDay(slots);
    }

    @Override
    public List<TimeSlot> slotsOn(LocalDate date) {
        return workingDays.contains(date.getDayOfWeek()) ? slots : List.of();
    }

    private static void requireBreaksBetween(List<TimeSlot> slots) {
        for (int i = 1; i < slots.size(); i++) {
            TimeSlot previous = slots.get(i - 1);
            if (previous.crossesMidnight() || !previous.end().isBefore(slots.get(i).start())) {
                throw new DomainException("Split slots must be in order and separated by a break");
            }
        }
    }

    private static void requireRestBeforeNextDay(List<TimeSlot> slots) {
        TimeSlot last = slots.getLast();
        if (last.crossesMidnight() && last.end().isAfter(slots.getFirst().start())) {
            throw new DomainException("The last slot cannot overlap the first slot of the next day");
        }
    }
}
