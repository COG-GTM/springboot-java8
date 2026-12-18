package aero.shopvisit;

import aero.shopvisit.model.PriceIndex;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.MockReset;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;

@ExtendWith(SpringExtension.class)
@SpringBootTest(properties = "material.price-index.url=http://price-index.test/api/price-index")
class ApplicationIT {

    // Not reset between tests: the startup call must still be visible whichever test runs first.
    @MockBean(reset = MockReset.NONE)
    private RestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ShopVisitQuotingApplication application;

    @Test
    void fetchesThePriceIndexFromTheConfiguredFeedOnStartup() {
        verify(restTemplate, atLeastOnce()).getForObject("http://price-index.test/api/price-index", PriceIndex.class);
    }

    @Test
    void seedsTheEngineRegistryWithSyntheticRows() {
        List<String> engines = jdbcTemplate.query("SELECT esn, engine_model FROM engines ORDER BY id",
                (rs, rowNum) -> rs.getString("esn") + " " + rs.getString("engine_model"));
        assertThat(engines).containsExactly("ESN-956201 CFM56-7B", "ESN-898114 LEAP-1A", "ESN-904377 GE90-115B",
                "ESN-912650 GEnx-1B", "ESN-956388 CFM56-7B");

        List<Long> ids = jdbcTemplate.queryForList("SELECT id FROM engines WHERE engine_model = ? ORDER BY id", Long.class, "CFM56-7B");
        assertThat(ids).hasSize(2).doesNotHaveDuplicates();
    }

    @Test
    void runnerIsRepeatableAndOnlyLogsEngineIds() throws Exception {
        Logger logger = (Logger) LoggerFactory.getLogger(ShopVisitQuotingApplication.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            application.run();
        } finally {
            logger.detachAppender(appender);
        }

        List<String> messages = appender.list.stream().map(ILoggingEvent::getFormattedMessage).collect(Collectors.toList());
        assertThat(messages).contains("Creating engine registry", "Registering 5 engines", "Querying engines by model");
        assertThat(messages.stream().filter(m -> m.matches("Found engine id=\\d+"))).hasSize(2);
        assertThat(String.join("\n", messages)).doesNotContain("ESN-");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM engines", Integer.class)).isEqualTo(5);
    }
}
