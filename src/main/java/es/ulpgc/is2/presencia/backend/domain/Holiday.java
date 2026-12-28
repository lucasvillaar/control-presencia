package es.ulpgc.is2.presencia.backend.domain;

import java.time.LocalDate;

public record Holiday(LocalDate date, String name) {

    public Holiday {
        if (date == null) {
            throw new DomainException("Holiday date is required");
        }
        name = RequiredText.of(name, "Holiday name");
    }
}
