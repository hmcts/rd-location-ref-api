package uk.gov.hmcts.reform.lrdapi.controllers;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.InvalidRequestException;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueRequestParamV2;
import uk.gov.hmcts.reform.lrdapi.service.CourtVenueV2Service;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.INVALID_USE_MAPPING_CODES;

@ExtendWith(MockitoExtension.class)
class LrdCourtVenueV2ControllerTest {

    @InjectMocks
    private LrdCourtVenueV2Controller controller;

    @Mock
    private CourtVenueV2Service courtVenueV2Service;

    @Nested
    class TestRetrieveCourtVenues {

        @Captor
        ArgumentCaptor<CourtVenueRequestParamV2> requestParamsCaptor;

        @Test
        void retrieveCourtVenues_withoutFilters_returnsOkAndFiltersToOpenVenues() {
            when(courtVenueV2Service.retrieveCourtVenueDetails(any())).thenReturn(List.of());

            var response = controller.retrieveCourtVenues(
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
            );

            assertEquals(HttpStatus.OK, response.getStatusCode());
            assertThat(response.getBody()).isEmpty();
            verify(courtVenueV2Service).retrieveCourtVenueDetails(requestParamsCaptor.capture());
            assertTrue(requestParamsCaptor.getValue().isFilterOpenVenues());
        }

        @ParameterizedTest
        @CsvSource(
            value = {
                // ALL
                "mrdVenueIds,epimsIds,serviceCode,1,2,mrdBuildingLocationId",
                // MRD Venue IDs + 1
                "mrdVenueIds,epimsIds,null,null,null,null",
                "mrdVenueIds,null,serviceCode,null,null,null",
                "mrdVenueIds,null,null,1,null,null",
                "mrdVenueIds,null,null,null,2,null",
                "mrdVenueIds,null,null,null,null,mrdBuildingLocationId",
                // EPIMS IDs + 1 (NB: epimsIds + serviceCode permitted)
                "null,epimsIds,null,1,null,null",
                "null,epimsIds,null,null,2,null",
                "null,epimsIds,null,null,null,mrdBuildingLocationId",
                // ServiceCode + 1
                "null,null,serviceCode,1,null,null",
                "null,null,serviceCode,null,2,null",
                "null,null,serviceCode,null,null,mrdBuildingLocationId",
                // Region ID + 1
                "null,null,null,1,2,null",
                "null,null,null,1,null,mrdBuildingLocationId",
                // Cluster + 1
                "null,null,null,null,2,mrdBuildingLocationId",
            },
            nullValues = {"null"}
        )
        void retrieveCourtVenues_throwsError_forInvalidPrimarySearchParameterCombination(String mrdVenueIds,
                                                                                         String epimsIds,
                                                                                         String serviceCode,
                                                                                         Integer regionId,
                                                                                         Integer clusterId,
                                                                                         String mrdBuildingLocationId) {
            // WHEN / THEN
            assertThrows(InvalidRequestException.class, () -> controller.retrieveCourtVenues(
                mrdVenueIds,
                epimsIds,
                serviceCode,
                regionId,
                clusterId,
                mrdBuildingLocationId,
                // NB: any secondary search parameters will do
                null,
                null
            ));
        }

        @Test
        void retrieveCourtVenues_throwsError_forInvalidServiceCode() {
            // WHEN / THEN
            assertThrows(InvalidRequestException.class, () -> controller.retrieveCourtVenues(
                null,
                null,
                "not-a-service-code",
                null,
                null,
                null,
                null,
                null
            ));
        }

        @Test
        void retrieveCourtVenues_throwsError_forInvalidBuildingLocation() {
            // WHEN / THEN
            assertThrows(InvalidRequestException.class, () -> controller.retrieveCourtVenues(
                null,
                null,
                null,
                null,
                null,
                "not-a-building-id",
                null,
                null
            ));
        }

        @Test
        void retrieveCourtVenues_throwsError_forInvalidLocationType() {
            // WHEN / THEN
            assertThrows(InvalidRequestException.class, () -> controller.retrieveCourtVenues(
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                "=not-a-location-type="
            ));
        }

