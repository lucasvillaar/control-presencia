package es.ulpgc.is2.presencia.backend.infrastructure.web;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.Nulls;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import es.ulpgc.is2.presencia.backend.application.dto.NewSchedule;
import es.ulpgc.is2.presencia.backend.domain.DomainException;
import es.ulpgc.is2.presencia.backend.domain.WorkingDays;

import java.io.IOException;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;

/** Reads the JSON of the requests. The mix-ins keep Jackson out of the inner layers. */
final class RequestMapper {
    private static final ObjectMapper MAPPER = createMapper();

    private RequestMapper() {
    }

    /** A rule broken while creating a value is reported with its own message. */
    static <T> T read(byte[] body, Class<T> type) throws IOException {
        try {
            return MAPPER.readValue(body, type);
        } catch (JsonMappingException e) {
            if (e.getCause() instanceof DomainException brokenRule) {
                throw brokenRule;
            }
            throw e;
        }
    }

    private static ObjectMapper createMapper() {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        mapper.configOverride(List.class).setSetterInfo(JsonSetter.Value.forContentNulls(Nulls.FAIL));
        mapper.configOverride(Set.class).setSetterInfo(JsonSetter.Value.forContentNulls(Nulls.FAIL));
        mapper.addMixIn(NewSchedule.class, NewScheduleMixIn.class);
        mapper.addMixIn(WorkingDays.class, WorkingDaysMixIn.class);
        return mapper;
    }

    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
    @JsonSubTypes({
            @JsonSubTypes.Type(value = NewSchedule.Continuous.class, name = "CONTINUOUS"),
            @JsonSubTypes.Type(value = NewSchedule.Split.class, name = "SPLIT"),
            @JsonSubTypes.Type(value = NewSchedule.Rotating.class, name = "ROTATING"),
            @JsonSubTypes.Type(value = NewSchedule.OnCall.class, name = "GUARD")
    })
    private interface NewScheduleMixIn {
    }

    /** Working days are written as a plain list of days. */
    private abstract static class WorkingDaysMixIn {
        @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
        WorkingDaysMixIn(Set<DayOfWeek> days) {
        }
    }
}
