package es.ulpgc.is2.presencia.backend.domain;

import java.util.List;

/** One day of a rotation: either a named working slot or a day off. */
public record Shift(String name, List<TimeSlot> slots) {

    public Shift {
        name = RequiredText.of(name, "Shift name");
        if (slots == null || slots.size() > 1) {
            throw new DomainException("A shift has one slot, or none on a day off");
        }
        slots = List.copyOf(slots);
    }

    public static Shift working(String name, TimeSlot slot) {
        if (slot == null) {
            throw new DomainException("Shift slot is required");
        }
        return new Shift(name, List.of(slot));
    }

    public static Shift dayOff() {
        return new Shift("Libre", List.of());
    }

    public boolean isDayOff() {
        return slots.isEmpty();
    }

    boolean overlapsNextDay(Shift next) {
        return !isDayOff() && !next.isDayOff()
                && slots.getFirst().crossesMidnight()
                && slots.getFirst().end().isAfter(next.slots.getFirst().start());
    }
}
