package aero.shopvisit.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FormBodyLimitFilterTest {

    private static final int LIMIT = 64;
    private static final String FORM = "application/x-www-form-urlencoded";

    private final FormBodyLimitFilter filter = new FormBodyLimitFilter(LIMIT);

    private static MockHttpServletRequest request(String method, String contentType, byte[] body) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, "/shop-visits/SV-24017");
        request.setContentType(contentType);
        request.setContent(body);
        return request;
    }

    private static byte[] bytes(int size) {
        byte[] body = new byte[size];
        Arrays.fill(body, (byte) 'a');
        return body;
    }

    @Test
    void rejectsADeclaredOversizedFormDeleteBeforeReadingIt() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request("DELETE", FORM, bytes(LIMIT + 1)), response, chain);

        assertThat(response.getStatus()).isEqualTo(413);
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void rejectsAnOversizedFormBodyWithoutContentLength() throws Exception {
        MockHttpServletRequest chunked = new MockHttpServletRequest("PATCH", "/shop-visits/SV-24017") {
            @Override
            public long getContentLengthLong() {
                return -1;
            }
        };
        chunked.setContentType(FORM);
        chunked.setContent(bytes(LIMIT * 10));
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(chunked, response, chain);

        assertThat(response.getStatus()).isEqualTo(413);
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void passesAFormBodyAtTheLimitOnUnchanged() throws Exception {
        byte[] body = ("a=" + new String(bytes(LIMIT - 2), StandardCharsets.US_ASCII)).getBytes(StandardCharsets.US_ASCII);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request("PUT", FORM + ";charset=UTF-8", body), response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        HttpServletRequest passed = (HttpServletRequest) chain.getRequest();
        assertThat(passed.getContentLengthLong()).isEqualTo(LIMIT);
        assertThat(passed.getInputStream().readAllBytes()).isEqualTo(body);
    }

    @Test
    void rejectsOversizedAndChunkedPostForms() throws Exception {
        MockHttpServletRequest chunked = new MockHttpServletRequest("POST", "/shop-visits/SV-24017") {
            @Override
            public long getContentLengthLong() {
                return -1;
            }
        };
        chunked.setContentType(FORM);
        chunked.setContent(bytes(LIMIT));
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request("POST", FORM, bytes(LIMIT + 1)), response, chain);
        assertThat(response.getStatus()).isEqualTo(413);

        response = new MockHttpServletResponse();
        filter.doFilter(chunked, response, chain);
        assertThat(response.getStatus()).isEqualTo(411);
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void capsFormsWhateverTheirMediaTypeParameters() throws Exception {
        for (String contentType : List.of("Application/X-WWW-Form-Urlencoded ; charset=x-unknown", FORM + ";=")) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/shop-visits/SV-24017");
            request.addHeader("Content-Type", contentType);
            request.setContent(bytes(LIMIT + 1));

            filter.doFilter(request, response, new MockFilterChain());

            assertThat(response.getStatus()).isEqualTo(413);
        }
    }

    @Test
    void leavesSmallPostFormsAndNonFormBodiesAlone() throws Exception {
        for (MockHttpServletRequest request : List.of(
                request("POST", FORM, bytes(LIMIT)),
                request("POST", "application/json", bytes(LIMIT + 1)),
                request("DELETE", "application/json", bytes(LIMIT + 1)),
                request("PUT", "not a media type", bytes(LIMIT + 1)))) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilter(request, response, chain);

            assertThat(response.getStatus()).isEqualTo(200);
            assertThat(chain.getRequest()).isSameAs(request);
        }
    }
}
