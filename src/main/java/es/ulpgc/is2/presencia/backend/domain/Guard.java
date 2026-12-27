package es.ulpgc.is2.presencia.backend.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** A slot to be covered on a specific date. */
public record Guard(LocalDate date, TimeSlot slot) {

    public Guard {
        if (date == null || slot == null) {
            throw new DomainException("Guard date and slot are required");
        }
    }

    public LocalDateTime start() {
        return slot.startOn(date);
    }

    public LocalDateTime end() {
        return slot.endOn(date);
    }
}
