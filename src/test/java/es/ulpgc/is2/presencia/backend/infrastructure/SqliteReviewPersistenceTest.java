package es.ulpgc.is2.presencia.backend.infrastructure;

import es.ulpgc.is2.presencia.backend.domain.Holiday;
import es.ulpgc.is2.presencia.backend.domain.IncidentType;
import es.ulpgc.is2.presencia.backend.domain.Justification;
import es.ulpgc.is2.presencia.backend.domain.Person;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.PersistenceException;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteDatabase;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteHolidayRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteJustificationRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqlitePersonRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SqliteReviewPersistenceTest {
    private static final Holiday NEW_YEAR = new Holiday(LocalDate.of(2026, 1, 1), "Año Nuevo");
    private static final Holiday EPIPHANY = new Holiday(LocalDate.of(2026, 1, 6), "Reyes");
    private static final LocalDateTime SLOT = LocalDateTime.of(2026, 1, 9, 8, 0);

    @TempDir
    Path folder;

    private SqlitePersonRepository people;
    private SqliteHolidayRepository holidays;
    private SqliteJustificationRepository justifications;

    @BeforeEach
    void openDatabase() {
        SqliteDatabase database = new SqliteDatabase(folder.resolve("presencia.db"));
        people = new SqlitePersonRepository(database);
        holidays = new SqliteHolidayRepository(database);
        justifications = new SqliteJustificationRepository(database);
    }

    @Test
    void keepsTheHolidaysInOrderAfterARestart() {
        holidays.save(EPIPHANY);
        holidays.save(NEW_YEAR);

        openDatabase();

        assertEquals(List.of(NEW_YEAR, EPIPHANY), holidays.findAll());
    }

    @Test
    void rejectsASecondHolidayOnTheSameDate() {
        holidays.save(NEW_YEAR);

        assertThrows(PersistenceException.class, () -> holidays.save(new Holiday(NEW_YEAR.date(), "Otro")));
        assertEquals(List.of(NEW_YEAR), holidays.findAll());
    }

    @Test
    void keepsEveryJustificationOfTheSameIncidentAfterARestart() {
        Justification first = justification("J1", "P001", "Cita médica", SLOT.plusHours(2));
        Justification second = justification("J2", "P001", "Aporta justificante", SLOT.plusDays(1));
        people.save(new Person("P001", "Persona Uno", "Equipo A"));
        people.save(new Person("P002", "Persona Dos", "Equipo A"));
        justifications.save(second);
        justifications.save(first);
        justifications.save(justification("J3", "P002", "Avería", SLOT.plusHours(3)));

        openDatabase();

        assertEquals(List.of(first, second), justifications.findByPerson("P001"));
        assertTrue(justifications.findByPerson("P999").isEmpty());
    }

    @Test
    void rejectsAJustificationOfAPersonThatIsNotStored() {
        assertThrows(PersistenceException.class,
                () -> justifications.save(justification("J1", "P999", "Cita médica", SLOT)));
    }

    private static Justification justification(String id, String personId, String reason, LocalDateTime recordedAt) {
        return new Justification(id, personId, IncidentType.LATE_ARRIVAL, SLOT, reason, "Persona Responsable", recordedAt);
    }
}
