package uk.gov.hmcts.reform.lrdapi;

import com.fasterxml.jackson.core.JsonProcessingException;
import net.serenitybdd.annotations.WithTag;
import net.serenitybdd.annotations.WithTags;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.ErrorResponse;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.ErrorConstants.INVALID_REQUEST_EXCEPTION;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.EXCEPTION_MSG_SPCL_CHAR;

@WithTags({@WithTag("testType:Integration")})
@SuppressWarnings("unchecked")
class RetrieveCourtVenueDetailsV2IntegrationTest extends LrdAuthorizationEnabledIntegrationTest {
    private static final String HTTP_STATUS_STR = "http_status";
    private static final String pathV2 = "/v2/court-venues";

    @Test
    @SuppressWarnings("unchecked")
    void retrieveCourtVenuesV2_WithEpimmsId_ShouldReturnV2ResponseList() throws JsonProcessingException {

        final var response = (List<LrdCourtVenueV2Response>)
            lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest("?epims_ids=123463",
                                                                     LrdCourtVenueV2Response[].class, pathV2);

        assertThat(response).isNotEmpty().hasSize(1);
        LrdCourtVenueV2Response venueResponse = response.get(0);
        assertEquals("MRD-123456789", venueResponse.getMrdVenueId());
        assertEquals("123463", venueResponse.getEpimsId());
        assertEquals("MRD-BLD-385", venueResponse.getMrdBuildingId());
        assertEquals("AAA6", venueResponse.getServiceCode());
        assertEquals("OPEN", venueResponse.getCourtStatusCode());
        assertEquals(Boolean.TRUE, venueResponse.getOpenForPublic());
        assertThat(venueResponse.getNames()).extracting(LrdCourtVenueV2Response.Name::getNameValue)
            .contains("Aberdeen Tribunal Hearing Centre 7", "ABERDEEN TRIBUNAL HEARING CENTRE 23");
        assertThat(venueResponse.getAddresses()).extracting(LrdCourtVenueV2Response.Address::getPostCode)
            .contains("AB11 1TY");
        assertThat(venueResponse.getContacts()).extracting(LrdCourtVenueV2Response.Contact::getValue)
            .contains("contact@example.gov.uk", "breathing.space@example.gov.uk");
        assertNotNull(venueResponse.getCourtUse());
        assertThat(venueResponse.getCourtUse()).contains("HEARING");
        assertThat(venueResponse.getCourtUse()).contains("CASE_MANAGEMENT");
        assertThat(venueResponse.getReferenceCodes()).extracting(LrdCourtVenueV2Response.ReferenceCode::getCode)
            .contains("VOU123456");
        assertThat(venueResponse.getUrls()).extracting(LrdCourtVenueV2Response.Url::getUrlValue)
            .contains("https://service.example.gov.uk");
        assertThat(venueResponse.getUrls()).extracting(LrdCourtVenueV2Response.Url::getUrlValue)
            .contains("https://fact.example.gov.uk");
    }

    @Test
    @SuppressWarnings("unchecked")
    void retrieveCourtVenuesV2_WithMrdVenueId_ShouldReturnV2ResponseList() throws JsonProcessingException {

        final var response = (List<LrdCourtVenueV2Response>)
            lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest("?mrd_venue_ids=MRD-123456789",
                                                                     LrdCourtVenueV2Response[].class, pathV2);

        assertThat(response).isNotEmpty().hasSize(1);
        assertEquals("MRD-123456789", response.get(0).getMrdVenueId());
        assertEquals("123463", response.get(0).getEpimsId());
    }

    @Test
    @SuppressWarnings("unchecked")
    void retrieveCourtVenuesV2_WithEpimmsIdAndServiceCode_ShouldReturnV2ResponseList()
        throws JsonProcessingException {

        final var response = (List<LrdCourtVenueV2Response>)
            lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest("?service_code=AAA6&epims_ids=123463",
                                                                     LrdCourtVenueV2Response[].class, pathV2);

        assertThat(response).isNotEmpty().hasSize(1);
        assertEquals("AAA6", response.get(0).getServiceCode());
        assertEquals("123463", response.get(0).getEpimsId());
    }

