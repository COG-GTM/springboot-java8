package aero.shopvisit;

import aero.shopvisit.model.ShopVisit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.annotation.DirtiesContext;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Boot 2.0 HTTP behaviour restored on newer Boot lines, and the form body cap that comes with it. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "material.price-index.url=http://127.0.0.1:1/api/price-index")
class LegacyHttpBehaviourIT {

    private static final String OVERSIZED_FORM = "_method=DELETE&padding=" + "a".repeat(32 * 1024);

    @Autowired
    private TestRestTemplate http;

    @LocalServerPort
    private int port;

    private final HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

    private HttpResponse<String> formDelete(HttpRequest.BodyPublisher body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/shop-visits/SV-24017"))
                .header("Content-Type", MediaType.APPLICATION_FORM_URLENCODED_VALUE)
                .method("DELETE", body)
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> formPost(HttpRequest.BodyPublisher body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/shop-visits/SV-24017"))
                .header("Content-Type", MediaType.APPLICATION_FORM_URLENCODED_VALUE)
                .POST(body)
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private String shopVisitIds() {
        return Arrays.stream(http.getForObject("/shop-visits", ShopVisit[].class))
                .map(ShopVisit::getId).collect(Collectors.joining(","));
    }

    @Test
    void jsonResponsesDeclareUtf8() {
        ResponseEntity<String> response = http.getForEntity("/shop-visits", String.class);
        assertThat(response.getHeaders().getContentType()).hasToString("application/json;charset=UTF-8");
    }

    @Test
    void repeatedSlashesStillRoute() throws Exception {
        URI uri = URI.create("http://localhost:" + port + "/shop-visits//SV-24031");
        HttpResponse<String> response = client.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"engineModel\":\"GE90-115B\"");
    }

    @Test
    void trailingSlashRoutesLikeBoot20OnEveryMapping() throws Exception {
        for (String path : new String[] {"/shop-visits//", "/shop-visits/;v=1"}) {
            URI uri = URI.create("http://localhost:" + port + path);
            HttpResponse<String> response = client.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).as(path).isEqualTo(200);
            assertThat(response.body()).as(path).startsWith("[{\"id\":\"SV-24017\"");
        }

        ResponseEntity<String> item = http.getForEntity("/shop-visits/SV-24031/", String.class);
        assertThat(item.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(item.getBody()).contains("\"engineModel\":\"GE90-115B\"");

        ResponseEntity<String> missing = http.getForEntity("/shop-visits/SV-00000/", String.class);
        assertThat(missing.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(missing.getBody()).contains("\"path\":\"/shop-visits/SV-00000/\"");
    }

    @Test
    @DirtiesContext
    void trailingSlashWritesReachTheWriteHandlers() {
        ShopVisit added = new ShopVisit("SV-24045", "ESN-900001", "LEAP-1B", "Northwind Regional", "Performance restoration", 5100000L, 70);
        assertThat(http.postForEntity("/shop-visits/", added, Void.class).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(shopVisitIds()).isEqualTo("SV-24017,SV-24023,SV-24031,SV-24038,SV-24045");

        ShopVisit requoted = new ShopVisit("SV-24045", "ESN-900001", "LEAP-1B", "Northwind Regional", "LLP replacement", 6900000L, 80);
        ResponseEntity<Void> put = http.exchange("/shop-visits/SV-24045/", HttpMethod.PUT, new HttpEntity<>(requoted), Void.class);
        assertThat(put.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(http.getForObject("/shop-visits/SV-24045", ShopVisit.class).getQuoteUsd()).isEqualTo(6900000L);

        ResponseEntity<Void> delete = http.exchange("/shop-visits/SV-24045/", HttpMethod.DELETE, null, Void.class);
        assertThat(delete.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(shopVisitIds()).isEqualTo("SV-24017,SV-24023,SV-24031,SV-24038");
    }

    @Test
    @DirtiesContext
    void htmlFormCanOverrideTheMethodToDelete() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        ResponseEntity<String> response = http.postForEntity("/shop-visits/SV-24017", new HttpEntity<>("_method=DELETE", headers), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNull();
        assertThat(shopVisitIds()).isEqualTo("SV-24023,SV-24031,SV-24038");
    }

    @Test
    void oversizedFormDeleteIsRejectedBeforeItIsBuffered() throws Exception {
        HttpResponse<String> response = formDelete(HttpRequest.BodyPublishers.ofString(OVERSIZED_FORM));

        assertThat(response.statusCode()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE.value());
        assertThat(response.body()).contains("\"status\":413", "Form body exceeds the limit of 16384 bytes");
        assertThat(shopVisitIds()).isEqualTo("SV-24017,SV-24023,SV-24031,SV-24038");
    }

    @Test
    void oversizedChunkedFormDeleteIsRejectedToo() throws Exception {
        byte[] body = OVERSIZED_FORM.getBytes(StandardCharsets.US_ASCII);
        HttpResponse<String> response = formDelete(HttpRequest.BodyPublishers.ofInputStream(() -> new ByteArrayInputStream(body)));

        assertThat(response.statusCode()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE.value());
        assertThat(shopVisitIds()).isEqualTo("SV-24017,SV-24023,SV-24031,SV-24038");
    }

    @Test
    void oversizedMethodOverrideIsRejected() throws Exception {
        HttpResponse<String> response = formPost(HttpRequest.BodyPublishers.ofString(OVERSIZED_FORM));

        assertThat(response.statusCode()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE.value());
        assertThat(shopVisitIds()).isEqualTo("SV-24017,SV-24023,SV-24031,SV-24038");
    }

    @Test
    void chunkedMethodOverrideMustDeclareItsLength() throws Exception {
        for (String form : new String[] {"_method=DELETE", OVERSIZED_FORM}) {
            byte[] body = form.getBytes(StandardCharsets.US_ASCII);
            HttpResponse<String> response = formPost(HttpRequest.BodyPublishers.ofInputStream(() -> new ByteArrayInputStream(body)));

            assertThat(response.statusCode()).isEqualTo(HttpStatus.LENGTH_REQUIRED.value());
        }
        assertThat(shopVisitIds()).isEqualTo("SV-24017,SV-24023,SV-24031,SV-24038");
    }

    @Test
    @DirtiesContext
    void smallFormDeleteStillWorks() throws Exception {
        HttpResponse<String> response = formDelete(HttpRequest.BodyPublishers.ofString("reason=withdrawn"));

        assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(shopVisitIds()).isEqualTo("SV-24023,SV-24031,SV-24038");
    }
}
