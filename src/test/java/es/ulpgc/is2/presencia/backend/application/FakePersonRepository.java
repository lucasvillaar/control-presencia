package es.ulpgc.is2.presencia.backend.application;

import es.ulpgc.is2.presencia.backend.application.port.out.PersonRepository;
import es.ulpgc.is2.presencia.backend.domain.Person;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

class FakePersonRepository implements PersonRepository {
    private final Map<String, Person> people = new HashMap<>();

    @Override
    public void save(Person person) {
        people.put(person.id(), person);
    }

    @Override
    public Optional<Person> findById(String personId) {
        return Optional.ofNullable(people.get(personId));
    }

    @Override
    public List<Person> findAll() {
        return people.values().stream().sorted(Comparator.comparing(Person::name)).toList();
    }
}