        @Test
        void retrieveCourtVenues_returnsOk_forMrdVenueId_checkOpenFilterFalse_checkSecondaryParams() {

            // GIVEN
            String mrdVenueIds = "mrdVenueIds";
            List<String> validatedMrdVenueIds = List.of("validatedMrdVenueIds");
            when(courtVenueV2Service.prepareMrdVenueIds(mrdVenueIds))
                .thenReturn(validatedMrdVenueIds);

            // secondary search params
            String useMappings = "useMappings";
            List<String> validatedUseMappings = List.of("validatedUseMappings");
            when(courtVenueV2Service.prepareTypeCodes(useMappings, INVALID_USE_MAPPING_CODES))
                .thenReturn(validatedUseMappings);

            String locationType = "locationType";

            // expected Response
            var venue = LrdCourtVenueV2Response.builder()
                .mrdVenueId(mrdVenueIds)
                .build();
            when(courtVenueV2Service.retrieveCourtVenueDetails(any()))
                .thenReturn(List.of(venue));

            // WHEN
            var response = controller.retrieveCourtVenues(
                mrdVenueIds,
                null,
                null,
                null,
                null,
                null,
                useMappings,
                locationType
            );

            // THEN
            assertEquals(HttpStatus.OK, response.getStatusCode());
            assertThat(response.getBody()).containsExactly(venue);

            // verify query params
            verify(courtVenueV2Service).retrieveCourtVenueDetails(requestParamsCaptor.capture());
            CourtVenueRequestParamV2 requestParams = requestParamsCaptor.getValue();
            assertNotNull(requestParams);
            assertEquals(validatedMrdVenueIds, requestParams.getMrdVenueIds());
            assertEquals(validatedUseMappings, requestParams.getUseMappingCodes());
            assertEquals(locationType, requestParams.getLocationType());
            // NB: MRD Venue ID search does not use open filter
            assertFalse(requestParams.isFilterOpenVenues());
        }

        @Test
        void retrieveCourtVenues_returnsOk_forEpimsSearch_checkOpenFilterFalse_checkSecondaryParams() {

            // GIVEN
            String epimsIds = "epimsIds";
            List<String> validatedEpimsIds = List.of("validatedEpimsIds");
            when(courtVenueV2Service.prepareEpimsIds(epimsIds, null))
                .thenReturn(validatedEpimsIds);

            // secondary search params
            String useMappings = "useMappings";
            List<String> validatedUseMappings = List.of("validatedUseMappings");
            when(courtVenueV2Service.prepareTypeCodes(useMappings, INVALID_USE_MAPPING_CODES))
                .thenReturn(validatedUseMappings);

            String locationType = "locationType";

            // expected Response
            var venue = LrdCourtVenueV2Response.builder()
                    .epimsId(epimsIds)
                    .build();
            when(courtVenueV2Service.retrieveCourtVenueDetails(any()))
                .thenReturn(List.of(venue));

            // WHEN
            var response = controller.retrieveCourtVenues(
                null,
                epimsIds,
                null,
                null,
                null,
                null,
                useMappings,
                locationType
            );

            // THEN
            assertEquals(HttpStatus.OK, response.getStatusCode());
            assertThat(response.getBody()).containsExactly(venue);

            // verify query params
            verify(courtVenueV2Service).retrieveCourtVenueDetails(requestParamsCaptor.capture());
            CourtVenueRequestParamV2 requestParams = requestParamsCaptor.getValue();
            assertNotNull(requestParams);
            assertEquals(validatedEpimsIds, requestParams.getEpimsIds());
            assertEquals(validatedUseMappings, requestParams.getUseMappingCodes());
            assertEquals(locationType, requestParams.getLocationType());
            // NB: EPIMS ID search does not use open filter
            assertFalse(requestParams.isFilterOpenVenues());
        }

