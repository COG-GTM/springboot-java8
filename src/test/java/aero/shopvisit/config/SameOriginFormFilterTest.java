package aero.shopvisit.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SameOriginFormFilterTest {

    private static final String FORM = "application/x-www-form-urlencoded";

    private final SameOriginFormFilter filter = new SameOriginFormFilter(Collections.emptyList());

    private static MockHttpServletRequest formDelete(String header, String value) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/shop-visits/SV-24017");
        request.setScheme("http");
        request.setServerName("localhost");
        request.setServerPort(8080);
        request.setContentType(FORM);
        request.setContent("_method=DELETE".getBytes(StandardCharsets.US_ASCII));
        request.addParameter("_method", "DELETE");
        if (header != null) {
            request.addHeader(header, value);
        }
        return request;
    }

    private static int status(SameOriginFormFilter filter, MockHttpServletRequest request) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request, response, chain);
        assertThat(chain.getRequest()).isEqualTo(response.getStatus() == 200 ? request : null);
        return response.getStatus();
    }

    @Test
    void passesSameOriginForms() throws Exception {
        for (String origin : Arrays.asList("http://localhost:8080", "HTTP://LocalHost:8080")) {
            assertThat(status(filter, formDelete("Origin", origin))).isEqualTo(200);
        }
    }

    @Test
    void passesTheDefaultPortWrittenEitherWay() throws Exception {
        MockHttpServletRequest request = formDelete("Origin", "https://shop.example");
        request.setScheme("https");
        request.setServerName("shop.example");
        request.setServerPort(443);

        assertThat(status(filter, request)).isEqualTo(200);
    }

    @Test
    void rejectsCrossOriginForms() throws Exception {
        for (String origin : Arrays.asList("https://evil.example", "http://localhost:8081", "https://localhost:8080",
                "http://localhost.evil.example:8080", "null", "not a url", "file:///etc/passwd")) {
            assertThat(status(filter, formDelete("Origin", origin))).as(origin).isEqualTo(403);
        }
    }

    @Test
    void passesRequestsWithoutOriginOrReferer() throws Exception {
        assertThat(status(filter, formDelete(null, null))).isEqualTo(200);
    }

    @Test
    void fallsBackToTheReferer() throws Exception {
        assertThat(status(filter, formDelete("Referer", "http://localhost:8080/?from=ui"))).isEqualTo(200);
        assertThat(status(filter, formDelete("Referer", "https://evil.example/attack.html"))).isEqualTo(403);
    }

    @Test
    void originWinsOverReferer() throws Exception {
        MockHttpServletRequest request = formDelete("Origin", "https://evil.example");
        request.addHeader("Referer", "http://localhost:8080/");

        assertThat(status(filter, request)).isEqualTo(403);
    }

    @Test
    void passesConfiguredOrigins() throws Exception {
        SameOriginFormFilter allowing = new SameOriginFormFilter(List.of(" https://ops.example ", ""));

        assertThat(status(allowing, formDelete("Origin", "https://ops.example:443"))).isEqualTo(200);
        assertThat(status(allowing, formDelete("Referer", "https://ops.example/withdraw"))).isEqualTo(200);
        assertThat(status(allowing, formDelete("Origin", "https://ops.example:8443"))).isEqualTo(403);
    }

    @Test
    void refusesAMalformedConfiguredOrigin() {
        for (String origin : Arrays.asList("ops.example", "https://ops.example/withdraw", "https://ops.example/",
                "https://ops.example?x=1", "https://ops.example#x", "https://user@ops.example", "https://ops.example:65536")) {
            assertThatThrownBy(() -> new SameOriginFormFilter(List.of(origin)))
                    .as(origin).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void checksMultipartFormsAndQueryStringOverrides() throws Exception {
        MockHttpServletRequest multipart = new MockHttpServletRequest("POST", "/shop-visits/SV-24017");
        multipart.setContentType("Multipart/Form-Data; boundary=x");
        multipart.addHeader("Origin", "https://evil.example");
        assertThat(status(filter, multipart)).isEqualTo(403);

        MockHttpServletRequest textPlain = new MockHttpServletRequest("POST", "/shop-visits/SV-24017");
        textPlain.setContentType("text/plain");
        textPlain.setQueryString("_method=DELETE");
        textPlain.addParameter("_method", "DELETE");
        textPlain.addHeader("Origin", "https://evil.example");
        assertThat(status(filter, textPlain)).isEqualTo(403);
    }

    @Test
    void leavesJsonAndOtherMethodsAlone() throws Exception {
        MockHttpServletRequest json = new MockHttpServletRequest("POST", "/shop-visits");
        json.setContentType("application/json");
        json.addHeader("Origin", "https://evil.example");
        MockHttpServletRequest delete = new MockHttpServletRequest("DELETE", "/shop-visits/SV-24017");
        delete.setContentType(FORM);
        delete.addHeader("Origin", "https://evil.example");

        assertThat(status(filter, json)).isEqualTo(200);
        assertThat(status(filter, delete)).isEqualTo(200);
    }
}
