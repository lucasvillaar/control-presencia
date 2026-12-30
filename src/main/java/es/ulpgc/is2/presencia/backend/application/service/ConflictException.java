package es.ulpgc.is2.presencia.backend.application.service;

import es.ulpgc.is2.presencia.backend.domain.DomainException;

/** The request is valid but contradicts something that is already recorded. */
public class ConflictException extends DomainException {
    public ConflictException(String message) {
        super(message);
    }
}
