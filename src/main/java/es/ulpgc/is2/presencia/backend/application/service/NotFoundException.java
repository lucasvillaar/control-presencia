package es.ulpgc.is2.presencia.backend.application.service;

import es.ulpgc.is2.presencia.backend.domain.DomainException;

/** The request refers to something that does not exist. */
public abstract class NotFoundException extends DomainException {
    protected NotFoundException(String message) {
        super(message);
    }
}
