package es.ulpgc.is2.presencia.backend.domain;

import java.time.LocalDate;
import java.util.List;

/** Decorates a schedule so that it expects nobody on holidays. */
record HolidayAwareSchedule(Schedule schedule, HolidayCalendar calendar) implements Schedule {

    @Override
    public String id() {
        return schedule.id();
    }

    @Override
    public String name() {
        return schedule.name();
    }

    @Override
    public List<TimeSlot> slotsOn(LocalDate date) {
        return calendar.holidayOn(date).isPresent() ? List.of() : schedule.slotsOn(date);
    }

    @Override
    public boolean observesHolidays() {
        return schedule.observesHolidays();
    }
}
