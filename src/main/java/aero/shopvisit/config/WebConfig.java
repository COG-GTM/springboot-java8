package aero.shopvisit.config;

import com.fasterxml.jackson.databind.util.StdDateFormat;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring Framework 6 stopped matching "/shop-visits/" to "/shop-visits" by default. Clients of the
 * Java 8 build relied on it, so it is switched back on until they move to the canonical paths.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    @SuppressWarnings("deprecation")
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.setUseTrailingSlashMatch(true);
    }

    /** Jackson 2.11+ writes the error timestamp offset as "+00:00"; the Java 8 build wrote "+0000". */
    @Bean
    public Jackson2ObjectMapperBuilderCustomizer legacyTimestampOffset() {
        return builder -> builder.dateFormat(new StdDateFormat().withColonInTimeZone(false));
    }
}
