package aero.shopvisit.config;

import com.fasterxml.jackson.databind.util.StdDateFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.boot.autoconfigure.jackson.JacksonProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.filter.OrderedHiddenHttpMethodFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.util.unit.DataSize;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Keeps the HTTP contract recorded on Spring Boot 2.0 (see parity/baseline) on newer Boot lines.
 */
@Configuration
public class LegacyHttpBehaviourConfig implements WebMvcConfigurer {

    /** Spring 5.2+ writes plain {@code application/json}; Boot 2.0 clients received {@code charset=UTF-8}. */
    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        converters.stream()
                .filter(MappingJackson2HttpMessageConverter.class::isInstance)
                .map(MappingJackson2HttpMessageConverter.class::cast)
                .forEach(converter -> converter.setDefaultCharset(StandardCharsets.UTF_8));
    }

    /**
     * Jackson 2.11+ writes {@code +00:00}; the error {@code timestamp} contract is {@code +0000}.
     * An explicit {@code spring.jackson.date-format} still wins.
     */
    @Bean
    public Jackson2ObjectMapperBuilderCustomizer timestampWithoutOffsetColon(JacksonProperties jacksonProperties) {
        return builder -> {
            if (jacksonProperties.getDateFormat() == null) {
                builder.dateFormat(new StdDateFormat().withColonInTimeZone(false));
            }
        };
    }

    /** Runs before HiddenHttpMethodFilter, so a POST carrying _method is capped as the POST it arrived as. */
    @Bean
    public FilterRegistrationBean<FormBodyLimitFilter> formBodyLimitFilter(
            @Value("${shopvisit.form-body.max-size:16KB}") DataSize maxSize) {
        FilterRegistrationBean<FormBodyLimitFilter> registration =
                new FilterRegistrationBean<>(new FormBodyLimitFilter(maxSize.toBytes()));
        registration.setOrder(OrderedHiddenHttpMethodFilter.DEFAULT_ORDER - 50);
        return registration;
    }

    /** Runs first, before FormBodyLimitFilter and HiddenHttpMethodFilter, so a cross-origin form is refused unread. */
    @Bean
    public FilterRegistrationBean<SameOriginFormFilter> sameOriginFormFilter(
            @Value("${shopvisit.allowed-origins:}") List<String> allowedOrigins) {
        FilterRegistrationBean<SameOriginFormFilter> registration =
                new FilterRegistrationBean<>(new SameOriginFormFilter(allowedOrigins));
        registration.setOrder(OrderedHiddenHttpMethodFilter.DEFAULT_ORDER - 75);
        return registration;
    }
}
