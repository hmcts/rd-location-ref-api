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
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueRequestParam;
import uk.gov.hmcts.reform.lrdapi.service.CourtVenueV2Service;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LrdCourtVenueV2ControllerTest {

    @InjectMocks
    private LrdCourtVenueV2Controller controller;

    @Mock
    private CourtVenueV2Service courtVenueV2Service;

    @Test
    void retrievesV2ResponsesFromService() {
        LrdCourtVenueV2Response venue = LrdCourtVenueV2Response.builder()
            .mrdVenueId("MRD-123456789")
            .epimsId("123456789")
            .build();
        when(courtVenueV2Service.retrieveCourtVenueDetailsV2(
            eq("123456789"), isNull(), isNull(), isNull(), isNull(), isNull(), eq(false),
            any(CourtVenueRequestParam.class)
        )).thenReturn(List.of(venue));

        ResponseEntity<List<LrdCourtVenueV2Response>> response = retrieve(
            "123456789", null, null, null, null, null, null, null
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertThat(response.getBody()).containsExactly(venue);
    }

    @Test
    void passesTrimmedUseMappingCodesToService() {
        retrieve(null, "AAA1", null, null, null, null, " HEARING, CASE_MANAGEMENT, DISTRICT_REGISTRY ", null);

        ArgumentCaptor<CourtVenueRequestParam> requestParam = ArgumentCaptor.forClass(CourtVenueRequestParam.class);
        verify(courtVenueV2Service).retrieveCourtVenueDetailsV2(
            isNull(), isNull(), eq("AAA1"), isNull(), isNull(), isNull(), eq(false), requestParam.capture()
        );
        assertEquals("HEARING,CASE_MANAGEMENT,DISTRICT_REGISTRY", requestParam.getValue().getUseMappingCodes());
    }

    @Test
    void passesBuildingLocationIdToService() {
        retrieve(null, null, null, null, null, "MRD-BLD-385", null, null);

        verify(courtVenueV2Service).retrieveCourtVenueDetailsV2(
            isNull(), isNull(), isNull(), isNull(), isNull(), eq("MRD-BLD-385"), eq(false),
            any(CourtVenueRequestParam.class)
        );
    }

    @Test
    void rejectsMalformedUseMappingCodes() {
        InvalidRequestException exception = assertThrows(InvalidRequestException.class, () ->
            retrieve(null, null, null, null, null, null, "HEARING,,TEMPORARY", null));

        assertEquals("Invalid use_mapping_codes. Expected comma-separated use type codes", exception.getMessage());
        verifyNoInteractions(courtVenueV2Service);
    }

    @Test
    void rejectsMultiplePrimaryFilters() {
        assertThrows(InvalidRequestException.class, () ->
            retrieve("12345", null, "MRD-12345", null, null, null, null, null));
        verifyNoInteractions(courtVenueV2Service);
    }

    @Test
    void rejectsEpimsAndServiceCodeCombinedWithMrdVenueIds() {
        assertThrows(InvalidRequestException.class, () ->
            retrieve("12345", "AAA1", "MRD-12345,MRD-23456", null, null, null, null, null));
        verifyNoInteractions(courtVenueV2Service);
    }

    @Test
    void acceptsEpimsAndServiceCodeWithSecondaryFilters() {
        retrieve("12345", "AAA1", null, null, null, null, "HEARING", "CTSC");

        verify(courtVenueV2Service).retrieveCourtVenueDetailsV2(
            eq("12345"), isNull(), eq("AAA1"), isNull(), isNull(), isNull(), eq(true),
            any(CourtVenueRequestParam.class)
        );
    }

    @Test
    void rejectsInvalidMrdBuildingLocationId() {
        assertThrows(InvalidRequestException.class, () ->
            retrieve(null, null, null, null, null, "not-a-building-id", null, null));
        verifyNoInteractions(courtVenueV2Service);
    }

    private ResponseEntity<List<LrdCourtVenueV2Response>> retrieve(
        String epimsIds,
        String serviceCode,
        String mrdVenueIds,
        Integer regionId,
        Integer clusterId,
        String mrdBuildingLocationId,
        String useMappingCodes,
        String locationType
    ) {
        return controller.retrieveCourtVenues(
            epimsIds, serviceCode, mrdVenueIds, regionId, clusterId,
            mrdBuildingLocationId, useMappingCodes, locationType
        );
    }

}
