package uk.gov.hmcts.reform.lrdapi;

import net.serenitybdd.annotations.WithTag;
import net.serenitybdd.annotations.WithTags;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import uk.gov.hmcts.reform.lib.util.serenity5.SerenityTest;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.util.ToggleEnable;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SerenityTest
@SpringBootTest
@WithTags({@WithTag("testType:Functional")})
@ActiveProfiles("functional")
class RetrieveCourtVenueDetailsV2FunctionalTest extends AuthorizationFunctionalTest {
    public static final String mapKey2 = "LrdCourtVenueV2Controller.retrieveCourtVenues";
    private static final String path = "/v2/court-venues";

    @Test
    @ToggleEnable(mapKey = mapKey2, withFeature = true)
    void shouldRetrieveCourtVenuesV2_WithStatusCode_200() {
        final var response = (LrdCourtVenueV2Response[])
            lrdApiClient.retrieveResponseForGivenRequest(HttpStatus.OK, null,
                                                         LrdCourtVenueV2Response[].class,
                                                         path);
        assertThat(response).isNotNull();
        assertThat(Arrays.stream(response)
                       .map(LrdCourtVenueV2Response::getMrdVenueId))
            .allMatch(mrdVenueId -> mrdVenueId != null && !mrdVenueId.isBlank());
        assertThat(Arrays.stream(response)
                       .map(LrdCourtVenueV2Response::getCourtStatusCode))
            .allMatch(status -> "OPEN".equalsIgnoreCase(status));
        Arrays.stream(response).forEach(venue -> {
            assertNotNull(venue.getCourtUse());
            assertNotNull(venue.getNames());
            assertNotNull(venue.getAddresses());
            assertNotNull(venue.getContacts());
            assertNotNull(venue.getReferenceCodes());
            assertNotNull(venue.getUrls());
        });
    }

    @Test
    @ToggleEnable(mapKey = mapKey2, withFeature = true)
    void shouldRetrieveCourtVenuesV2_ByEpimsId_WithStatusCode_200() {
        final var response = (LrdCourtVenueV2Response[])
            lrdApiClient.retrieveResponseForGivenRequest(HttpStatus.OK, "?epims_ids=815833",
                                                         LrdCourtVenueV2Response[].class,
                                                         path);

        assertThat(response).isNotEmpty();
        assertThat(Arrays.stream(response)
                       .map(LrdCourtVenueV2Response::getEpimsId))
            .allMatch("815833"::equals);
    }
}
