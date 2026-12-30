package es.ulpgc.is2.presencia.frontend.shared.application;

/** The backend rejected a request or could not be reached. The message explains why. */
public class BackendException extends RuntimeException {
    public BackendException(String message) {
        super(message);
    }

    public BackendException(String message, Throwable cause) {
        super(message, cause);
    }
}
