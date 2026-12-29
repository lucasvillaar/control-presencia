package es.ulpgc.is2.presencia.backend.application.dto;

import es.ulpgc.is2.presencia.backend.domain.Holiday;

public record HolidayDto(String date, String name) {

    public static HolidayDto fromDomain(Holiday holiday) {
        return new HolidayDto(holiday.date().toString(), holiday.name());
    }
}
