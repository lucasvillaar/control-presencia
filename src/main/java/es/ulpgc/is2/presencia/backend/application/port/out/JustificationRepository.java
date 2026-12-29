package es.ulpgc.is2.presencia.backend.application.port.out;

import es.ulpgc.is2.presencia.backend.domain.Justification;

import java.util.List;

public interface JustificationRepository {
    /** Adds a justification, without replacing the previous ones. */
    void save(Justification justification);

    /** Returns every justification of the person, the oldest first. */
    List<Justification> findByPerson(String personId);
}
