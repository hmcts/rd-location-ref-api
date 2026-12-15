package uk.gov.hmcts.reform.lrdapi.controllers;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.InvalidRequestException;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.service.CourtVenueV2Service;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class LrdCourtVenueV2ControllerTest {

    @InjectMocks
    LrdCourtVenueV2Controller lrdCourtVenueV2Controller;

    @Mock
    CourtVenueV2Service courtVenueV2ServiceMock;

    @Test
    void testGetCourtVenuesBySearchStringV2Returns200() {
        ResponseEntity<List<LrdCourtVenueV2Response>> responseEntity =
            lrdCourtVenueV2Controller.retrieveCourtVenuesBySearchStringV2(
                " ABC ",
                "SITE,COURT",
                "MAILING",
                "EN,CY",
                "AAA6",
                "Court",
                "HEARING"
            );

        assertNotNull(responseEntity);
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());

        verify(courtVenueV2ServiceMock, times(1)).retrieveCourtVenuesBySearchStringV2(
            "ABC",
            "MAILING",
            "EN,CY",
            "SITE,COURT",
            "AAA6",
            "Court",
            "HEARING"
        );
    }

    @Test
    void testGetCourtVenuesBySearchStringV2WithOnlySearchStringReturns200() {
        ResponseEntity<List<LrdCourtVenueV2Response>> responseEntity =
            lrdCourtVenueV2Controller.retrieveCourtVenuesBySearchStringV2(
                "ABC",
                null,
                null,
                null,
                null,
                null,
                null
            );

        assertNotNull(responseEntity);
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());

        verify(courtVenueV2ServiceMock, times(1)).retrieveCourtVenuesBySearchStringV2(
            "ABC",
            null,
            null,
            null,
            null,
            null,
            null
        );
    }

    @Test
    void testGetCourtVenuesBySearchStringV2WithInvalidSearchStringThrows400() {
        assertThrows(InvalidRequestException.class, () ->
            lrdCourtVenueV2Controller.retrieveCourtVenuesBySearchStringV2(
                "AB",
                null,
                null,
                null,
                null,
                null,
                null
            ));
        verify(courtVenueV2ServiceMock, never()).retrieveCourtVenuesBySearchStringV2(
            any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void testGetCourtVenuesBySearchStringV2WithInvalidServiceCodeThrows400() {
        assertThrows(InvalidRequestException.class, () ->
            lrdCourtVenueV2Controller.retrieveCourtVenuesBySearchStringV2(
                "ABC",
                null,
                null,
                null,
                "AB$",
                null,
                null
            ));
        verify(courtVenueV2ServiceMock, never()).retrieveCourtVenuesBySearchStringV2(
            any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void testGetCourtVenuesBySearchStringV2WithInvalidNameTypesThrows400() {
        assertThrows(InvalidRequestException.class, () ->
            lrdCourtVenueV2Controller.retrieveCourtVenuesBySearchStringV2(
                "ABC",
                "SITE$",
                null,
                null,
                null,
                null,
                null
            ));
        verify(courtVenueV2ServiceMock, never()).retrieveCourtVenuesBySearchStringV2(
            any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void testGetCourtVenuesBySearchStringV2WithInvalidAddressTypesThrows400() {
        assertThrows(InvalidRequestException.class, () ->
            lrdCourtVenueV2Controller.retrieveCourtVenuesBySearchStringV2(
                "ABC",
                null,
                "MAIL$ING",
                null,
                null,
                null,
                null
            ));
        verify(courtVenueV2ServiceMock, never()).retrieveCourtVenuesBySearchStringV2(
            any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void testGetCourtVenuesBySearchStringV2WithInvalidLanguageCodesThrows400() {
        assertThrows(InvalidRequestException.class, () ->
            lrdCourtVenueV2Controller.retrieveCourtVenuesBySearchStringV2(
                "ABC",
                null,
                null,
                "EN$",
                null,
                null,
                null
            ));
        verify(courtVenueV2ServiceMock, never()).retrieveCourtVenuesBySearchStringV2(
            any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void testGetCourtVenuesBySearchStringV2WithInvalidLocationTypeThrows400() {
        assertThrows(InvalidRequestException.class, () ->
            lrdCourtVenueV2Controller.retrieveCourtVenuesBySearchStringV2(
                "ABC",
                null,
                null,
                null,
                null,
                "Court$",
                null
            ));
        verify(courtVenueV2ServiceMock, never()).retrieveCourtVenuesBySearchStringV2(
            any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void testGetCourtVenuesBySearchStringV2WithInvalidUseMappingCodeThrows400() {
        assertThrows(InvalidRequestException.class, () ->
            lrdCourtVenueV2Controller.retrieveCourtVenuesBySearchStringV2(
                "ABC",
                null,
                null,
                null,
                null,
                null,
                "HEARING$"
            ));
        verify(courtVenueV2ServiceMock, never()).retrieveCourtVenuesBySearchStringV2(
            any(), any(), any(), any(), any(), any(), any());
    }
}
