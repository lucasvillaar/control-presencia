package es.ulpgc.is2.presencia.backend.application.port.in;

import es.ulpgc.is2.presencia.backend.application.dto.AssignmentCancellationDto;
import es.ulpgc.is2.presencia.backend.application.dto.AssignmentDto;
import es.ulpgc.is2.presencia.backend.application.dto.AssignmentRequest;

import java.util.List;

public interface ScheduleAssignmentUseCase {
    AssignmentDto assign(AssignmentRequest request);
    AssignmentCancellationDto cancel(String assignmentId, String reason, String author);
    List<AssignmentDto> listAssignments();
    List<AssignmentCancellationDto> listCancellations();
}
