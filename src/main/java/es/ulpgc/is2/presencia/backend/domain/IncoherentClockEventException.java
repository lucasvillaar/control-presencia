package es.ulpgc.is2.presencia.backend.domain;

/** The event is well formed but contradicts what was recorded before. */
public class IncoherentClockEventException extends DomainException {
    public IncoherentClockEventException(String message) {
        super(message);
    }
}
