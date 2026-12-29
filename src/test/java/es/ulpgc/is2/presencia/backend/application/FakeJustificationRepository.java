package es.ulpgc.is2.presencia.backend.application;

import es.ulpgc.is2.presencia.backend.application.port.out.JustificationRepository;
import es.ulpgc.is2.presencia.backend.domain.Justification;

import java.util.ArrayList;
import java.util.List;

class FakeJustificationRepository implements JustificationRepository {
    private final List<Justification> justifications = new ArrayList<>();

    @Override
    public void save(Justification justification) {
        justifications.add(justification);
    }

    @Override
    public List<Justification> findByPerson(String personId) {
        return justifications.stream()
                .filter(justification -> justification.personId().equals(personId))
                .toList();
    }
}
