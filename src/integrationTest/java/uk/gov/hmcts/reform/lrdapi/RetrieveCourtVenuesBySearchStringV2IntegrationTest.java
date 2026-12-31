package uk.gov.hmcts.reform.lrdapi;

import com.fasterxml.jackson.core.JsonProcessingException;
import net.serenitybdd.annotations.WithTag;
import net.serenitybdd.annotations.WithTags;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@WithTags({@WithTag("testType:Integration")})
class RetrieveCourtVenuesBySearchStringV2IntegrationTest extends LrdAuthorizationEnabledIntegrationTest {

    private static final String PATHV2 = "/v2/court-venues/venue-search";

    @Test
    void returnsMappedVenueDetailsForPartialNameSearch() throws JsonProcessingException {
        List<LrdCourtVenueV2Response> response = search("?search-string=Abe");

        assertThat(response).extracting(LrdCourtVenueV2Response::getMrdVenueId).contains("MRD-123456789");
        LrdCourtVenueV2Response venue = response.stream()
            .filter(item -> "MRD-123456789".equals(item.getMrdVenueId()))
            .findFirst().orElseThrow();
        assertThat(venue.getNames()).anyMatch(name -> "Aberdeen Tribunal Hearing Centre 7".equals(name.getNameValue()));
        assertThat(venue.getAddresses()).anyMatch(address -> address.getAddressValue().contains("ABERDEEN"));
        assertThat(venue.getContacts()).isNotEmpty();
        assertThat(venue.getCourtUse()).contains("HEARING");
        assertThat(venue.getReferenceCodes()).isNotEmpty();
        assertThat(venue.getUrls()).isNotEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"deen", "berd"})
    void matchesSearchTextInsideVenueName(String searchText) throws JsonProcessingException {
        List<LrdCourtVenueV2Response> response = search("?search-string=" + searchText);

        assertThat(response).extracting(LrdCourtVenueV2Response::getMrdVenueId).contains("MRD-123456789");
    }

    @Test
    void filtersByNameTypeAndLanguage() throws JsonProcessingException {
        List<LrdCourtVenueV2Response> response = search(
            "?search-string=Caerdydd&search_name_types=COURT&search_language_codes=CY"
        );

        assertThat(response).extracting(LrdCourtVenueV2Response::getMrdVenueId).contains("MRD-123456789");
        LrdCourtVenueV2Response venue = response.stream()
            .filter(item -> "MRD-123456789".equals(item.getMrdVenueId()))
            .findFirst().orElseThrow();
        assertThat(venue.getNames()).anyMatch(name -> "CY".equals(name.getLanguage())
            && "COURT".equals(name.getType()));
    }

    @Test
    void filtersByAddressTypeAndSearchesAddressText() throws JsonProcessingException {
        List<LrdCourtVenueV2Response> response = search(
            "?search-string=AB7&search_address_types=MAILING&search_language_codes=EN"
        );

        assertThat(response).extracting(LrdCourtVenueV2Response::getMrdVenueId).contains("MRD-123456789");
        assertThat(response.stream()
            .filter(item -> "MRD-123456789".equals(item.getMrdVenueId()))
            .findFirst().orElseThrow().getAddresses())
            .allMatch(address -> "MAILING".equals(address.getType()));
    }

    @Test
    void appliesServiceLocationAndUseMappingFilters() throws JsonProcessingException {
        List<LrdCourtVenueV2Response> response = search(
            "?search-string=Abe&service_codes=AAA6&location_type=CTSC&use_mapping_codes=HEARING"
        );

        assertThat(response).isNotEmpty();
        assertThat(response).extracting(LrdCourtVenueV2Response::getServiceCode).containsOnly("AAA6");
        assertThat(response).extracting(LrdCourtVenueV2Response::getLocationType).containsOnly("CTSC");
        assertThat(response.stream().flatMap(venue -> venue.getCourtUse().stream()))
            .contains("HEARING");
    }

    private List<LrdCourtVenueV2Response> search(String query) throws JsonProcessingException {
        final var response = (List<LrdCourtVenueV2Response>) lrdApiClient.retrieveCourtVenueV2ResponseForGivenRequest(
            query, LrdCourtVenueV2Response[].class, PATHV2
        );
        assertThat(response)
            .as("V2 venue search response for %s (HTTP error responses are returned as a map)", query)
            .isInstanceOf(List.class);
        return (List<LrdCourtVenueV2Response>) response;
    }
}
