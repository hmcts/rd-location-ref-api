package uk.gov.hmcts.reform.lrdapi.security;

import io.restassured.specification.RequestSpecification;
import net.serenitybdd.rest.SerenityRest;
import org.springframework.http.HttpHeaders;
import uk.gov.hmcts.reform.lrdapi.LrdAuthorizationEnabledIntegrationTest;

import java.util.LinkedHashMap;
import java.util.Map;

public class BaseSecurityIntegrationTest extends LrdAuthorizationEnabledIntegrationTest {

    protected static final String VALID_ISSUER_1 = "http://localhost:5062/o";
    protected static final String VALID_ISSUER_2 = "https://secondary-idam.platform.hmcts.net";
    protected static final String ROGUE_ISSUER = "https://rogue-issuer.com";

    protected static final String REGIONS_URL = "/refdata/location/regions";

    protected RequestSpecification jwtRequest(
            String issuer,
            boolean expired) {
        return SerenityRest.given()
            .baseUri(testApplicationServer.getBaseUrl())
            .headers(toHeaderMap(getHttpHeaders(issuer, expired, null, "lrd-admin")));
    }

    private static Map<String, String> toHeaderMap(HttpHeaders headers) {
        Map<String, String> map = new LinkedHashMap<>();
        headers.forEach((name, values) -> {
            if (values != null && !values.isEmpty()) {
                map.put(name, values.get(0));
            }
        });
        return map;
    }

    protected RequestSpecification unexpiredJwt(String issuer) {
        return jwtRequest(issuer, false);
    }

    protected RequestSpecification expiredJwt(String issuer) {
        return jwtRequest(issuer, true);
    }
}
