package es.ulpgc.is2.presencia.backend.infrastructure;

import es.ulpgc.is2.presencia.backend.application.port.out.HolidayRepository;
import es.ulpgc.is2.presencia.backend.application.port.out.PersonRepository;
import es.ulpgc.is2.presencia.backend.application.port.out.ScheduleAssignmentRepository;
import es.ulpgc.is2.presencia.backend.application.port.out.ScheduleRepository;
import es.ulpgc.is2.presencia.backend.domain.Assignee;
import es.ulpgc.is2.presencia.backend.domain.ContinuousSchedule;
import es.ulpgc.is2.presencia.backend.domain.Guard;
import es.ulpgc.is2.presencia.backend.domain.GuardSchedule;
import es.ulpgc.is2.presencia.backend.domain.Holiday;
import es.ulpgc.is2.presencia.backend.domain.Period;
import es.ulpgc.is2.presencia.backend.domain.Person;
import es.ulpgc.is2.presencia.backend.domain.RotatingShiftSchedule;
import es.ulpgc.is2.presencia.backend.domain.Schedule;
import es.ulpgc.is2.presencia.backend.domain.ScheduleAssignment;
import es.ulpgc.is2.presencia.backend.domain.Shift;
import es.ulpgc.is2.presencia.backend.domain.SplitSchedule;
import es.ulpgc.is2.presencia.backend.domain.TimeSlot;
import es.ulpgc.is2.presencia.backend.domain.WorkingDays;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

/**
 * Fictitious people with one schedule of each type, so that the applications
 * can be tried from the first start. It contains no clock events.
 */
public class SampleData {
    private static final int GUARDS = 10;
    private static final int DAYS_BETWEEN_GUARDS = 3;

    private final PersonRepository people;
    private final ScheduleRepository schedules;
    private final ScheduleAssignmentRepository assignments;
    private final HolidayRepository holidays;

    public SampleData(PersonRepository people, ScheduleRepository schedules,
                      ScheduleAssignmentRepository assignments, HolidayRepository holidays) {
        this.people = Objects.requireNonNull(people, "PersonRepository cannot be null");
        this.schedules = Objects.requireNonNull(schedules, "ScheduleRepository cannot be null");
        this.assignments = Objects.requireNonNull(assignments, "ScheduleAssignmentRepository cannot be null");
        this.holidays = Objects.requireNonNull(holidays, "HolidayRepository cannot be null");
    }

    /** Existing data is never touched. Returns whether the sample was loaded. */
    public boolean loadIfEmpty(LocalDate today) {
        if (!isEmpty()) {
            return false;
        }
        samplePeople().forEach(people::save);
        sampleHolidays(today.getYear()).forEach(holidays::save);
        assign(office(), new Assignee.Team("Oficina"), today);
        assign(shop(), new Assignee.Team("Tienda"), today);
        assign(hospital(today), new Assignee.Team("Hospital"), today);
        assign(onCall(today), new Assignee.Individual("P007"), today);
        return true;
    }

    private boolean isEmpty() {
        return people.findAll().isEmpty() && schedules.findAll().isEmpty() && holidays.findAll().isEmpty();
    }

    private void assign(Schedule schedule, Assignee assignee, LocalDate start) {
        schedules.save(schedule);
        assignments.save(new ScheduleAssignment("A-" + schedule.id(), schedule.id(), assignee, Period.startingOn(start)));
    }

    /** Persona Siete belongs to the office but is on call, so the personal schedule prevails. */
    private static List<Person> samplePeople() {
        return List.of(
                new Person("P001", "Persona Uno", "Oficina"),
                new Person("P002", "Persona Dos", "Oficina"),
                new Person("P003", "Persona Tres", "Tienda"),
                new Person("P004", "Persona Cuatro", "Tienda"),
                new Person("P005", "Persona Cinco", "Hospital"),
                new Person("P006", "Persona Seis", "Hospital"),
                new Person("P007", "Persona Siete", "Oficina")
        );
    }

    private static List<Holiday> sampleHolidays(int year) {
        return IntStream.of(year, year + 1).boxed().flatMap(each -> List.of(
                new Holiday(LocalDate.of(each, 1, 1), "Año Nuevo"),
                new Holiday(LocalDate.of(each, 1, 6), "Epifanía del Señor"),
                new Holiday(LocalDate.of(each, 5, 1), "Fiesta del Trabajo"),
                new Holiday(LocalDate.of(each, 5, 30), "Día de Canarias"),
                new Holiday(LocalDate.of(each, 12, 25), "Navidad")
        ).stream()).toList();
    }

    private static Schedule office() {
        return new ContinuousSchedule("H-OFICINA", "Oficina",
                daysUntil(DayOfWeek.FRIDAY), slot(8, 15));
    }

    private static Schedule shop() {
        return new SplitSchedule("H-TIENDA", "Tienda",
                daysUntil(DayOfWeek.SATURDAY), List.of(slot(9, 13), slot(17, 20)));
    }

    private static Schedule hospital(LocalDate today) {
        return new RotatingShiftSchedule("H-HOSPITAL", "Hospital", today, List.of(
                Shift.working("Mañana", slot(7, 15)),
                Shift.working("Tarde", slot(15, 23)),
                Shift.working("Noche", slot(23, 7)),
                Shift.dayOff(),
                Shift.dayOff()));
    }

    private static Schedule onCall(LocalDate today) {
        return new GuardSchedule("H-GUARDIAS", "Guardias", IntStream.range(0, GUARDS)
                .mapToObj(i -> new Guard(today.plusDays((long) i * DAYS_BETWEEN_GUARDS), slot(20, 8)))
                .toList());
    }

    private static WorkingDays daysUntil(DayOfWeek last) {
        return new WorkingDays(EnumSet.range(DayOfWeek.MONDAY, last));
    }

    private static TimeSlot slot(int startHour, int endHour) {
        return new TimeSlot(LocalTime.of(startHour, 0), LocalTime.of(endHour, 0));
    }
}
