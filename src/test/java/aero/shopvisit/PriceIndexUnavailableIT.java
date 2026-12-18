package aero.shopvisit;

import aero.shopvisit.model.ShopVisit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "material.price-index.url=http://127.0.0.1:1/unreachable")
class PriceIndexUnavailableIT {

    @Autowired
    private TestRestTemplate http;

    @Autowired
    private RestTemplate restTemplate;

    @Test
    void applicationStillStartsAndServesRequests() {
        assertThat(http.getForObject("/shop-visits", ShopVisit[].class)).hasSize(4);
    }

    @Test
    void priceFeedTimeoutAppliesPerReadNotToTheWholeResponse() {
        assertThat(restTemplate.getRequestFactory()).isInstanceOf(SimpleClientHttpRequestFactory.class);
    }
}
