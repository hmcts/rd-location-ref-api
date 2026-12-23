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
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.ErrorConstants.EMPTY_RESULT_DATA_ACCESS;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.EXCEPTION_MSG_SERVICE_CODE_SPCL_CHAR;

@WithTags({@WithTag("testType:Integration")})
@SuppressWarnings("unchecked")
class RetrieveCourtVenuesByServiceCodeV2IntegrationTest extends LrdAuthorizationEnabledIntegrationTest {

    public static final String HTTP_STATUS = "http_status";
    private static final String V2_PATH = "/v2/court-venues/services";
    private static final String MISSING_SERVICE_CODE_MESSAGE =
        "Required request parameter 'service_code' for method parameter type String is not present";

    @ParameterizedTest
    @ValueSource(strings = {"AAA6","aaa6"})
    void returnsCourtVenuesByServiceCodeV2WithStatusCode_200(String serviceCode)
        throws JsonProcessingException {

        final var response = (List<LrdCourtVenueV2Response>)
            lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest("?service_code=" + serviceCode,
                                                                     LrdCourtVenueV2Response[].class, V2_PATH);
        assertThat(response).isNotEmpty();
        assertThat(response).extracting(LrdCourtVenueV2Response::getServiceCode).contains("AAA6");
        assertThat(response).extracting(LrdCourtVenueV2Response::getMrdVenueId)
            .contains("MRD-3", "MRD-7", "MRD-11", "MRD-123456789");

        final var enrichedVenue = response.stream()
            .filter(venue -> "MRD-123456789".equals(venue.getMrdVenueId()))
            .findFirst()
            .orElseThrow();

        assertThat(enrichedVenue.getEpimsId()).isEqualTo("123463");
        assertThat(enrichedVenue.getMrdBuildingId()).isEqualTo("MRD-BLD-385");
        assertThat(enrichedVenue.getCourtStatusCode()).isEqualTo("OPEN");
        assertThat(enrichedVenue.getLocationType()).isEqualTo("CTSC");
        assertThat(enrichedVenue.getRegionId()).isEqualTo("4");
        assertThat(enrichedVenue.getClusterId()).isEqualTo("1");
        assertThat(enrichedVenue.getReferenceCodes()).contains(
            LrdCourtVenueV2Response.ReferenceCode.builder()
                .type("VENUE_OU_CODE").code("VOU123456").build());
        assertThat(enrichedVenue.getUrls()).extracting(
            LrdCourtVenueV2Response.Url::getType,
            LrdCourtVenueV2Response.Url::getUrlValue
        ).containsExactlyInAnyOrder(
            tuple("SERVICE", "https://service.example.gov.uk"),
            tuple("FACT", "https://fact.example.gov.uk")
        );

        assertThat(enrichedVenue.getCourtUse()).containsExactly("CASE_MANAGEMENT", "HEARING", "TEMPORARY");

        assertThat(enrichedVenue.getNames()).hasSize(3);
        assertThat(enrichedVenue.getNames()).extracting(
            LrdCourtVenueV2Response.Name::getType,
            LrdCourtVenueV2Response.Name::getLanguage,
            LrdCourtVenueV2Response.Name::getNameValue
        ).containsExactlyInAnyOrder(
            tuple("SITE", "EN", "Aberdeen Tribunal Hearing Centre 7"),
            tuple("COURT", "EN", "ABERDEEN TRIBUNAL HEARING CENTRE 23"),
            tuple("COURT", "CY", "Llys Sirol Caerdydd")
        );

        assertThat(enrichedVenue.getAddresses()).hasSize(1);
        assertThat(enrichedVenue.getAddresses().get(0).getType()).isEqualTo("MAILING");
        assertThat(enrichedVenue.getAddresses().get(0).getAddressValue())
            .isEqualTo("AB7, 54 HUNTLY STREET, ABERDEEN");
        assertThat(enrichedVenue.getAddresses().get(0).getPostCode()).isEqualTo("AB11 1TY");
        assertThat(enrichedVenue.getAddresses().get(0).getUprn()).isEqualTo("100070123456");
        assertThat(enrichedVenue.getAddresses().get(0).getLanguage()).isEqualTo("EN");

        assertThat(enrichedVenue.getContacts()).hasSize(2);
        assertThat(enrichedVenue.getContacts()).extracting(
            LrdCourtVenueV2Response.Contact::getMethod,
            LrdCourtVenueV2Response.Contact::getType,
            LrdCourtVenueV2Response.Contact::getValue
        ).containsExactlyInAnyOrder(
            tuple("EMAIL", "CONTACT_SERVICE", "contact@example.gov.uk"),
            tuple("EMAIL", "BREATHING_SPACE", "breathing.space@example.gov.uk")
        );
    }

    @Test
    void returnsCourtVenuesByUnknownServiceCodeV2WithStatusCode_404() throws JsonProcessingException {

        Map<String, Object> errorResponseMap = (Map<String, Object>)
            lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest("?service_code=53453",
                                                                     ErrorResponse.class, V2_PATH);
        assertNotNull(errorResponseMap);
        assertThat(errorResponseMap).containsEntry(HTTP_STATUS, HttpStatus.NOT_FOUND);
        ErrorResponse errorResponse = (ErrorResponse) errorResponseMap.get("response_body");
        assertEquals(EMPTY_RESULT_DATA_ACCESS.getErrorMessage(), errorResponse.getErrorMessage());
        assertEquals("No court venues found for the given service code 53453",
                     errorResponse.getErrorDescription());
    }

    @Test
    void returnsCourtVenuesBySpecialCharacterServiceCodeV2WithStatusCode_400() throws JsonProcessingException {
        Map<String, Object> errorResponseMap = (Map<String, Object>)
            lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest("?service_code=@$ABC",
                                                                     ErrorResponse.class, V2_PATH);
        assertNotNull(errorResponseMap);
        assertThat(errorResponseMap).containsEntry(HTTP_STATUS, HttpStatus.BAD_REQUEST);
        ErrorResponse errorResponse = (ErrorResponse) errorResponseMap.get("response_body");
        assertEquals(EXCEPTION_MSG_SERVICE_CODE_SPCL_CHAR, errorResponse.getErrorDescription());
    }

    @Test
    void returnsCourtVenuesByMissingServiceCodeV2WithStatusCode_400() throws JsonProcessingException {
        Map<String, Object> errorResponseMap = (Map<String, Object>)
            lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest("", ErrorResponse.class, V2_PATH);

        assertNotNull(errorResponseMap);
        assertThat(errorResponseMap).containsEntry(HTTP_STATUS, HttpStatus.BAD_REQUEST);
        ErrorResponse errorResponse = (ErrorResponse) errorResponseMap.get("response_body");
        assertEquals(MISSING_SERVICE_CODE_MESSAGE, errorResponse.getErrorMessage());
    }


}