        @Test
        void retrieveCourtVenues_returnsOk_forEpimsAndServiceCodeSearch_checkOpenFilterFalse_checkSecondaryParams() {

            // GIVEN
            String epimsIds = "epimsIds";
            String serviceCode = "serviceCode";
            List<String> validatedEpimsIds = List.of("validatedEpimsIds");
            when(courtVenueV2Service.prepareEpimsIds(epimsIds, serviceCode))
                .thenReturn(validatedEpimsIds);

            // secondary search params
            String useMappings = "useMappings";
            List<String> validatedUseMappings = List.of("validatedUseMappings");
            when(courtVenueV2Service.prepareTypeCodes(useMappings, INVALID_USE_MAPPING_CODES))
                .thenReturn(validatedUseMappings);

            String locationType = "locationType";

            // expected Response
            var venue = LrdCourtVenueV2Response.builder()
                .epimsId(epimsIds)
                .serviceCode(serviceCode)
                .build();
            when(courtVenueV2Service.retrieveCourtVenueDetails(any()))
                .thenReturn(List.of(venue));

            // WHEN
            var response = controller.retrieveCourtVenues(
                null,
                epimsIds,
                serviceCode,
                null,
                null,
                null,
                useMappings,
                locationType
            );

            // THEN
            assertEquals(HttpStatus.OK, response.getStatusCode());
            assertThat(response.getBody()).containsExactly(venue);

            // verify query params
            verify(courtVenueV2Service).retrieveCourtVenueDetails(requestParamsCaptor.capture());
            CourtVenueRequestParamV2 requestParams = requestParamsCaptor.getValue();
            assertNotNull(requestParams);
            assertEquals(validatedEpimsIds, requestParams.getEpimsIds());
            assertEquals(serviceCode, requestParams.getServiceCode());
            assertEquals(validatedUseMappings, requestParams.getUseMappingCodes());
            assertEquals(locationType, requestParams.getLocationType());
            // NB: EPIMS ID search does not use open filter
            assertFalse(requestParams.isFilterOpenVenues());
        }

        @Test
        void retrieveCourtVenues_returnsOk_forServiceCodeSearch_checkOpenFilterTrue_checkSecondaryParams() {

            // GIVEN
            String trimmedServiceCode = "serviceCode";
            String serviceCode = " " + trimmedServiceCode + " ";

            // secondary search params
            String useMappings = "useMappings";
            List<String> validatedUseMappings = List.of("validatedUseMappings");
            when(courtVenueV2Service.prepareTypeCodes(useMappings, INVALID_USE_MAPPING_CODES))
                .thenReturn(validatedUseMappings);

            String locationType = "locationType";

            // expected Response
            var venue = LrdCourtVenueV2Response.builder()
                .serviceCode(serviceCode)
                .build();
            when(courtVenueV2Service.retrieveCourtVenueDetails(any()))
                .thenReturn(List.of(venue));

            // WHEN
            var response = controller.retrieveCourtVenues(
                null,
                null,
                serviceCode,
                null,
                null,
                null,
                useMappings,
                locationType
            );

            // THEN
            assertEquals(HttpStatus.OK, response.getStatusCode());
            assertThat(response.getBody()).containsExactly(venue);

            // verify query params
            verify(courtVenueV2Service).retrieveCourtVenueDetails(requestParamsCaptor.capture());
            CourtVenueRequestParamV2 requestParams = requestParamsCaptor.getValue();
            assertNotNull(requestParams);
            // NBL searches on trimmed ServiceCode
            assertEquals(trimmedServiceCode, requestParams.getServiceCode());
            assertEquals(validatedUseMappings, requestParams.getUseMappingCodes());
            assertEquals(locationType, requestParams.getLocationType());
            // NB: search will use open filter
            assertTrue(requestParams.isFilterOpenVenues());
        }

