package uk.gov.hmcts.reform.lrdapi.controllers;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.InvalidRequestException;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.service.CourtVenueV2Service;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.EXCEPTION_MSG_SERVICE_CODE_SPCL_CHAR;

@ExtendWith(MockitoExtension.class)
class LrdCourtVenueV2ControllerTest {

    @InjectMocks
    LrdCourtVenueV2Controller lrdCourtVenueV2Controller;

    @Mock
    CourtVenueV2Service courtVenueServiceMock;

    @Test
    void testGetCourtVenuesByServiceCodeV2Returns200() {
        LrdCourtVenueV2Response courtVenueResponse = LrdCourtVenueV2Response.builder()
            .mrdVenueId("MRD-123456789")
            .serviceCode("BFA1")
            .build();

        when(courtVenueServiceMock.retrieveCourtVenuesByServiceCodeV2("BFA1"))
            .thenReturn(List.of(courtVenueResponse));

        ResponseEntity<List<LrdCourtVenueV2Response>> responseEntity =
            lrdCourtVenueV2Controller.retrieveCourtVenuesByServiceCodeV2(" BFA1 ");

        assertNotNull(responseEntity);
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertThat(responseEntity.getBody()).containsExactly(courtVenueResponse);
        verify(courtVenueServiceMock, times(1)).retrieveCourtVenuesByServiceCodeV2("BFA1");
    }

    @Test
    void testGetCourtVenuesByServiceCodeV2WithBlankServiceCodeThrows400() {
        assertInvalidRequestMessage(
            () -> lrdCourtVenueV2Controller.retrieveCourtVenuesByServiceCodeV2(""),
            "No service code provided"
        );
        verifyNoInteractions(courtVenueServiceMock);
    }

    @Test
    void testGetCourtVenuesByServiceCodeV2WithInvalidServiceCodeThrows400() {
        InvalidRequestException exception = assertThrows(
            InvalidRequestException.class,
            () -> lrdCourtVenueV2Controller.retrieveCourtVenuesByServiceCodeV2("@AB_C"),
            "Expected InvalidRequestException"
        );
        assertThat(exception.getMessage()).isEqualTo(EXCEPTION_MSG_SERVICE_CODE_SPCL_CHAR);
        verifyNoInteractions(courtVenueServiceMock);
    }

    @Test
    void testGetCourtVenuesByServiceCodeV2WithNullServiceCodeThrows400() {
        assertInvalidRequestMessage(
            () -> lrdCourtVenueV2Controller.retrieveCourtVenuesByServiceCodeV2(null),
            "No service code provided"
        );
        verifyNoInteractions(courtVenueServiceMock);
    }

    @Test
    void testGetCourtVenuesByServiceCodeV2WithWhitespaceServiceCodeThrows400() {
        assertInvalidRequestMessage(
            () -> lrdCourtVenueV2Controller.retrieveCourtVenuesByServiceCodeV2("  \t "),
            "No service code provided"
        );
        verifyNoInteractions(courtVenueServiceMock);
    }

    private void assertInvalidRequestMessage(Executable request, String expectedMessage) {
        InvalidRequestException exception = assertThrows(InvalidRequestException.class, request);
        assertThat(exception.getMessage()).isEqualTo(expectedMessage);
    }
}
