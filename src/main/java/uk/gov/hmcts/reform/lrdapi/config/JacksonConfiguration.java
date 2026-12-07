package uk.gov.hmcts.reform.lrdapi.config;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Targeted Jackson 3 tweaks for LRD DTOs. Avoid {@code spring.jackson.use-jackson2-defaults}
 * (disables {@code DETECT_PARAMETER_NAMES} and breaks idam {@code UserInfo} Feign decode).
 */
@Configuration
public class JacksonConfiguration {

    @Bean
    public JsonMapperBuilderCustomizer lrdJacksonCustomizer() {
        return JacksonMapperSupport::configure;
    }
}
