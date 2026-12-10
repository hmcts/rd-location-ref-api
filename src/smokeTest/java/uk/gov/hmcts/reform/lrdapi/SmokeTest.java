package uk.gov.hmcts.reform.lrdapi;


import io.restassured.response.Response;
import lombok.extern.slf4j.Slf4j;
import net.serenitybdd.annotations.WithTag;
import net.serenitybdd.annotations.WithTags;
import net.serenitybdd.rest.SerenityRest;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpHeaders.CONTENT_TYPE;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@WithTags({@WithTag("testType:Smoke")})
@Slf4j

class SmokeTest {
    // use this when testing locally - replace the below content with this line
    private final String targetInstance =
        StringUtils.defaultIfBlank(
            System.getenv("TEST_URL"),
            "http://localhost:8099"
        );

    @Test
    void test_should_prove_app_is_running_and_healthy() {
        // local test
        /*SerenityRest.proxy("proxyout.reform.hmcts.net", 8080);
        RestAssured.proxy("proxyout.reform.hmcts.net", 8080);*/
        SerenityRest.useRelaxedHTTPSValidation();

        Response response = SerenityRest
            .given().log().all()
            .baseUri(targetInstance)
            .relaxedHTTPSValidation()
            .header(CONTENT_TYPE, APPLICATION_JSON_VALUE)
            .get("/")
            .andReturn();
        log.info("Response::" + response);
        if (null != response && response.statusCode() == 200) {
            log.info("Response::" + response.body().asString());
            assertThat(response.body().asString())
                .contains("Welcome to the Location Ref Data API");

        } else {
            int status = response == null ? -1 : response.statusCode();
            String body = response == null ? "<null response>" : response.body().asString();
            Assertions.fail("Smoke health check failed: status=" + status + ", body=" + body);
        }
    }
}
