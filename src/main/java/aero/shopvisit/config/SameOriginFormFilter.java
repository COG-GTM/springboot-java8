package aero.shopvisit.config;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Rejects cross-origin browser form POSTs. Browsers send these without a CORS preflight, so with
 * HiddenHttpMethodFilter on, any other site could withdraw a shop visit with a {@code _method=DELETE} form.
 * Handles POSTs with a form media type or a {@code _method} parameter. When {@code Origin} (or, if absent,
 * {@code Referer}) is present, its scheme, host and port must be the request's own or listed in
 * {@code shopvisit.allowed-origins}; otherwise the response is 403. Requests with neither header (curl,
 * the parity harness and other non-browser clients) pass, as do JSON API calls.
 */
public class SameOriginFormFilter extends OncePerRequestFilter {

    private static final Set<String> FORM_MEDIA_TYPES = Set.of(
            MediaType.APPLICATION_FORM_URLENCODED_VALUE, MediaType.MULTIPART_FORM_DATA_VALUE);

    private final Set<String> allowedOrigins;

    public SameOriginFormFilter(Collection<String> allowedOrigins) {
        this.allowedOrigins = allowedOrigins.stream()
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .map(origin -> {
                    String normalized = originOf(origin);
                    if (normalized == null || !origin.matches("(?i)https?://[^/?#@]+")) {
                        throw new IllegalArgumentException("Not an http(s) origin in shopvisit.allowed-origins: " + origin);
                    }
                    return normalized;
                })
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!"POST".equals(request.getMethod())) {
            return true;
        }
        String contentType = request.getContentType();
        if (contentType != null) {
            int semicolon = contentType.indexOf(';');
            String mediaType = (semicolon < 0 ? contentType : contentType.substring(0, semicolon)).trim().toLowerCase(Locale.ROOT);
            if (FORM_MEDIA_TYPES.contains(mediaType)) {
                return false;
            }
        }
        // Not a form, so this only reads the query string, where HiddenHttpMethodFilter would also find _method.
        return request.getParameter("_method") == null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String source = request.getHeader("Origin");
        if (source == null) {
            source = request.getHeader("Referer");
        }
        if (source == null) {
            chain.doFilter(request, response);
            return;
        }
        String origin = originOf(source);
        String own = originOf(request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort());
        if (origin != null && (origin.equals(own) || allowedOrigins.contains(origin))) {
            chain.doFilter(request, response);
        } else {
            response.sendError(HttpStatus.FORBIDDEN.value(), "Cross-origin form submissions are not allowed");
        }
    }

    /** {@code scheme://host:port} with the default port filled in, or null if the value is not an http(s) URL. */
    static String originOf(String value) {
        URI uri;
        try {
            uri = new URI(value.trim());
        } catch (Exception e) {
            return null;
        }
        String scheme = uri.getScheme() == null ? null : uri.getScheme().toLowerCase(Locale.ROOT);
        String host = uri.getHost();
        if (host == null || uri.getPort() > 65535 || !("http".equals(scheme) || "https".equals(scheme))) {
            return null;
        }
        int port = uri.getPort() >= 0 ? uri.getPort() : ("https".equals(scheme) ? 443 : 80);
        return scheme + "://" + host.toLowerCase(Locale.ROOT) + ":" + port;
    }
}
