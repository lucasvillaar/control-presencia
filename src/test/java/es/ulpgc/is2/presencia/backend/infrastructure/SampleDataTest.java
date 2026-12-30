package es.ulpgc.is2.presencia.backend.infrastructure;

import es.ulpgc.is2.presencia.backend.application.service.ScheduleFinder;
import es.ulpgc.is2.presencia.backend.domain.Holiday;
import es.ulpgc.is2.presencia.backend.domain.Person;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteDatabase;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteHolidayRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqlitePersonRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteScheduleAssignmentRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteScheduleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class SampleDataTest {
    private static final LocalDate FRIDAY = LocalDate.of(2026, 1, 9);

    @TempDir
    Path folder;

    private SqlitePersonRepository people;
    private SqliteScheduleRepository schedules;
    private SqliteHolidayRepository holidays;
    private ScheduleFinder finder;
    private SampleData sample;

    @BeforeEach
    void setUp() {
        SqliteDatabase database = new SqliteDatabase(folder.resolve("presencia.db"));
        people = new SqlitePersonRepository(database);
        schedules = new SqliteScheduleRepository(database);
        holidays = new SqliteHolidayRepository(database);
        SqliteScheduleAssignmentRepository assignments = new SqliteScheduleAssignmentRepository(database);
        finder = new ScheduleFinder(schedules, assignments, holidays);
        sample = new SampleData(people, schedules, assignments, holidays);
    }

    @Test
    void givesEveryPersonAScheduleFromTheFirstDay() {
        assertTrue(sample.loadIfEmpty(FRIDAY));

        assertEquals(7, people.findAll().size());
        assertEquals("Oficina", scheduleNameOf("P001"));
        assertEquals("Tienda", scheduleNameOf("P003"));
        assertEquals("Hospital", scheduleNameOf("P005"));
        assertEquals("Guardias", scheduleNameOf("P007"));
        for (Person person : people.findAll()) {
            assertFalse(finder.scheduleOf(person, FRIDAY).slotsOn(FRIDAY).isEmpty(), person.name());
        }
    }

    @Test
    void loadsTheSampleOnlyOnce() {
        sample.loadIfEmpty(FRIDAY);

        assertFalse(sample.loadIfEmpty(FRIDAY.plusDays(1)));
        assertEquals(7, people.findAll().size());
        assertEquals(4, schedules.findAll().size());
    }

    @Test
    void doesNotMixTheSampleWithExistingData() {
        holidays.save(new Holiday(FRIDAY, "Fiesta local"));

        assertFalse(sample.loadIfEmpty(FRIDAY));
        assertTrue(people.findAll().isEmpty());
        assertEquals(1, holidays.findAll().size());
    }

    private String scheduleNameOf(String personId) {
        return finder.scheduleOf(people.findById(personId).orElseThrow(), FRIDAY).name();
    }
}
