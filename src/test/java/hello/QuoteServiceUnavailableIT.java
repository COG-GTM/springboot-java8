package hello;

import hello.model.Topic;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "quoter.url=http://127.0.0.1:1/unreachable")
class QuoteServiceUnavailableIT {

    @Autowired
    private TestRestTemplate http;

    @Test
    void applicationStillStartsAndServesRequests() {
        assertThat(http.getForObject("/topic", Topic[].class)).hasSize(3);
    }
}
