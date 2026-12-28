package es.ulpgc.is2.presencia.backend.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class HolidayCalendar {
    private final List<Holiday> holidays;

    public HolidayCalendar(List<Holiday> holidays) {
        this.holidays = List.copyOf(holidays);
    }

    public Optional<Holiday> holidayOn(LocalDate date) {
        return holidays.stream().filter(holiday -> holiday.date().equals(date)).findFirst();
    }

    /** Returns the schedule with holidays as days off, if it observes them. */
    public Schedule applyTo(Schedule schedule) {
        return schedule.observesHolidays() ? new HolidayAwareSchedule(schedule, this) : schedule;
    }
}
