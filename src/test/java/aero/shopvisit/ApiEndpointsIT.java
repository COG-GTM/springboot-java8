package aero.shopvisit;

import aero.shopvisit.controller.ExpectedReports;
import aero.shopvisit.model.ShopVisit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "material.price-index.url=http://127.0.0.1:1/api/price-index")
class ApiEndpointsIT {

    private static final List<String> SEED_IDS = Arrays.asList("SV-24017", "SV-24023", "SV-24031", "SV-24038");

    @Autowired
    private TestRestTemplate http;

    private List<String> shopVisitIds(String path) {
        ShopVisit[] visits = http.getForObject(path, ShopVisit[].class);
        return Arrays.stream(visits).map(ShopVisit::getId).collect(Collectors.toList());
    }

    @Test
    void greeting() {
        ResponseEntity<Map> response = http.getForEntity("/greeting?name=Planner", Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_JSON)).isTrue();
        assertThat(response.getBody().get("content")).isEqualTo("Welcome to the shop-visit quoting desk, Planner.");
    }

    @Test
    void shopVisitQueries() {
        assertThat(shopVisitIds("/shop-visits")).isEqualTo(SEED_IDS);
        assertThat(shopVisitIds("/shop-visits/quote-above/6000000")).containsExactly("SV-24023", "SV-24031");
        ShopVisit ge90 = http.getForObject("/shop-visits/SV-24031", ShopVisit.class);
        assertThat(ge90.getEngineModel()).isEqualTo("GE90-115B");
        assertThat(ge90.getOperator()).isEqualTo("Fabrikam Cargo");
        assertThat(ge90.getQuoteUsd()).isEqualTo(9280000L);
    }

    @Test
    void collectionAlsoAnswersWithTrailingSlash() {
        assertThat(shopVisitIds("/shop-visits/")).isEqualTo(SEED_IDS);
    }

    @Test
    @DirtiesContext
    void rankingIsPersistentBecauseItSortsTheQuoteBook() {
        assertThat(shopVisitIds("/shop-visits/ranked")).containsExactly("SV-24031", "SV-24023", "SV-24038", "SV-24017");
        assertThat(shopVisitIds("/shop-visits")).containsExactly("SV-24031", "SV-24023", "SV-24038", "SV-24017");
    }

    @Test
    @DirtiesContext
    void quoteLifecycle() {
        ShopVisit added = new ShopVisit("SV-24045", "ESN-900001", "LEAP-1B", "Northwind Regional", "Performance restoration", 5100000L, 70);
        assertThat(http.postForEntity("/shop-visits", added, Void.class).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(shopVisitIds("/shop-visits")).containsExactly("SV-24017", "SV-24023", "SV-24031", "SV-24038", "SV-24045");

        ShopVisit requoted = new ShopVisit("SV-24045", "ESN-900001", "LEAP-1B", "Northwind Regional", "LLP replacement", 6900000L, 80);
        ResponseEntity<Void> put = http.exchange("/shop-visits/SV-24045", HttpMethod.PUT, new HttpEntity<>(requoted), Void.class);
        assertThat(put.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(http.getForObject("/shop-visits/SV-24045", ShopVisit.class).getQuoteUsd()).isEqualTo(6900000L);

        ResponseEntity<Void> delete = http.exchange("/shop-visits/SV-24045", HttpMethod.DELETE, null, Void.class);
        assertThat(delete.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(shopVisitIds("/shop-visits")).isEqualTo(SEED_IDS);
    }

    @Test
    void unknownShopVisitIsAServerErrorWithTheDefaultErrorBody() {
        ResponseEntity<Map> response = http.getForEntity("/shop-visits/SV-00000", Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody())
                .containsEntry("status", 500)
                .containsEntry("error", "Internal Server Error")
                .containsEntry("message", "No value present")
                .containsEntry("path", "/shop-visits/SV-00000");
        assertThat((String) response.getBody().get("timestamp")).matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{3}\\+0000");
    }

    @Test
    void nonNumericThresholdIsABadRequest() {
        ResponseEntity<Map> response = http.getForEntity("/shop-visits/quote-above/lots", Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsEntry("error", "Bad Request").containsEntry("path", "/shop-visits/quote-above/lots");
    }

    @Test
    void unknownPathIsNotFound() {
        ResponseEntity<Map> response = http.getForEntity("/no/such/path", Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).containsEntry("error", "Not Found").containsEntry("path", "/no/such/path");
    }

    @Test
    void nonJsonPostIsUnsupportedMediaType() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.TEXT_PLAIN);
        ResponseEntity<Map> response = http.postForEntity("/shop-visits", new HttpEntity<>("SV-24045", headers), Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @Test
    void textReports() {
        ResponseEntity<String> summary = http.getForEntity("/reports/quote-summary", String.class);
        assertThat(summary.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(summary.getHeaders().getContentType().isCompatibleWith(MediaType.TEXT_PLAIN)).isTrue();
        assertThat(summary.getBody()).isEqualTo(ExpectedReports.QUOTE_SUMMARY);

        assertThat(http.getForObject("/reports/tat-clock", String.class)).matches(ExpectedReports.TAT_CLOCK_PATTERN);
        assertThat(http.getForObject("/reports/shop-documents", String.class)).endsWith(ExpectedReports.FINDINGS);
    }

    @Test
    void servesTheQuotingPageAtTheRoot() {
        ResponseEntity<String> response = http.getForEntity("/", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType().isCompatibleWith(MediaType.TEXT_HTML)).isTrue();
        assertThat(response.getBody()).contains("<title>Shop Visit Quoting | GE Aerospace</title>", "#00003D");
    }
}
