package uk.gov.hmcts.reform.lrdapi.config;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Preserve Boot 3 / Jackson 2 constructor and primitive defaults under Jackson 3.
 */
@Configuration
public class JacksonConfiguration {

    @Bean
    public JsonMapperBuilderCustomizer lrdJacksonCustomizer() {
        return JacksonMapperSupport::configure;
    }
}
