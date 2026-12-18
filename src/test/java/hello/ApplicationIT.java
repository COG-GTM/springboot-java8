package hello;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import hello.model.Quote;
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
@SpringBootTest(properties = "quoter.url=http://quoter.test/api/random")
class ApplicationIT {

    // Not reset between tests: the startup call must still be visible whichever test runs first.
    @MockBean(reset = MockReset.NONE)
    private RestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Application application;

    @Test
    void fetchesAQuoteFromTheConfiguredQuoterOnStartup() {
        verify(restTemplate, atLeastOnce()).getForObject("http://quoter.test/api/random", Quote.class);
    }

    @Test
    void seedsTheCustomersTableWithSyntheticRows() {
        List<String> names = jdbcTemplate.query("SELECT first_name, last_name FROM customers ORDER BY id",
                (rs, rowNum) -> rs.getString("first_name") + " " + rs.getString("last_name"));
        assertThat(names).containsExactly("Sam Fixture", "Alex Placeholder", "Sam Mockford", "Jordan Sample");

        List<Long> ids = jdbcTemplate.queryForList("SELECT id FROM customers WHERE first_name = ? ORDER BY id", Long.class, "Sam");
        assertThat(ids).hasSize(2).doesNotHaveDuplicates();
    }

    @Test
    void runnerIsRepeatableAndOnlyLogsCustomerIds() throws Exception {
        Logger logger = (Logger) LoggerFactory.getLogger(Application.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            application.run();
        } finally {
            logger.detachAppender(appender);
        }

        List<String> messages = appender.list.stream().map(ILoggingEvent::getFormattedMessage).collect(Collectors.toList());
        assertThat(messages).contains("Creating tables", "Inserting 4 customer records", "Querying for customer records by first name");
        assertThat(messages.stream().filter(m -> m.matches("Found customer id=\\d+"))).hasSize(2);
        assertThat(String.join("\n", messages)).doesNotContain("Fixture", "Mockford", "Placeholder", "Sample", "Sam");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM customers", Integer.class)).isEqualTo(4);
    }
}
