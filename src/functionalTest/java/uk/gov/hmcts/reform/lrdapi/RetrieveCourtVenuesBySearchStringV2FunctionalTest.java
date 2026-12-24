package uk.gov.hmcts.reform.lrdapi;

import net.serenitybdd.annotations.WithTag;
import net.serenitybdd.annotations.WithTags;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import uk.gov.hmcts.reform.lib.util.serenity5.SerenityTest;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.ErrorResponse;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.ErrorConstants.INVALID_REQUEST_EXCEPTION;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.INVALID_USE_MAPPING_CODES;

@SerenityTest
@SpringBootTest
@WithTags({@WithTag("testType:Functional")})
@ActiveProfiles("functional")
class RetrieveCourtVenuesBySearchStringV2FunctionalTest extends AuthorizationFunctionalTest {

    private static final String PATH = "/v2/court-venues/venue-search";
    private static final String SEEDED_MRD_VENUE_ID = "AKS000002";

    @Test
    void getCourtVenuesBySearchStringV2WithStatusCode200() {
        LrdCourtVenueV2Response[] response = search("?search-string=Abe");

        assertThat(response).isNotEmpty();
        assertThat(response).extracting(LrdCourtVenueV2Response::getMrdVenueId)
            .contains(SEEDED_MRD_VENUE_ID);
        assertThat(response).allSatisfy(venue -> {
            assertThat(venue.getCourtStatusCode()).isEqualTo("OPEN");
            assertThat(venue.getNames()).isNotEmpty();
            assertThat(venue.getAddresses()).isNotEmpty();
        });
    }

    @Test
    void getCourtVenuesBySearchStringV2WithNameTypeAndLanguageFilters() {
        LrdCourtVenueV2Response[] response = search(
            "?search-string=Abe&search_name_types=COURT&search_language_codes=EN"
        );

        assertThat(response).extracting(LrdCourtVenueV2Response::getMrdVenueId)
            .contains(SEEDED_MRD_VENUE_ID);
        assertThat(response).anySatisfy(venue -> assertThat(venue.getNames())
            .anyMatch(name -> "COURT".equals(name.getType()) && "EN".equals(name.getLanguage())));
    }

    @Test
    void getCourtVenuesBySearchStringV2WithAddressTypeAndLanguageFilters() {
        LrdCourtVenueV2Response[] response = search(
            "?search-string=AB10&search_address_types=MAILING&search_language_codes=EN"
        );

        assertThat(response).extracting(LrdCourtVenueV2Response::getMrdVenueId)
            .contains(SEEDED_MRD_VENUE_ID);
        assertThat(response).anySatisfy(venue -> assertThat(venue.getAddresses())
            .anyMatch(address -> "MAILING".equals(address.getType()) && "EN".equals(address.getLanguage())));
    }

    @ParameterizedTest
    @CsvSource({
        "?search-string=zzznomatch, zzznomatch",
        "?search-string=zzznomatch&search_name_types=COURT&search_language_codes=EN, zzznomatch"
    })
    void getCourtVenuesBySearchStringV2WithNoMatchingDataReturns404(String query, String searchString) {
        ErrorResponse response = (ErrorResponse) lrdApiClient.retrieveResponseForGivenRequest(
            HttpStatus.NOT_FOUND, query, ErrorResponse.class, PATH
        );

        assertNotNull(response);
        assertEquals("No court venues found for search criteria: " + searchString, response.getErrorDescription());
    }

    @Test
    void getCourtVenuesBySearchStringV2WithInvalidUseMappingCodeReturns400() {
        ErrorResponse response = (ErrorResponse)
            lrdApiClient.retrieveResponseForGivenRequest(
                HttpStatus.BAD_REQUEST,
                "?search-string=Abe&use_mapping_codes=HEARING%24",
                ErrorResponse.class,
                PATH
            );

        assertNotNull(response);
        assertEquals(INVALID_REQUEST_EXCEPTION.getErrorMessage(), response.getErrorMessage());
        assertEquals(INVALID_USE_MAPPING_CODES, response.getErrorDescription());
    }

    private LrdCourtVenueV2Response[] search(String query) {
        return (LrdCourtVenueV2Response[]) lrdApiClient.retrieveResponseForGivenRequest(
            HttpStatus.OK, query, LrdCourtVenueV2Response[].class, PATH
        );
    }
}
