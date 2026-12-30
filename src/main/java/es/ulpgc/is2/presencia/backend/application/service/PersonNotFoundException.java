package es.ulpgc.is2.presencia.backend.application.service;

public class PersonNotFoundException extends NotFoundException {
    public PersonNotFoundException(String personId) {
        super("Person not found: " + personId);
    }
}
