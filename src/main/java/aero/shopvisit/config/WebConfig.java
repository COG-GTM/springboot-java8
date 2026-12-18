package aero.shopvisit.config;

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
}
