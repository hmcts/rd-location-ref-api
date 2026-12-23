package uk.gov.hmcts.reform.lrdapi;

import net.serenitybdd.annotations.WithTag;
import net.serenitybdd.annotations.WithTags;
import org.junit.jupiter.api.Test;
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

    @Test
    void getCourtVenuesBySearchStringV2WithStatusCode_200() {
        LrdCourtVenueV2Response[] response = (LrdCourtVenueV2Response[])
            lrdApiClient.retrieveResponseForGivenRequest(
                HttpStatus.OK,
                "?search-string=Abe",
                LrdCourtVenueV2Response[].class,
                PATH
            );

        assertV2ResponseIsPopulated(response);
    }

    @Test
    void getCourtVenuesBySearchStringV2WithNameTypeAndLanguageFilters() {
        LrdCourtVenueV2Response[] response = search(
            "?search-string=Abe&search_name_types=SITE&search_language_codes=EN"
        );

        assertV2ResponseIsPopulated(response);
        assertThat(response).flatExtracting(LrdCourtVenueV2Response::getNames)
            .anySatisfy(name -> {
                assertThat(name.getType()).isEqualTo("SITE");
                assertThat(name.getLanguage()).isEqualTo("EN");
            });
    }

    @Test
    void getCourtVenuesBySearchStringV2WithAddressTypeAndLanguageFilters() {
        LrdCourtVenueV2Response[] response = search(
            "?search-string=Abe&search_address_types=MAILING&search_language_codes=EN"
        );

        assertV2ResponseIsPopulated(response);
        assertThat(response).flatExtracting(LrdCourtVenueV2Response::getAddresses)
            .anySatisfy(address -> {
                assertThat(address.getType()).isEqualTo("MAILING");
                assertThat(address.getLanguage()).isEqualTo("EN");
            });
    }

    private LrdCourtVenueV2Response[] search(String query) {
        return (LrdCourtVenueV2Response[]) lrdApiClient.retrieveResponseForGivenRequest(
            HttpStatus.OK, query, LrdCourtVenueV2Response[].class, PATH
        );
    }

    private void assertV2ResponseIsPopulated(LrdCourtVenueV2Response[] response) {
        assertNotNull(response);
        assertThat(response).isNotEmpty();
        assertThat(response).allSatisfy(venue -> {
            assertThat(venue.getMrdVenueId()).isNotBlank();
            assertThat(venue.getCourtStatusCode()).isEqualToIgnoringCase("OPEN");
            assertThat(venue.getCourtUse()).isNotNull();
            assertThat(venue.getNames()).isNotNull();
            assertThat(venue.getAddresses()).isNotNull();
            assertThat(venue.getContacts()).isNotNull();
            assertThat(venue.getReferenceCodes()).isNotNull();
            assertThat(venue.getUrls()).isNotNull();
        });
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
}
