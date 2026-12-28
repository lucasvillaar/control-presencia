package es.ulpgc.is2.presencia.backend.infrastructure.persistence;

/** A storage failure, which is never the fault of whoever made the request. */
public class PersistenceException extends RuntimeException {
    public PersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
