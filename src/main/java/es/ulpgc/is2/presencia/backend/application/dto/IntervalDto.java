package es.ulpgc.is2.presencia.backend.application.dto;

import es.ulpgc.is2.presencia.backend.domain.TimeSlot;
import es.ulpgc.is2.presencia.backend.domain.WorkSession;

import java.time.LocalDate;

/** A null end means the exit is pending. */
public record IntervalDto(String start, String end) {

    public static IntervalDto fromDomain(TimeSlot slot, LocalDate date) {
        return new IntervalDto(slot.startOn(date).toString(), slot.endOn(date).toString());
    }

    public static IntervalDto fromDomain(WorkSession session) {
        return new IntervalDto(session.start().toString(), session.isPending() ? null : session.end().toString());
    }
}
