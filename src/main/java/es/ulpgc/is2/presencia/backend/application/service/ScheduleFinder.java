package es.ulpgc.is2.presencia.backend.application.service;

import es.ulpgc.is2.presencia.backend.application.port.out.HolidayRepository;
import es.ulpgc.is2.presencia.backend.application.port.out.ScheduleAssignmentRepository;
import es.ulpgc.is2.presencia.backend.application.port.out.ScheduleRepository;
import es.ulpgc.is2.presencia.backend.domain.AssignmentResolver;
import es.ulpgc.is2.presencia.backend.domain.HolidayCalendar;
import es.ulpgc.is2.presencia.backend.domain.Person;
import es.ulpgc.is2.presencia.backend.domain.Schedule;

import java.time.LocalDate;
import java.util.Objects;

/** Finds the schedule that a person must follow on a date, with the holidays already applied. */
public class ScheduleFinder {
    private final ScheduleRepository scheduleRepository;
    private final ScheduleAssignmentRepository assignmentRepository;
    private final HolidayRepository holidayRepository;

    public ScheduleFinder(ScheduleRepository scheduleRepository, ScheduleAssignmentRepository assignmentRepository,
                          HolidayRepository holidayRepository) {
        this.scheduleRepository = Objects.requireNonNull(scheduleRepository, "ScheduleRepository cannot be null");
        this.assignmentRepository = Objects.requireNonNull(assignmentRepository, "ScheduleAssignmentRepository cannot be null");
        this.holidayRepository = Objects.requireNonNull(holidayRepository, "HolidayRepository cannot be null");
    }

    public Schedule scheduleOf(Person person, LocalDate date) {
        String scheduleId = new AssignmentResolver(assignmentRepository.findInForce())
                .resolve(person, date)
                .scheduleId();
        Schedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new ScheduleNotFoundException(scheduleId));
        return new HolidayCalendar(holidayRepository.findAll()).applyTo(schedule);
    }
}
