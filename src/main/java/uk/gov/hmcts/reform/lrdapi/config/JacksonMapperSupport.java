package uk.gov.hmcts.reform.lrdapi.config;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.cfg.ConstructorDetector;
import tools.jackson.databind.json.JsonMapper;

/**
 * Shared Jackson 3 settings for MVC and tests so golden round trips use the same mapper generation.
 */
public final class JacksonMapperSupport {

    private JacksonMapperSupport() {
    }

    public static JsonMapper.Builder configure(JsonMapper.Builder builder) {
        return builder
            .disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
            .constructorDetector(
                ConstructorDetector.DEFAULT.withAllowImplicitWithDefaultConstructor(false));
    }

    public static JsonMapper createJsonMapper() {
        return configure(JsonMapper.builder()).build();
    }
}
