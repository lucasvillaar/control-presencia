package es.ulpgc.is2.presencia.backend.domain;

import java.time.LocalDate;
import java.util.List;

/** Office schedule: the same single slot on every working day. */
public record ContinuousSchedule(String id, String name, WorkingDays workingDays, TimeSlot slot) implements Schedule {

    public ContinuousSchedule {
        id = RequiredText.of(id, "Schedule id");
        name = RequiredText.of(name, "Schedule name");
        if (workingDays == null) {
            throw new DomainException("Working days are required");
        }
        if (slot == null) {
            throw new DomainException("Schedule slot is required");
        }
    }

    @Override
    public boolean observesHolidays() {
        return true;
    }

    @Override
    public List<TimeSlot> slotsOn(LocalDate date) {
        return workingDays.includes(date) ? List.of(slot) : List.of();
    }
}
