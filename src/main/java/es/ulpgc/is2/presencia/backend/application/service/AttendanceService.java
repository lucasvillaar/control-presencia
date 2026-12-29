package es.ulpgc.is2.presencia.backend.application.service;

import es.ulpgc.is2.presencia.backend.application.dto.DailyAttendanceDto;
import es.ulpgc.is2.presencia.backend.application.dto.IncidentDto;
import es.ulpgc.is2.presencia.backend.application.dto.JustificationRequest;
import es.ulpgc.is2.presencia.backend.application.port.in.AttendanceQueryUseCase;
import es.ulpgc.is2.presencia.backend.application.port.in.IncidentJustificationUseCase;
import es.ulpgc.is2.presencia.backend.application.port.out.ClockEventRepository;
import es.ulpgc.is2.presencia.backend.application.port.out.JustificationRepository;
import es.ulpgc.is2.presencia.backend.application.port.out.PersonRepository;
import es.ulpgc.is2.presencia.backend.domain.AttendanceEvaluator;
import es.ulpgc.is2.presencia.backend.domain.DailyAttendance;
import es.ulpgc.is2.presencia.backend.domain.Incident;
import es.ulpgc.is2.presencia.backend.domain.Justification;
import es.ulpgc.is2.presencia.backend.domain.Person;
import es.ulpgc.is2.presencia.backend.domain.ReviewedIncident;
import es.ulpgc.is2.presencia.backend.domain.Schedule;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The attendance is calculated on every query and never stored, so it always
 * reflects the latest corrections, assignments and holidays.
 */
public class AttendanceService implements AttendanceQueryUseCase, IncidentJustificationUseCase {
    private final PersonRepository personRepository;
    private final ClockEventRepository clockEventRepository;
    private final JustificationRepository justificationRepository;
    private final ScheduleFinder scheduleFinder;
    private final AttendanceEvaluator evaluator;
    private final Clock clock;

    public AttendanceService(PersonRepository personRepository, ClockEventRepository clockEventRepository,
                             JustificationRepository justificationRepository, ScheduleFinder scheduleFinder,
                             AttendanceEvaluator evaluator, Clock clock) {
        this.personRepository = Objects.requireNonNull(personRepository, "PersonRepository cannot be null");
        this.clockEventRepository = Objects.requireNonNull(clockEventRepository, "ClockEventRepository cannot be null");
        this.justificationRepository = Objects.requireNonNull(justificationRepository, "JustificationRepository cannot be null");
        this.scheduleFinder = Objects.requireNonNull(scheduleFinder, "ScheduleFinder cannot be null");
        this.evaluator = Objects.requireNonNull(evaluator, "AttendanceEvaluator cannot be null");
        this.clock = Objects.requireNonNull(clock, "Clock cannot be null");
    }

    @Override
    public DailyAttendanceDto attendanceOn(String personId, LocalDate date) {
        Person person = findPersonOrThrow(personId);
        Schedule schedule = scheduleFinder.scheduleOf(person, date);
        DailyAttendance attendance = evaluate(person, schedule, date);
        List<Justification> justifications = justificationRepository.findByPerson(person.id());
        List<ReviewedIncident> incidents = attendance.incidents().stream()
                .map(incident -> ReviewedIncident.of(person.id(), incident, justifications))
                .toList();
        return DailyAttendanceDto.fromDomain(person, schedule, attendance, incidents);
    }

    @Override
    public IncidentDto justify(JustificationRequest request) {
        Person person = findPersonOrThrow(request.personId());
        Justification justification = new Justification(UUID.randomUUID().toString(), person.id(), request.type(),
                request.slotStart(), request.reason(), request.author(), LocalDateTime.now(clock));
        Incident incident = findIncidentOrThrow(person, justification);
        justificationRepository.save(justification);
        return IncidentDto.fromDomain(
                ReviewedIncident.of(person.id(), incident, justificationRepository.findByPerson(person.id())));
    }

    private DailyAttendance evaluate(Person person, Schedule schedule, LocalDate date) {
        return evaluator.evaluate(schedule, clockEventRepository.findLogOf(person.id()), date, LocalDateTime.now(clock));
    }

    /** The slot belongs to the day it starts, so its start tells which day to evaluate. */
    private Incident findIncidentOrThrow(Person person, Justification justification) {
        LocalDate date = justification.slotStart().toLocalDate();
        return evaluate(person, scheduleFinder.scheduleOf(person, date), date).incidents().stream()
                .filter(incident -> justification.explains(person.id(), incident))
                .findFirst()
                .orElseThrow(() -> new IncidentNotFoundException(justification.type(), justification.slotStart()));
    }

    private Person findPersonOrThrow(String personId) {
        return personRepository.findById(personId)
                .orElseThrow(() -> new PersonNotFoundException(personId));
    }
}
