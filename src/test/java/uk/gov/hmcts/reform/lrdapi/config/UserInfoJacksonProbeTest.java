package uk.gov.hmcts.reform.lrdapi.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;
import uk.gov.hmcts.reform.idam.client.models.UserInfo;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the Feign/IDAM auth path: Boot JsonMapper must deserialize idam-java-client UserInfo.
 * {@code spring.jackson.use-jackson2-defaults=true} breaks this via DETECT_PARAMETER_NAMES off.
 */
class UserInfoJacksonProbeTest {

    private static final String JSON = """
        {"sub":"a","uid":"b","name":"n","given_name":"g","family_name":"f","roles":["r1"]}
        """;

    @Test
    void bareAndLrdMappersCanReadUserInfo() {
        UserInfo bare = assertDoesNotThrow(() -> JsonMapper.builder().build().readValue(JSON, UserInfo.class));
        assertEquals("a", bare.getSub());
        assertEquals("g", bare.getGivenName());

        UserInfo lrd = assertDoesNotThrow(
            () -> JacksonMapperSupport.createJsonMapper().readValue(JSON, UserInfo.class));
        assertEquals("a", lrd.getSub());
    }

    @Test
    void configureForJackson2BreaksUserInfoBecauseParameterNamesDisabled() {
        JsonMapper jackson2Defaults = JsonMapper.builder().configureForJackson2().build();
        assertTrue(jackson2Defaults.isEnabled(MapperFeature.ALLOW_FINAL_FIELDS_AS_MUTATORS));
        Exception ex = assertThrows(Exception.class, () -> jackson2Defaults.readValue(JSON, UserInfo.class));
        assertTrue(ex.getMessage().contains("UserInfo"));
    }

    @SpringBootTest(classes = {JacksonAutoConfiguration.class, JacksonConfiguration.class})
    @TestPropertySource(properties = "spring.jackson.date-format=yyyy-MM-dd")
    static class BootMapperWithoutJackson2DefaultsTest {

        @Autowired
        private JsonMapper jsonMapper;

        @Test
        void bootMapperCanReadUserInfo() {
            UserInfo userInfo = assertDoesNotThrow(() -> jsonMapper.readValue(JSON, UserInfo.class));
            assertEquals("a", userInfo.getSub());
            assertEquals("g", userInfo.getGivenName());
        }
    }
}
