package es.ulpgc.is2.presencia.backend.application.port.out;

import es.ulpgc.is2.presencia.backend.domain.Person;

import java.util.Optional;

public interface PersonRepository {
    void save(Person person);
    Optional<Person> findById(String personId);
}
