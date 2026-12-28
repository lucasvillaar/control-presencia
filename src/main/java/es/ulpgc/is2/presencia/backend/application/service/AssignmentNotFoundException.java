package es.ulpgc.is2.presencia.backend.application.service;

import es.ulpgc.is2.presencia.backend.domain.DomainException;

public class AssignmentNotFoundException extends DomainException {
    public AssignmentNotFoundException(String assignmentId) {
        super("Assignment not found: " + assignmentId);
    }
}
