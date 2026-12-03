package uk.gov.hmcts.reform.lrdapi;

import net.serenitybdd.annotations.WithTag;
import net.serenitybdd.annotations.WithTags;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import tools.jackson.databind.json.JsonMapper;
import uk.gov.hmcts.reform.lrdapi.config.JacksonMapperSupport;
import uk.gov.hmcts.reform.lrdapi.util.TestApplicationServer;
import uk.gov.hmcts.reform.lrdapi.wiremock.WireMockContextInitializer;

@ExtendWith(SpringExtension.class)
@SpringBootTest(classes = LrdApiApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {"spring.config.location=classpath:application-test.yml"})
@ContextConfiguration(initializers = WireMockContextInitializer.class)
@WithTags({@WithTag("testType:Integration")})
public abstract class SpringBootIntegrationTest {

    @LocalServerPort
    protected int port;

    @Autowired
    protected TestApplicationServer testApplicationServer;

    /**
     * Same Jackson 3 settings as {@link uk.gov.hmcts.reform.lrdapi.config.JacksonConfiguration}.
     */
    public static JsonMapper getObjectMapper() {
        return JacksonMapperSupport.createJsonMapper();
    }
}
