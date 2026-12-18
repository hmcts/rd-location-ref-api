package uk.gov.hmcts.reform.lrdapi;


import com.fasterxml.jackson.core.JsonProcessingException;
import io.opentelemetry.api.internal.StringUtils;
import net.serenitybdd.annotations.WithTag;
import net.serenitybdd.annotations.WithTags;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.ErrorResponse;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueResponse;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.ErrorConstants.EMPTY_RESULT_DATA_ACCESS;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.ErrorConstants.INVALID_REQUEST_EXCEPTION;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.EXCEPTION_MSG_SPCL_CHAR;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.NO_COURT_VENUES_FOUND_FOR_FOR_EPIMMS_ID;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.ONLY_ONE_PARAM_REQUIRED_COURT_VENUE;

@WithTags({@WithTag("testType:Integration")})
@SuppressWarnings("unchecked")
class RetrieveCourtVenueDetailsIntegrationTest extends LrdAuthorizationEnabledIntegrationTest {
    private static final String HTTP_STATUS_STR = "http_status";
    private static final String path = "/court-venues";
    private static final String pathV2 = "/v2/court-venues";

    @ParameterizedTest
    @ValueSource(strings = {"123462"})
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_WithEpimmsIdGiven_ShouldReturnValidResponseAndStatusCodeWithWelshExternalShortName200(
        String id) throws JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?epimms_id=" + id,
                                                                   LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(1);
        assertTrue(response.stream().allMatch(venue -> venue.getEpimmsId().equals("123462")));
        assertTrue(response.stream().allMatch(venue -> venue.getWelshExternalShortName().equalsIgnoreCase(
            "Welsh External Short Name")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"123456789", " 123456789 ", "123456789, *"})
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_WithEpimmsIdGiven_ShouldReturnValidResponseAndStatusCode200(String id) throws
        JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?epimms_id=" + id,
                                                         LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(1);
        assertTrue(response.stream().allMatch(venue -> venue.getEpimmsId().equals("123456789")
            && StringUtils.isNullOrEmpty(venue.getExternalShortName())));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ALL", "All", " All ", "all", "aLL", "AlL", "alL", "aLl", "ALL,123456"})
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_AllepimmsIdGiven_ShouldReturnValidResponseAndStatusCode200(String parameter) throws
        JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?epimms_id=" + parameter,
                                                         LrdCourtVenueResponse[].class, path
            );

        assertThat(response).isNotEmpty().hasSize(16);
        assertEquals("Aberdeen Tribunal External", response.get(12).getExternalShortName());
        assertEquals("Welsh External Short Name", response.get(13).getWelshExternalShortName());
    }

    @Test
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_NoEpimmsIdGiven_ShouldReturnValidResponseAndStatusCode200() throws
        JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?epimms_id=",
                                                         LrdCourtVenueResponse[].class, path
            );

        assertThat(response).isNotEmpty().hasSize(15);
        assertTrue(response.stream().allMatch(venue -> venue.getCourtStatus().equalsIgnoreCase("Open")));
        assertEquals("Aberdeen Tribunal External", response.get(12).getExternalShortName());
        assertEquals("Welsh External Short Name", response.get(13).getWelshExternalShortName());
    }


    @ParameterizedTest
    @ValueSource(strings = {"-1111", "!@£@$", "*", ",,", "123456789,,"})
    @SuppressWarnings("unchecked")
    void shouldReturn400ForInvalidEpimmsId(String epimmsId) throws
        JsonProcessingException {

        Map<String, Object> errorResponseMap = (Map<String, Object>)
            lrdApiClient.retrieveResponseForGivenRequest("?epimms_id=" + epimmsId, ErrorResponse.class, path);

        assertNotNull(errorResponseMap);
        assertThat(errorResponseMap).containsEntry(HTTP_STATUS_STR, HttpStatus.BAD_REQUEST);
        ErrorResponse errorResponse = ((ErrorResponse) errorResponseMap.get("response_body"));
        assertEquals(INVALID_REQUEST_EXCEPTION.getErrorMessage(), errorResponse.getErrorMessage());
        assertThat(errorResponse.getErrorDescription()).isNotNull();
    }


    @ParameterizedTest
    @CsvSource({
        "123456789,17",
        " 123456789 , 17 "
    })
    void retrieveCourtVenues_WithEpimmsIdAndCourtType_ShouldReturnStatusCode200(String id, String courtType) throws
        JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?epimms_id=" + id + "&court_type_id=" + courtType,
                                                                   LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(1);
        assertTrue(response.stream().allMatch(venue -> venue.getEpimmsId().equals("123456789")));
        assertTrue(response.stream().allMatch(venue -> venue.getCourtTypeId().equals("17")));
    }

    @ParameterizedTest
    @CsvSource({ "123462,17" })
    void retrieveCourtVenues_WithEpimmsIdAndCourtType_WithWelshShortName_ShouldReturnStatusCode200(
            String id, String courtType) throws
            JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
                lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?epimms_id=" + id
                + "&court_type_id=" + courtType,LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(1);
        assertTrue(response.stream().allMatch(venue -> venue.getEpimmsId().equals("123462")));
        assertTrue(response.stream().allMatch(venue -> venue.getCourtTypeId().equals("17")));
        assertTrue(response.stream().allMatch(venue -> venue.getWelshExternalShortName()
                .equals("Welsh External Short Name")));
    }

    @ParameterizedTest
    @CsvSource({
        "!@£@$,17",
        "-1111,17 ",
        "ALL,17"
    })
    @SuppressWarnings("unchecked")
    void shouldReturn400ForInvalidEpimmsIdWithCourtType(String epimmsId, String courtType) throws
        JsonProcessingException {

        Map<String, Object> errorResponseMap = (Map<String, Object>)
            lrdApiClient.retrieveResponseForGivenRequest("?epimms_id=" + epimmsId + "&court_type_id="
                                                             + courtType, ErrorResponse.class, path);

        assertNotNull(errorResponseMap);
        assertThat(errorResponseMap).containsEntry(HTTP_STATUS_STR, HttpStatus.BAD_REQUEST);
        ErrorResponse errorResponse = ((ErrorResponse) errorResponseMap.get("response_body"));
        assertEquals(INVALID_REQUEST_EXCEPTION.getErrorMessage(), errorResponse.getErrorMessage());
        assertThat(errorResponse.getErrorDescription()).isNotNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"17", " 17 "})
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_WithCourtTypeIdGiven_ShouldReturnValidResponseAndStatusCode200(String id) throws
        JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?court_type_id=" + id,
                                                                   LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(12);
        assertTrue(response.stream().allMatch(venue -> venue.getCourtTypeId().equals(id.trim())));
        assertEquals("Aberdeen Tribunal External", response.get(9).getExternalShortName());
        assertEquals("Welsh External Short Name", response.get(10).getWelshExternalShortName());
    }

    @ParameterizedTest
    @ValueSource(strings = {"1", " 1 "})
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_WithRegionIdGiven_ShouldReturnValidResponseAndStatusCode200(String id) throws
        JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?region_id=" + id,
                                                                   LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(8);
        assertTrue(response.stream().allMatch(venue -> venue.getRegionId().equals(id.trim())
            && StringUtils.isNullOrEmpty(venue.getWelshExternalShortName())));
    }

    @ParameterizedTest
    @ValueSource(strings = {"3"})
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_WithRegionIdGiven_WithWelshNameShouldReturnValidResponseAndStatusCode200(String id) throws
            JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
                lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?region_id=" + id,
                        LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(1);
        assertTrue(response.stream().allMatch(venue -> venue.getRegionId().equals(id.trim())
                && venue.getWelshExternalShortName().equalsIgnoreCase("Welsh External Short Name")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2", " 2 "})
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_WithClusterIdGiven_ShouldReturnValidResponseAndStatusCode200(String id) throws
        JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?cluster_id=" + id,
                                                                   LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(6);
        assertTrue(response.stream().allMatch(venue -> venue.getClusterId().equals(id.trim())));

    }

    @ParameterizedTest
    @ValueSource(strings = {"1"})
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_WithClusterIdGiven_WithWelshShortName_ShouldReturnValidResponseAndStatusCode200(
            String id) throws JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
                lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?cluster_id=" + id,
                        LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(5);
        assertTrue(response.stream().allMatch(venue -> venue.getClusterId().equals(id.trim())));
        assertEquals("Aberdeen Tribunal External", response.get(3).getExternalShortName());
        assertEquals("Welsh External Short Name",response.get(3).getWelshExternalShortName());
    }

    @Test
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_WithCourtVenueNameGiven_ShouldReturnValidResponseAndStatusCode200() throws
        JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest(
                "?court_venue_name=ABERDEEN TRIBUNAL HEARING CENTRE 1", LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(1);
        assertTrue(response.stream().allMatch(venue -> venue.getCourtName()
            .equals("ABERDEEN TRIBUNAL HEARING CENTRE 1")
            && StringUtils.isNullOrEmpty(venue.getWelshExternalShortName())));
    }

    @Test
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_WithCourtVenueNameGiven_WithWelshShortName_ShouldReturnValidResponseAndStatusCode200()
            throws JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
                lrdApiClient.retrieveCourtVenueResponseForGivenRequest(
                        "?court_venue_name=ABERDEEN TRIBUNAL HEARING CENTRE 22",
                        LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(1);
        assertTrue(response.stream().allMatch(venue -> venue.getCourtName()
                .equals("ABERDEEN TRIBUNAL HEARING CENTRE 22")
                && venue.getWelshExternalShortName().equalsIgnoreCase("Welsh External Short Name")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"?region_id=12x!", "?cluster_id=@£$", "?court_type_id=@_court_type",
        "?epimms_id=123456789&court_type_id=1&cluster_id=1"})
    void shouldReturn400WhenInvalidParamsPassed(String parameter) throws
        JsonProcessingException {

        Map<String, Object> errorResponseMap = (Map<String, Object>)
            lrdApiClient.retrieveResponseForGivenRequest(parameter, ErrorResponse.class, path);

        assertNotNull(errorResponseMap);
        assertThat(errorResponseMap).containsEntry(HTTP_STATUS_STR, HttpStatus.BAD_REQUEST);
    }

    @Test
    void shouldReturn200WhenParameterEpmIdsValueAllWithYPassed() throws
        JsonProcessingException {

        List<LrdCourtVenueResponse> response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest(
                "?epimms_id=ALL"
                    + "&is_hearing_location=Y&is_case_management_location=Y&location_type=CTSC"
                    + "&is_temporary_location=Y",
                LrdCourtVenueResponse[].class,
                path
            );

        assertThat(response).isNotEmpty().hasSize(1);
        assertTrue(response.stream().allMatch(venue ->
            venue.getIsHearingLocation().equalsIgnoreCase("Y")
            && venue.getIsCaseManagementLocation().equalsIgnoreCase("Y")
            && venue.getLocationType().equalsIgnoreCase("CTSC")
            && venue.getIsTemporaryLocation().equalsIgnoreCase("Y")
                && StringUtils.isNullOrEmpty(venue.getWelshExternalShortName())));
    }

    @Test
    void shouldReturn200WhenParameterEpmIdsValueAllWithYPassed_AndContainsWelshShortName() throws
            JsonProcessingException {

        List<LrdCourtVenueResponse> response = (List<LrdCourtVenueResponse>)
                lrdApiClient.retrieveCourtVenueResponseForGivenRequest(
                        "?epimms_id=123463"
                                + "&is_hearing_location=N&is_case_management_location=Y&location_type=CTSC"
                                + "&is_temporary_location=Y",
                        LrdCourtVenueResponse[].class,
                        path
                );

        assertThat(response).isNotEmpty().hasSize(1);
        assertTrue(response.stream().allMatch(venue ->
                venue.getIsHearingLocation().equalsIgnoreCase("N")
                        && venue.getIsCaseManagementLocation().equalsIgnoreCase("Y")
                        && venue.getLocationType().equalsIgnoreCase("CTSC")
                        && venue.getIsTemporaryLocation().equalsIgnoreCase("Y")
                        && venue.getWelshExternalShortName().equalsIgnoreCase("Welsh External Short Name")));
    }

    @Test
    void shouldReturn200WhenParameterEpmIdsValueAllWithLowerCaseValuesPassed() throws
        JsonProcessingException {

        List<LrdCourtVenueResponse> response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest(
                "?epimms_id=ALL"
                    + "&is_hearing_location=y&is_case_management_location=y&location_type=CTSC"
                    + "&is_temporary_location=y",
                LrdCourtVenueResponse[].class,
                path
            );

        assertThat(response).isNotEmpty().hasSize(1);
        assertTrue(response.stream().allMatch(venue ->
            venue.getIsHearingLocation().equalsIgnoreCase("Y")
            && venue.getIsCaseManagementLocation().equalsIgnoreCase("Y")
            && venue.getLocationType().equalsIgnoreCase("CTSC")
            && venue.getIsTemporaryLocation().equalsIgnoreCase("Y")
            && StringUtils.isNullOrEmpty(venue.getWelshExternalShortName())));
    }

    @Test
    void shouldReturn200WhenParameterEpmIdsValueAllWithNAndLocationTypeNbcPassed() throws
        JsonProcessingException {

        List<LrdCourtVenueResponse> response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest(
                "?epimms_id=ALL"
                    + "&is_hearing_location=N&is_case_management_location=N&location_type=NBC"
                    + "&is_temporary_location=N",
                LrdCourtVenueResponse[].class,
                path
            );

        assertThat(response).isNotEmpty().hasSize(2);
        assertTrue(response.stream().allMatch(venue ->
            venue.getIsHearingLocation().equalsIgnoreCase("N")
            && venue.getIsCaseManagementLocation().equalsIgnoreCase("N")
            && venue.getLocationType().equalsIgnoreCase("NBC")
            && venue.getIsTemporaryLocation().equalsIgnoreCase("N")));
    }

    @Test
    void shouldReturn200WhenParameterEpmIdsValueAllWithHearingLocationYPassed() throws
        JsonProcessingException {

        List<LrdCourtVenueResponse> response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest(
                "?epimms_id=ALL"
                    + "&is_hearing_location=Y",
                LrdCourtVenueResponse[].class,
                path
            );

        assertThat(response).isNotEmpty().hasSize(2);
        assertTrue(response.stream().allMatch(venue ->
             venue.getIsHearingLocation().equalsIgnoreCase("Y")
             && StringUtils.isNullOrEmpty(venue.getWelshExternalShortName())));
    }

    @Test
    void shouldReturn200WhenParameterCourtTypeIdIsPassed() throws
        JsonProcessingException {

        List<LrdCourtVenueResponse> response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest(
                "?court_type_id=17",
                LrdCourtVenueResponse[].class,
                path
            );

        assertThat(response).isNotEmpty().hasSize(12);
        assertTrue(response.stream().allMatch(venue -> venue.getCourtTypeId().equals("17")));
        assertEquals("Aberdeen Tribunal External", response.get(9).getExternalShortName());
        assertEquals("Welsh External Short Name", response.get(10).getWelshExternalShortName());
    }

    @Test
    void shouldReturn200WhenParameterRegionIdIsPassed() throws
        JsonProcessingException {

        List<LrdCourtVenueResponse> response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest(
                "?region_id=1",
                LrdCourtVenueResponse[].class,
                path
            );

        assertThat(response).isNotEmpty().hasSize(8);
        assertTrue(response.stream().allMatch(venue -> venue.getRegionId().equals("1")
            && StringUtils.isNullOrEmpty(venue.getWelshExternalShortName())));
    }

    @Test
    void shouldReturn200WhenParameterClusterIdIsPassed() throws
        JsonProcessingException {

        List<LrdCourtVenueResponse> response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest(
                "?cluster_id=2",
                LrdCourtVenueResponse[].class,
                path
            );

        assertThat(response).isNotEmpty().hasSize(6);
        assertTrue(response.stream().allMatch(venue -> venue.getClusterId().equals("2")
            && StringUtils.isNullOrEmpty(venue.getWelshExternalShortName())));
    }

    @Test
    void shouldReturn200WhenParameterCourtVenueNameIsPassed() throws
        JsonProcessingException {
        //Its siteName or courtName

        List<LrdCourtVenueResponse> response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest(
                "?court_venue_name=ABERDEEN TRIBUNAL HEARING CENTRE 10",
                LrdCourtVenueResponse[].class,
                path
            );

        assertThat(response).isNotEmpty().hasSize(1);
        assertTrue(response.stream().allMatch(venue -> venue.getCourtName()
            .equals("ABERDEEN TRIBUNAL HEARING CENTRE 10")
            && StringUtils.isNullOrEmpty(venue.getWelshExternalShortName())));
    }

    @Test
    void shouldReturn404WhenCourtVenueResponseIsEmpty() throws
        JsonProcessingException {

        Map<String, Object> errorResponseMap = (Map<String, Object>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest(
                "?epimms_id=ALL"
                    + "&is_hearing_location=N&is_case_management_location=N&location_type=CCBC"
                    + "&is_temporary_Location=N",
                ErrorResponse.class,
                path
            );

        assertNotNull(errorResponseMap);
        assertThat(errorResponseMap).containsEntry(HTTP_STATUS_STR, HttpStatus.NOT_FOUND);
        ErrorResponse errorResponse = ((ErrorResponse) errorResponseMap.get("response_body"));
        assertEquals(EMPTY_RESULT_DATA_ACCESS.getErrorMessage(), errorResponse.getErrorMessage());
        assertEquals("There are no court venues found", errorResponse.getErrorDescription());
    }

    @Test
    void shouldReturn200WhenNoQueryParameterIsPassed() throws
        JsonProcessingException {

        List<LrdCourtVenueResponse> response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest(null, LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(15);
        assertEquals("Aberdeen Tribunal External", response.get(12).getExternalShortName());
    }

    @Test
    void shouldReturn200WhenParameterEpmIdsValueAllWithYAndSpacePassed() throws
        JsonProcessingException {

        List<LrdCourtVenueResponse> response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest(
                "?epimms_id=ALL"
                    + "&is_hearing_location=    Y&is_case_management_location=Y    "
                    + "&location_type=    CTSC    "
                    + "&is_temporary_location=Y    ",
                LrdCourtVenueResponse[].class,
                path
            );

        assertThat(response).isNotEmpty().hasSize(1);
    }

    @Test
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_WithEpimmsId_ShouldReturnServiceCodeInResponse() throws JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?epimms_id=123456789",
                                                                   LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(1);
        LrdCourtVenueResponse venueResponse = response.get(0);
        assertNotNull(venueResponse.getServiceCode());
        assertTrue(venueResponse.getServiceCode().matches("[A-Z0-9]+"));
    }

    @ParameterizedTest
    @CsvSource({
        "123456789,AAA6",
        "123461,AAA2",
        "123462,AAA3"
    })
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_WithEpimmsId_ShouldReturnCorrectServiceCode(String epimmsId, String expectedServiceCode)
        throws JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?epimms_id=" + epimmsId,
                                                                   LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(1);
        assertEquals(expectedServiceCode, response.get(0).getServiceCode());
    }

    @Test
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_AllVenues_ShouldAllHaveServiceCode() throws JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?epimms_id=ALL",
                                                                   LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty();
        assertTrue(response.stream().allMatch(venue -> venue.getServiceCode() != null
            && !venue.getServiceCode().isEmpty()));
    }

    @Test
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_WithEpimmsIdAndServiceCode_ShouldEnforceUniqueConstraint() throws JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?epimms_id=123456789",
                                                                   LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(1);
        LrdCourtVenueResponse venueResponse = response.get(0);
        assertNotNull(venueResponse.getEpimmsId());
        assertNotNull(venueResponse.getServiceCode());
        assertEquals("123456789", venueResponse.getEpimmsId());
    }


    @Test
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_WithEpimmsIdAndServiceCode_200() throws JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?service_code=AAA6&epimms_id=123456789",
                                                                   LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(1);
        LrdCourtVenueResponse venueResponse = response.get(0);
        assertNotNull(venueResponse.getEpimmsId());
        assertNotNull(venueResponse.getServiceCode());
        assertEquals("AAA6", venueResponse.getServiceCode());
        assertEquals("123456789", venueResponse.getEpimmsId());
    }

    @Test
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_WithServiceCode_200() throws JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?service_code=AAA6",
                                                                   LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(4);
        LrdCourtVenueResponse venueResponse = response.get(0);
        assertNotNull(venueResponse.getEpimmsId());
        assertNotNull(venueResponse.getServiceCode());
        assertEquals("AAA6", venueResponse.getServiceCode());
        assertEquals("123456789", venueResponse.getEpimmsId());
    }

    @Test
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_WithServiceCodeAndCourtTypeIdWithoutEpimms_UsesServiceCode() throws
        JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?service_code=AAA6&court_type_id=999",
                                                                   LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(4);
        assertTrue(response.stream().allMatch(venue -> "AAA6".equals(venue.getServiceCode())));
        assertTrue(response.stream().noneMatch(venue -> "999".equals(venue.getCourtTypeId())));
    }

    @Test
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_WithEpimmsIdAndServiceCodeAndCourtTypeId_200() throws JsonProcessingException {

        final var response = (List<LrdCourtVenueResponse>)
            lrdApiClient.retrieveCourtVenueResponseForGivenRequest("?service_code=AAA6"
                                                                       + "&epimms_id=123456789&court_type_id=17",
                                                                   LrdCourtVenueResponse[].class, path);

        assertThat(response).isNotEmpty().hasSize(1);
        LrdCourtVenueResponse venueResponse = response.get(0);
        assertNotNull(venueResponse.getEpimmsId());
        assertNotNull(venueResponse.getServiceCode());
        assertEquals("AAA6", venueResponse.getServiceCode());
        assertEquals("17", venueResponse.getCourtTypeId());
        assertEquals("123456789", venueResponse.getEpimmsId());
    }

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

    @Test
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_WithEpimmsIdAndServiceCodeAndCourtTypeId_WhenFiltersDoNotMatch_ShouldReturn404()
        throws JsonProcessingException {

        Map<String, Object> errorResponseMap = (Map<String, Object>)
            lrdApiClient.retrieveResponseForGivenRequest("?service_code=BFA1&epimms_id=123456789&court_type_id=999",
                                                         ErrorResponse.class, path);

        assertNotNull(errorResponseMap);
        assertThat(errorResponseMap).containsEntry(HTTP_STATUS_STR, HttpStatus.NOT_FOUND);
        ErrorResponse errorResponse = (ErrorResponse) errorResponseMap.get("response_body");
        assertEquals(EMPTY_RESULT_DATA_ACCESS.getErrorMessage(), errorResponse.getErrorMessage());
        assertEquals(String.format(NO_COURT_VENUES_FOUND_FOR_FOR_EPIMMS_ID, "[123456789]"),
                     errorResponse.getErrorDescription());
    }

    @Test
    @SuppressWarnings("unchecked")
    void retrieveCourtVenues_WithEpimmsIdAndServiceCodeAndRegionId_ShouldReturn400() throws JsonProcessingException {

        Map<String, Object> errorResponseMap = (Map<String, Object>)
            lrdApiClient.retrieveResponseForGivenRequest("?service_code=AAA6&epimms_id=123456789&region_id=1",
                                                         ErrorResponse.class, path);

        assertNotNull(errorResponseMap);
        assertThat(errorResponseMap).containsEntry(HTTP_STATUS_STR, HttpStatus.BAD_REQUEST);
        ErrorResponse errorResponse = (ErrorResponse) errorResponseMap.get("response_body");
        assertEquals(INVALID_REQUEST_EXCEPTION.getErrorMessage(), errorResponse.getErrorMessage());
        assertEquals(ONLY_ONE_PARAM_REQUIRED_COURT_VENUE, errorResponse.getErrorDescription());
    }

}
