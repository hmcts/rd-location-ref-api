package uk.gov.hmcts.reform.lrdapi.controllers.advice;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import uk.gov.hmcts.reform.lrdapi.config.JacksonMapperSupport;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorResponseJacksonTest {

    private final JsonMapper mapper = JacksonMapperSupport.createJsonMapper();

    @Test
    void roundTripsCamelCaseErrorBody() {
        ErrorResponse response = new ErrorResponse(
            401,
            "UNAUTHORIZED",
            "bad token",
            "Authentication Exception",
            "2026-01-01T00:00:00"
        );

        String json = mapper.writeValueAsString(response);
        ErrorResponse roundTrip = mapper.readValue(json, ErrorResponse.class);

        assertThat(json).contains("\"errorCode\":401");
        assertThat(json).contains("\"errorMessage\":\"bad token\"");
        assertThat(roundTrip.getErrorCode()).isEqualTo(401);
        assertThat(roundTrip.getStatus()).isEqualTo("UNAUTHORIZED");
        assertThat(roundTrip.getErrorMessage()).isEqualTo("bad token");
        assertThat(roundTrip.getErrorDescription()).isEqualTo("Authentication Exception");
    }
}
