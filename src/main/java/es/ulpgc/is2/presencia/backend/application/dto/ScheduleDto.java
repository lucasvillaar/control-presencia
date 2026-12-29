package es.ulpgc.is2.presencia.backend.application.dto;

import es.ulpgc.is2.presencia.backend.domain.Schedule;

public record ScheduleDto(String id, String name, boolean observesHolidays) {

    public static ScheduleDto fromDomain(Schedule schedule) {
        return new ScheduleDto(schedule.id(), schedule.name(), schedule.observesHolidays());
    }
}
