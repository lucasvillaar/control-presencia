package es.ulpgc.is2.presencia.backend.infrastructure.persistence;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import es.ulpgc.is2.presencia.backend.domain.ContinuousSchedule;
import es.ulpgc.is2.presencia.backend.domain.Guard;
import es.ulpgc.is2.presencia.backend.domain.GuardSchedule;
import es.ulpgc.is2.presencia.backend.domain.RotatingShiftSchedule;
import es.ulpgc.is2.presencia.backend.domain.Schedule;
import es.ulpgc.is2.presencia.backend.domain.Shift;
import es.ulpgc.is2.presencia.backend.domain.SplitSchedule;
import es.ulpgc.is2.presencia.backend.domain.TimeSlot;
import es.ulpgc.is2.presencia.backend.domain.WorkingDays;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

/**
 * JSON form of the rules of a schedule. Each type has its own shape, and this
 * keeps the domain free from annotations. Storing a new type only changes this file.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = StoredSchedule.Continuous.class, name = "CONTINUOUS"),
        @JsonSubTypes.Type(value = StoredSchedule.Split.class, name = "SPLIT"),
        @JsonSubTypes.Type(value = StoredSchedule.Rotating.class, name = "ROTATING"),
        @JsonSubTypes.Type(value = StoredSchedule.OnCall.class, name = "GUARD")
})
sealed interface StoredSchedule {

    Schedule toDomain(String id, String name);

    static StoredSchedule fromDomain(Schedule schedule) {
        return switch (schedule) {
            case ContinuousSchedule continuous -> new Continuous(
                    daysOf(continuous.workingDays()), StoredSlot.fromDomain(continuous.slot()));
            case SplitSchedule split -> new Split(
                    daysOf(split.workingDays()), StoredSlot.fromDomain(split.slots()));
            case RotatingShiftSchedule rotating -> new Rotating(
                    rotating.referenceDate().toString(),
                    rotating.cycle().stream().map(StoredShift::fromDomain).toList());
            case GuardSchedule onCall -> new OnCall(
                    onCall.guards().stream().map(StoredGuard::fromDomain).toList());
            default -> throw new IllegalArgumentException(
                    "Schedule type cannot be stored: " + schedule.getClass().getSimpleName());
        };
    }

    private static List<DayOfWeek> daysOf(WorkingDays workingDays) {
        return workingDays.days().stream().sorted().toList();
    }

    record Continuous(List<DayOfWeek> days, StoredSlot slot) implements StoredSchedule {
        @Override
        public Schedule toDomain(String id, String name) {
            return new ContinuousSchedule(id, name, new WorkingDays(Set.copyOf(days)), slot.toDomain());
        }
    }

    record Split(List<DayOfWeek> days, List<StoredSlot> slots) implements StoredSchedule {
        @Override
        public Schedule toDomain(String id, String name) {
            return new SplitSchedule(id, name, new WorkingDays(Set.copyOf(days)), StoredSlot.toDomain(slots));
        }
    }

    record Rotating(String referenceDate, List<StoredShift> cycle) implements StoredSchedule {
        @Override
        public Schedule toDomain(String id, String name) {
            return new RotatingShiftSchedule(id, name, LocalDate.parse(referenceDate),
                    cycle.stream().map(StoredShift::toDomain).toList());
        }
    }

    record OnCall(List<StoredGuard> guards) implements StoredSchedule {
        @Override
        public Schedule toDomain(String id, String name) {
            return new GuardSchedule(id, name, guards.stream().map(StoredGuard::toDomain).toList());
        }
    }

    record StoredSlot(String start, String end) {
        static StoredSlot fromDomain(TimeSlot slot) {
            return new StoredSlot(slot.start().toString(), slot.end().toString());
        }

        static List<StoredSlot> fromDomain(List<TimeSlot> slots) {
            return slots.stream().map(StoredSlot::fromDomain).toList();
        }

        static List<TimeSlot> toDomain(List<StoredSlot> slots) {
            return slots.stream().map(StoredSlot::toDomain).toList();
        }

        TimeSlot toDomain() {
            return new TimeSlot(LocalTime.parse(start), LocalTime.parse(end));
        }
    }

    record StoredShift(String name, List<StoredSlot> slots) {
        static StoredShift fromDomain(Shift shift) {
            return new StoredShift(shift.name(), StoredSlot.fromDomain(shift.slots()));
        }

        Shift toDomain() {
            return new Shift(name, StoredSlot.toDomain(slots));
        }
    }

    record StoredGuard(String date, StoredSlot slot) {
        static StoredGuard fromDomain(Guard guard) {
            return new StoredGuard(guard.date().toString(), StoredSlot.fromDomain(guard.slot()));
        }

        Guard toDomain() {
            return new Guard(LocalDate.parse(date), slot.toDomain());
        }
    }
}
