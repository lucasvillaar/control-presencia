package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class PersonTest {

    @Test
    void trimsItsData() {
        Person person = new Person(" P001 ", " Persona Uno ", " Oficina ");

        assertEquals(new Person("P001", "Persona Uno", "Oficina"), person);
    }

    @Test
    void knowsItsTeam() {
        Person person = new Person("P001", "Persona Uno", "Oficina");

        assertTrue(person.belongsTo("Oficina"));
        assertFalse(person.belongsTo("Hospital"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void rejectsMissingData(String missing) {
        assertThrows(DomainException.class, () -> new Person(missing, "Persona Uno", "Oficina"));
        assertThrows(DomainException.class, () -> new Person("P001", missing, "Oficina"));
        assertThrows(DomainException.class, () -> new Person("P001", "Persona Uno", missing));
    }
}
