package es.ulpgc.is2.presencia.backend.application.service;

public class AssignmentNotFoundException extends NotFoundException {
    public AssignmentNotFoundException(String assignmentId) {
        super("Assignment not found: " + assignmentId);
    }
}
