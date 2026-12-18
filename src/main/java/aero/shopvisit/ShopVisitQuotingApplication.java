package aero.shopvisit;

import aero.shopvisit.model.Engine;
import aero.shopvisit.model.PriceIndex;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;

@SpringBootApplication
public class ShopVisitQuotingApplication implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ShopVisitQuotingApplication.class);
    private static final Duration FEED_TIMEOUT = Duration.ofSeconds(5);

    public static void main(String[] args) {
        SpringApplication.run(ShopVisitQuotingApplication.class, args);
    }

    @Value("${material.price-index.url:http://localhost:8089/api/price-index}")
    String priceIndexUrl;

    @Bean
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        // Boot 3.4+ would pick the JDK HttpClient, whose read timeout covers the whole response; keep per-read.
        return builder.requestFactoryBuilder(ClientHttpRequestFactoryBuilder.simple())
                .connectTimeout(FEED_TIMEOUT)
                .readTimeout(FEED_TIMEOUT)
                .build();
    }

    @Bean
    public CommandLineRunner loadPriceIndex(RestTemplate restTemplate) {
        return args -> {
            try {
                PriceIndex priceIndex = restTemplate.getForObject(priceIndexUrl, PriceIndex.class);
                if (priceIndex == null) {
                    log.warn("Material price index unavailable: empty response");
                } else {
                    log.info("Loaded material price index: {}", priceIndex);
                }
            } catch (RestClientException | IllegalArgumentException e) {
                log.warn("Material price index unavailable: {}", e.getClass().getSimpleName());
            }
        };
    }

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) {
        log.info("Creating engine registry");

        jdbcTemplate.execute("DROP TABLE engines IF EXISTS");
        jdbcTemplate.execute("CREATE TABLE engines(id SERIAL, esn VARCHAR(32), engine_model VARCHAR(32))");

        // Synthetic engine serial numbers, "ESN model" pairs split into rows
        List<Object[]> engines = Stream.of(
                "ESN-956201 CFM56-7B", "ESN-898114 LEAP-1A", "ESN-904377 GE90-115B",
                "ESN-912650 GEnx-1B", "ESN-956388 CFM56-7B")
                .map(line -> (Object[]) line.split(" "))
                .toList();

        log.info("Registering {} engines", engines.size());
        jdbcTemplate.batchUpdate("INSERT INTO engines(esn, engine_model) VALUES (?,?)", engines);

        log.info("Querying engines by model");
        jdbcTemplate.query(
                "SELECT id, esn, engine_model FROM engines WHERE engine_model = ?",
                (rs, rowNum) -> new Engine(rs.getLong("id"), rs.getString("esn"), rs.getString("engine_model")),
                "CFM56-7B"
        ).forEach(engine -> log.info("Found engine id={}", engine.getId()));
    }
}
