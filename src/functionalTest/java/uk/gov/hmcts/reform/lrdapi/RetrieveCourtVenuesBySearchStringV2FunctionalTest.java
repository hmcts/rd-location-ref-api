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

    @ParameterizedTest
    @CsvSource({
        "?search-string=Abe, Abe",
        "?search-string=court, court",
        "?search-string=Abe&search_name_types=COURT&search_language_codes=EN, Abe",
        "?search-string=Abe&search_address_types=MAILING&search_language_codes=EN, Abe"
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
                "?search-string=court&use_mapping_codes=HEARING%24",
                ErrorResponse.class,
                PATH
            );

        assertNotNull(response);
        assertEquals(INVALID_REQUEST_EXCEPTION.getErrorMessage(), response.getErrorMessage());
        assertEquals(INVALID_USE_MAPPING_CODES, response.getErrorDescription());
    }
}
