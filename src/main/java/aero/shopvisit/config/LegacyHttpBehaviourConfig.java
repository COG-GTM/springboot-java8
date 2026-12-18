package aero.shopvisit.config;

import com.fasterxml.jackson.databind.util.StdDateFormat;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.boot.autoconfigure.jackson.JacksonProperties;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcRegistrations;
import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.web.servlet.error.DefaultErrorAttributes;
import org.springframework.boot.web.servlet.error.ErrorAttributes;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.filter.OrderedHiddenHttpMethodFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.util.unit.DataSize;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.util.UrlPathHelper;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Keeps the HTTP contract recorded on Spring Boot 2.0 (see parity/baseline) on newer Boot lines.
 */
@Configuration
public class LegacyHttpBehaviourConfig implements WebMvcConfigurer {

    /**
     * Spring 6 no longer matches {@code /shop-visits/} to {@code /shop-visits} (decision d-trailing-slash).
     * When nothing matches a lookup path ending in {@code /}, retry it without that slash, as Boot 2.0's
     * trailing-slash match did for every route and method. The lookup path is already cleaned by MVC, so
     * {@code /shop-visits//} and {@code /shop-visits/;v=1} route as on Boot 2.0 too. Replaces the deprecated
     * {@code PathMatchConfigurer.setUseTrailingSlashMatch}, which Spring 7 removes.
     */
    @Bean
    public WebMvcRegistrations trailingSlashMatchRegistrations() {
        return new WebMvcRegistrations() {
            @Override
            public RequestMappingHandlerMapping getRequestMappingHandlerMapping() {
                return new RequestMappingHandlerMapping() {
                    @Override
                    protected HandlerMethod lookupHandlerMethod(String lookupPath, HttpServletRequest request) throws Exception {
                        HandlerMethod handlerMethod = super.lookupHandlerMethod(lookupPath, request);
                        if (handlerMethod != null || lookupPath.length() < 2 || !lookupPath.endsWith("/")) {
                            return handlerMethod;
                        }
                        String withoutSlash = lookupPath.substring(0, lookupPath.length() - 1);
                        HttpServletRequest withoutSlashRequest = new HttpServletRequestWrapper(request) {
                            @Override
                            public Object getAttribute(String name) {
                                return UrlPathHelper.PATH_ATTRIBUTE.equals(name) ? withoutSlash : super.getAttribute(name);
                            }
                        };
                        return super.lookupHandlerMethod(withoutSlash, withoutSlashRequest);
                    }
                };
            }
        };
    }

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

    /**
     * Spring 6.1+ reports an unmatched path as {@link NoResourceFoundException} ("No static resource ...");
     * Boot 2.0 sent a bare 404, so the body said {@code No message available}.
     */
    @Bean
    public ErrorAttributes errorAttributes() {
        return new DefaultErrorAttributes() {
            @Override
            public Map<String, Object> getErrorAttributes(WebRequest webRequest, ErrorAttributeOptions options) {
                Map<String, Object> attributes = super.getErrorAttributes(webRequest, options);
                if (getError(webRequest) instanceof NoResourceFoundException && attributes.containsKey("message")) {
                    attributes.put("message", "No message available");
                }
                return attributes;
            }
        };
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
