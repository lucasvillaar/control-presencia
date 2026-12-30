package es.ulpgc.is2.presencia.backend.application.port.in;

import es.ulpgc.is2.presencia.backend.application.dto.PersonDto;

import java.util.List;

public interface PersonQueryUseCase {
    List<PersonDto> listPeople();
}
