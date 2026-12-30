package es.ulpgc.is2.presencia.backend.application.dto;

import es.ulpgc.is2.presencia.backend.domain.Person;

public record PersonDto(String id, String name, String team) {

    public static PersonDto fromDomain(Person person) {
        return new PersonDto(person.id(), person.name(), person.team());
    }
}