    @Test
    void retrieveCourtVenuesV2_WithoutFilters_ShouldReturnAllOpenVenues() throws JsonProcessingException {
        final var response = (List<LrdCourtVenueV2Response>)
            lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest(
                "", LrdCourtVenueV2Response[].class, pathV2);

        assertThat(response).isNotEmpty();
        assertThat(response).anyMatch(venue -> "123456788".equals(venue.getEpimsId()));
        assertThat(response).allMatch(venue -> "OPEN".equalsIgnoreCase(venue.getCourtStatusCode()));
    }

    @Test
    void retrieveCourtVenuesV2_WithEpimsId_ShouldIncludeVenueWithoutOpenStatus() throws JsonProcessingException {
        final var response = (List<LrdCourtVenueV2Response>)
            lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest(
                "?epims_ids=123456788", LrdCourtVenueV2Response[].class, pathV2);

        assertThat(response).hasSize(2);
        assertThat(response).allMatch(venue -> "123456788".equalsIgnoreCase(venue.getEpimsId()));
        assertThat(response).anyMatch(venue -> "OPEN".equalsIgnoreCase(venue.getCourtStatusCode()));
        assertThat(response).anyMatch(venue -> "CLOSED".equalsIgnoreCase(venue.getCourtStatusCode()));
    }

    @Test
    void retrieveCourtVenuesV2_WithMrdVenueId_ShouldIncludeVenueWithoutOpenStatus() throws JsonProcessingException {
        final var response = (List<LrdCourtVenueV2Response>)
            lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest(
                "?mrd_venue_ids=MRD-123456799", LrdCourtVenueV2Response[].class, pathV2);

        assertThat(response).hasSize(1);
        assertEquals("123456788", response.get(0).getEpimsId());
        assertEquals("CLOSED", response.get(0).getCourtStatusCode());
    }

    @Test
    void retrieveCourtVenuesV2_WithEpimsIdAndServiceCode_ShouldIncludeVenueWithoutOpenStatus()
        throws JsonProcessingException {
        final var response = (List<LrdCourtVenueV2Response>)
            lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest(
                "?epims_ids=123456788&service_code=AAA6", LrdCourtVenueV2Response[].class, pathV2);

        assertThat(response).hasSize(1);
        assertEquals("123456788", response.get(0).getEpimsId());
        assertEquals("CLOSED", response.get(0).getCourtStatusCode());
    }

    @Test
    void retrieveCourtVenuesV2_WithServiceCodeOnly_ShouldReturnMatchingVenues() throws JsonProcessingException {
        final var response = (List<LrdCourtVenueV2Response>)
            lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest(
                "?service_code=AAA6", LrdCourtVenueV2Response[].class, pathV2);

        assertThat(response).hasSize(4);
        assertThat(response).allMatch(venue -> "AAA6".equals(venue.getServiceCode()));
    }

    @Test
    void retrieveCourtVenuesV2_WithSecondaryFilters_ShouldApplyBothInQuery() throws JsonProcessingException {
        final var response = (List<LrdCourtVenueV2Response>)
            lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest(
                "?service_code=AAA6&use_mapping_codes=HEARING&location_type=CTSC",
                LrdCourtVenueV2Response[].class, pathV2);

        assertThat(response).hasSize(1);
        assertEquals("123463", response.get(0).getEpimsId());
        assertThat(response.get(0).getCourtStatusCode()).isEqualTo("OPEN");
        assertThat(response.get(0).getCourtUse()).contains("HEARING");
    }

