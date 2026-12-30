package es.ulpgc.is2.presencia.backend.application.service;

import es.ulpgc.is2.presencia.backend.application.dto.PersonDto;
import es.ulpgc.is2.presencia.backend.application.port.in.PersonQueryUseCase;
import es.ulpgc.is2.presencia.backend.application.port.out.PersonRepository;

import java.util.List;
import java.util.Objects;

public class PersonService implements PersonQueryUseCase {
    private final PersonRepository personRepository;

    public PersonService(PersonRepository personRepository) {
        this.personRepository = Objects.requireNonNull(personRepository, "PersonRepository cannot be null");
    }

    @Override
    public List<PersonDto> listPeople() {
        return personRepository.findAll().stream().map(PersonDto::fromDomain).toList();
    }
}
