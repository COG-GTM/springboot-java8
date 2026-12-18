package aero.shopvisit.controller;

import aero.shopvisit.service.ShopVisitService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReportController.class)
@Import(ShopVisitService.class)
class ReportControllerTest {

    @Autowired
    private MockMvc mvc;

    // The application's startup runners need these; the web slice loads neither JDBC nor the price-index client.
    @MockitoBean
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private RestTemplate restTemplate;

    @Test
    void quoteSummaryReport() throws Exception {
        mvc.perform(get("/reports/quote-summary"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/plain"))
                .andExpect(content().string(ExpectedReports.QUOTE_SUMMARY));
    }

    @Test
    void shopDocumentsReport() throws Exception {
        String body = mvc.perform(get("/reports/shop-documents"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(body).startsWith("Shop documents: ");
        assertThat(body).contains("pom.xml", "src", "workscope-notes.txt",
                " | Workscope files (find): workscope-notes.txt |",
                " | Workscope files (walk): workscope-notes.txt |");
        assertThat(body).endsWith(" | " + ExpectedReports.FINDINGS);
    }

    @Test
    void tatClockReport() throws Exception {
        String body = mvc.perform(get("/reports/tat-clock"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(body).matches(ExpectedReports.TAT_CLOCK_PATTERN);
    }
}