        @Test
        void retrieveCourtVenues_returnsOk_forRegionSearch_checkOpenFilterTrue_checkSecondaryParams() {

            // GIVEN
            Integer regionId = 1;

            // secondary search params
            String useMappings = "useMappings";
            List<String> validatedUseMappings = List.of("validatedUseMappings");
            when(courtVenueV2Service.prepareTypeCodes(useMappings, INVALID_USE_MAPPING_CODES))
                .thenReturn(validatedUseMappings);

            String locationType = "locationType";

            // expected Response
            var venue = LrdCourtVenueV2Response.builder()
                .regionId(regionId.toString())
                .build();
            when(courtVenueV2Service.retrieveCourtVenueDetails(any()))
                .thenReturn(List.of(venue));

            // WHEN
            var response = controller.retrieveCourtVenues(
                null,
                null,
                null,
                regionId,
                null,
                null,
                useMappings,
                locationType
            );

            // THEN
            assertEquals(HttpStatus.OK, response.getStatusCode());
            assertThat(response.getBody()).containsExactly(venue);

            // verify query params
            verify(courtVenueV2Service).retrieveCourtVenueDetails(requestParamsCaptor.capture());
            CourtVenueRequestParamV2 requestParams = requestParamsCaptor.getValue();
            assertNotNull(requestParams);
            assertEquals(regionId, requestParams.getRegionId());
            assertEquals(validatedUseMappings, requestParams.getUseMappingCodes());
            assertEquals(locationType, requestParams.getLocationType());
            // NB: search will use open filter
            assertTrue(requestParams.isFilterOpenVenues());
        }

        @Test
        void retrieveCourtVenues_returnsOk_forClusterSearch_checkOpenFilterTrue_checkSecondaryParams() {

            // GIVEN
            Integer clusterId = 2;

            // secondary search params
            String useMappings = "useMappings";
            List<String> validatedUseMappings = List.of("validatedUseMappings");
            when(courtVenueV2Service.prepareTypeCodes(useMappings, INVALID_USE_MAPPING_CODES))
                .thenReturn(validatedUseMappings);

            String locationType = "locationType";

            // expected Response
            var venue = LrdCourtVenueV2Response.builder()
                .clusterId(clusterId.toString())
                .build();
            when(courtVenueV2Service.retrieveCourtVenueDetails(any()))
                .thenReturn(List.of(venue));

            // WHEN
            var response = controller.retrieveCourtVenues(
                null,
                null,
                null,
                null,
                clusterId,
                null,
                useMappings,
                locationType
            );

            // THEN
            assertEquals(HttpStatus.OK, response.getStatusCode());
            assertThat(response.getBody()).containsExactly(venue);

            // verify query params
            verify(courtVenueV2Service).retrieveCourtVenueDetails(requestParamsCaptor.capture());
            CourtVenueRequestParamV2 requestParams = requestParamsCaptor.getValue();
            assertNotNull(requestParams);
            assertEquals(clusterId, requestParams.getClusterId());
            assertEquals(validatedUseMappings, requestParams.getUseMappingCodes());
            assertEquals(locationType, requestParams.getLocationType());
            // NB: search will use open filter
            assertTrue(requestParams.isFilterOpenVenues());
        }

        @Test
        void retrieveCourtVenues_returnsOk_forBuildingLocationSearch_checkOpenFilterTrue_checkSecondaryParams() {

            // GIVEN
            String mrdBuildingId = "MRD-BLD-385";

            // secondary search params
            String useMappings = "useMappings";
            List<String> validatedUseMappings = List.of("validatedUseMappings");
            when(courtVenueV2Service.prepareTypeCodes(useMappings, INVALID_USE_MAPPING_CODES))
                .thenReturn(validatedUseMappings);

            String locationType = "locationType";

            // expected Response
            var venue = LrdCourtVenueV2Response.builder()
                .mrdBuildingId(mrdBuildingId)
                .build();
            when(courtVenueV2Service.retrieveCourtVenueDetails(any()))
                .thenReturn(List.of(venue));

            // WHEN
            var response = controller.retrieveCourtVenues(
                null,
                null,
                null,
                null,
                null,
                mrdBuildingId,
                useMappings,
                locationType
            );

            // THEN
            assertEquals(HttpStatus.OK, response.getStatusCode());
            assertThat(response.getBody()).containsExactly(venue);

            // verify query params
            verify(courtVenueV2Service).retrieveCourtVenueDetails(requestParamsCaptor.capture());
            CourtVenueRequestParamV2 requestParams = requestParamsCaptor.getValue();
            assertNotNull(requestParams);
            assertEquals(mrdBuildingId, requestParams.getBuildingLocationId());
            assertEquals(validatedUseMappings, requestParams.getUseMappingCodes());
            assertEquals(locationType, requestParams.getLocationType());
            // NB: search will use open filter
            assertTrue(requestParams.isFilterOpenVenues());
        }

    }

}