    @Test
    void retrieveCourtVenuesV2_WithTemporaryUseMapping_ShouldReturnOnlyMappedOpenVenues()
        throws JsonProcessingException {
        final var response = (List<LrdCourtVenueV2Response>)
            lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest(
                "?use_mapping_codes=TEMPORARY", LrdCourtVenueV2Response[].class, pathV2);

        assertThat(response).hasSize(1);
        assertEquals("MRD-123456789", response.get(0).getMrdVenueId());
        assertThat(response.get(0).getCourtStatusCode()).isEqualTo("OPEN");
        assertThat(response.get(0).getCourtUse()).contains("TEMPORARY");
    }

    @Test
    void retrieveCourtVenuesV2_WithRegionId_ShouldReturnOpenLegacyStatusVenues() throws JsonProcessingException {
        final var response = (List<LrdCourtVenueV2Response>)
            lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest(
                "?region_id=3", LrdCourtVenueV2Response[].class, pathV2);

        assertThat(response).isNotEmpty();
        assertThat(response).allMatch(venue -> "Open".equalsIgnoreCase(venue.getCourtStatusDescription()));
        assertThat(response).anyMatch(venue -> "123462".equals(venue.getEpimsId()));
    }

    @Test
    void retrieveCourtVenuesV2_WithClusterId_ShouldReturnMatchingVenue() throws JsonProcessingException {
        final var response = (List<LrdCourtVenueV2Response>)
            lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest(
                "?cluster_id=1",
                LrdCourtVenueV2Response[].class, pathV2);

        assertThat(response).isNotEmpty();
        assertThat(response).anySatisfy(venue -> {
            assertThat(venue.getEpimsId()).isEqualTo("123463");
            assertThat(venue.getClusterId()).isEqualTo("1");
        });
    }

    @Test
    void retrieveCourtVenuesV2_WithBuildingIdAndLocationType_ShouldReturnMatchingVenue()
        throws JsonProcessingException {
        final var response = (List<LrdCourtVenueV2Response>)
            lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest(
                "?mrd_building_location_id=MRD-BLD-385&location_type=CTSC",
                LrdCourtVenueV2Response[].class, pathV2);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getEpimsId()).isEqualTo("123463");
        assertThat(response.get(0).getMrdBuildingId()).isEqualTo("MRD-BLD-385");
        assertThat(response.get(0).getLocationType()).isEqualTo("CTSC");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "?epims_ids=NO_MATCH",
        "?service_code=XYZ9",
        "?mrd_venue_ids=MRD-NO-MATCH",
        "?region_id=999",
        "?cluster_id=999",
        "?mrd_building_location_id=MRD-BLD-999",
        "?use_mapping_codes=TEMPORARY&region_id=999",
        "?location_type=NO_MATCH"
    })
    void retrieveCourtVenuesV2_WithValidFiltersAndNoMatches_ShouldReturnEmptyList(String query)
        throws JsonProcessingException {
        final var response = (List<LrdCourtVenueV2Response>)
            lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest(query, LrdCourtVenueV2Response[].class, pathV2);

        assertThat(response).isEmpty();
    }

    @Test
    void retrieveCourtVenuesV2_WithSpecialCharactersInLocationType_ShouldReturn400() throws JsonProcessingException {

        Map<String, Object> errorResponseMap = (Map<String, Object>)
            lrdApiClient.retrieveResponseForGivenRequest("?location_type=%25%24%5E%24",
                                                         ErrorResponse.class, pathV2);

        assertNotNull(errorResponseMap);
        assertThat(errorResponseMap).containsEntry(HTTP_STATUS_STR, HttpStatus.BAD_REQUEST);
        ErrorResponse errorResponse = (ErrorResponse) errorResponseMap.get("response_body");
        assertEquals(INVALID_REQUEST_EXCEPTION.getErrorMessage(), errorResponse.getErrorMessage());
        assertEquals(EXCEPTION_MSG_SPCL_CHAR, errorResponse.getErrorDescription());
    }

}
