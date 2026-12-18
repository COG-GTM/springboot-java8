package aero.shopvisit;

import aero.shopvisit.model.ShopVisit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Arrays;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Browser form POSTs that override the method to DELETE, on real Tomcat. */
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "material.price-index.url=http://127.0.0.1:1/api/price-index")
class CrossOriginFormIT {

    private static final String ALL_VISITS = "SV-24017,SV-24023,SV-24031,SV-24038";

    @Autowired
    private TestRestTemplate http;

    @LocalServerPort
    private int port;

    private final HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

    private HttpResponse<String> post(String path, String contentType, String header, String value) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", contentType)
                .POST(HttpRequest.BodyPublishers.ofString("_method=DELETE"));
        if (header != null) {
            request.header(header, value);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String shopVisitIds() {
        return Arrays.stream(http.getForObject("/shop-visits", ShopVisit[].class))
                .map(ShopVisit::getId).collect(Collectors.joining(","));
    }

    @Test
    void crossOriginFormDeleteIsRejectedAndTheVisitRemains() throws Exception {
        HttpResponse<String> response = post("/shop-visits/SV-24017", MediaType.APPLICATION_FORM_URLENCODED_VALUE,
                "Origin", "https://evil.example");

        assertThat(response.statusCode()).isEqualTo(HttpStatus.FORBIDDEN.value());
        assertThat(response.body()).contains("\"status\":403", "Cross-origin form submissions are not allowed");
        assertThat(shopVisitIds()).isEqualTo(ALL_VISITS);
    }

    @Test
    void crossOriginRefererAndQueryStringOverridesAreRejectedToo() throws Exception {
        assertThat(post("/shop-visits/SV-24017", MediaType.APPLICATION_FORM_URLENCODED_VALUE,
                "Referer", "https://evil.example/attack.html").statusCode()).isEqualTo(403);
        assertThat(post("/shop-visits/SV-24017?_method=DELETE", MediaType.TEXT_PLAIN_VALUE,
                "Origin", "https://evil.example").statusCode()).isEqualTo(403);
        assertThat(shopVisitIds()).isEqualTo(ALL_VISITS);
    }

    @Test
    @DirtiesContext
    void sameOriginFormDeleteStillWorks() throws Exception {
        HttpResponse<String> response = post("/shop-visits/SV-24017", MediaType.APPLICATION_FORM_URLENCODED_VALUE,
                "Origin", "http://localhost:" + port);

        assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(response.body()).isEmpty();
        assertThat(shopVisitIds()).isEqualTo("SV-24023,SV-24031,SV-24038");
    }

    @Test
    @DirtiesContext
    void sameOriginRefererFormDeleteStillWorks() throws Exception {
        HttpResponse<String> response = post("/shop-visits/SV-24017", MediaType.APPLICATION_FORM_URLENCODED_VALUE,
                "Referer", "http://localhost:" + port + "/");

        assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(shopVisitIds()).isEqualTo("SV-24023,SV-24031,SV-24038");
    }
}
