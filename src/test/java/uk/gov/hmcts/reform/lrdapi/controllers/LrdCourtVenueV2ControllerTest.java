package uk.gov.hmcts.reform.lrdapi.controllers;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.InvalidRequestException;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueRequestParamV2;
import uk.gov.hmcts.reform.lrdapi.service.CourtVenueV2Service;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LrdCourtVenueV2ControllerTest {

    @InjectMocks
    private LrdCourtVenueV2Controller controller;

    @Mock
    private CourtVenueV2Service service;

    @Test
    void trimsSearchStringPreparesFiltersAndReturnsResults() {
        List<LrdCourtVenueV2Response> expected = List.of(LrdCourtVenueV2Response.builder()
            .mrdVenueId("MRD-123")
            .build());
        when(service.prepareTypeCodes("hearing", "Invalid use_mapping_codes. Expected comma-separated use type codes"))
            .thenReturn(List.of("HEARING"));
        when(service.prepareServiceCodes("aaa6", "Invalid service_codes. Expected comma-separated service codes"))
            .thenReturn(List.of("AAA6"));
        when(service.prepareAddressTypes("mailing",
            "Invalid search_address_types. Expected comma-separated address types"))
            .thenReturn(List.of("MAILING"));
        when(service.prepareNameTypes("site", "Invalid search_name_types. Expected comma-separated name types"))
            .thenReturn(List.of("SITE"));
        when(service.prepareLanguageCodes("cy",
            "Invalid search_language_codes. Expected comma-separated language codes"))
            .thenReturn(List.of("CY"));
        when(service.retrieveCourtVenuesBySearchStringV2(any())).thenReturn(expected);

        ResponseEntity<List<LrdCourtVenueV2Response>> response = controller.retrieveCourtVenuesBySearchStringV2(
            " ABC ", "site", "mailing", "cy", "aaa6", " Court ", "hearing"
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        ArgumentCaptor<CourtVenueRequestParamV2> requestCaptor =
            ArgumentCaptor.forClass(CourtVenueRequestParamV2.class);
        verify(service).retrieveCourtVenuesBySearchStringV2(requestCaptor.capture());
        CourtVenueRequestParamV2 request = requestCaptor.getValue();
        assertEquals("ABC", request.getSearchString());
        assertEquals(List.of("SITE"), request.getSearchNameTypes());
        assertEquals(List.of("MAILING"), request.getSearchAddressTypes());
        assertEquals(List.of("CY"), request.getSearchLanguageCodes());
        assertEquals(List.of("AAA6"), request.getServiceCodes());
        assertEquals("Court", request.getLocationType());
        assertEquals(List.of("HEARING"), request.getUseMappingCodes());
    }

    @Test
    void absentOptionalFiltersBecomeEmptyLists() {
        when(service.prepareTypeCodes(null, "Invalid use_mapping_codes. Expected comma-separated use type codes"))
            .thenReturn(List.of());
        when(service.prepareServiceCodes(null, "Invalid service_codes. Expected comma-separated service codes"))
            .thenReturn(List.of());
        when(service.prepareAddressTypes(null, "Invalid search_address_types. Expected comma-separated address types"))
            .thenReturn(List.of());
        when(service.prepareNameTypes(null, "Invalid search_name_types. Expected comma-separated name types"))
            .thenReturn(List.of());
        when(service.prepareLanguageCodes(null,
            "Invalid search_language_codes. Expected comma-separated language codes"))
            .thenReturn(List.of());

        controller.retrieveCourtVenuesBySearchStringV2("ABC", null, null, null, null, null, null);

        ArgumentCaptor<CourtVenueRequestParamV2> requestCaptor =
            ArgumentCaptor.forClass(CourtVenueRequestParamV2.class);
        verify(service).retrieveCourtVenuesBySearchStringV2(requestCaptor.capture());
        CourtVenueRequestParamV2 request = requestCaptor.getValue();
        assertEquals("ABC", request.getSearchString());
        assertEquals(List.of(), request.getSearchNameTypes());
        assertEquals(List.of(), request.getSearchAddressTypes());
        assertEquals(List.of(), request.getSearchLanguageCodes());
        assertEquals(List.of(), request.getServiceCodes());
        assertEquals(List.of(), request.getUseMappingCodes());
    }

    @Test
    void rejectsSearchStringShorterThanThreeCharacters() {
        assertThrows(InvalidRequestException.class, () ->
            controller.retrieveCourtVenuesBySearchStringV2("AB", null, null, null, null, null, null));

        verify(service, never()).retrieveCourtVenuesBySearchStringV2(any());
    }

    @Test
    void rejectsInvalidFilterAndDoesNotSearch() {
        when(service.prepareTypeCodes("HEARING$", "Invalid use_mapping_codes. Expected comma-separated use type codes"))
            .thenThrow(new InvalidRequestException("Invalid use_mapping_codes"));

        assertThrows(InvalidRequestException.class, () -> controller.retrieveCourtVenuesBySearchStringV2(
            "ABC", null, null, null, null, null, "HEARING$"));

        verify(service, never()).retrieveCourtVenuesBySearchStringV2(any());
    }

    @Test
    void rejectsInvalidLocationType() {
        assertThrows(InvalidRequestException.class, () -> controller.retrieveCourtVenuesBySearchStringV2(
            "ABC", null, null, null, null, "Court$", null));

        verify(service, never()).retrieveCourtVenuesBySearchStringV2(any());
    }
}
