package es.ulpgc.is2.presencia.backend.application.service;

import es.ulpgc.is2.presencia.backend.domain.DomainException;

public class PersonNotFoundException extends DomainException {
    public PersonNotFoundException(String personId) {
        super("Person not found: " + personId);
    }
}
