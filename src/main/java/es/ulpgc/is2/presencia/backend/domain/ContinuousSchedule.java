package es.ulpgc.is2.presencia.backend.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/** Office schedule: the same single slot on every working day. */
public record ContinuousSchedule(String id, String name, Set<DayOfWeek> workingDays, TimeSlot slot) implements Schedule {

    public ContinuousSchedule {
        id = RequiredText.of(id, "Schedule id");
        name = RequiredText.of(name, "Schedule name");
        if (workingDays == null || workingDays.isEmpty()) {
            throw new DomainException("At least one working day is required");
        }
        if (slot == null) {
            throw new DomainException("Schedule slot is required");
        }
        workingDays = Set.copyOf(workingDays);
    }

    @Override
    public List<TimeSlot> slotsOn(LocalDate date) {
        return workingDays.contains(date.getDayOfWeek()) ? List.of(slot) : List.of();
    }
}
