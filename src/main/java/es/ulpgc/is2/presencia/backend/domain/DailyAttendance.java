package es.ulpgc.is2.presencia.backend.domain;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

public record DailyAttendance(LocalDate date, Duration expected, Duration worked, List<Incident> incidents) {

    public DailyAttendance {
        incidents = List.copyOf(incidents);
    }

    /** Positive when more time than expected was worked. */
    public Duration balance() {
        return worked.minus(expected);
    }
}
