package hello.controller;

import hello.service.TopicService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(SpringExtension.class)
@WebMvcTest(HelloController.class)
@Import(TopicService.class)
class HelloControllerTest {

    @Autowired
    private MockMvc mvc;

    // Application's startup runners need these; the web slice does not load JDBC or the quote client.
    @MockBean
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private RestTemplate restTemplate;

    @Test
    void stringOperationReport() throws Exception {
        mvc.perform(get("/topic/string/operation"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/plain"))
                .andExpect(content().string(ExpectedReports.STRING_OPERATION_BODY));
    }

    @Test
    void fileOperationReport() throws Exception {
        String body = mvc.perform(get("/topic/file/operation"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(body).startsWith("---------Find all files in path and sort:    ");
        assertThat(body).contains("pom.xml", "temp.txt",
                "----------Find File in present directory which strats with \"grad\",provided maximum depth=25 and sort : ",
                "gradlew");
        assertThat(body).endsWith("---------Read \"temp.txt\" file with stream functions, having \"print\" witin it:  "
                + " Hello, this, is, Synthetic");
    }

    @Test
    void dateTimeReport() throws Exception {
        String body = mvc.perform(get("/datetime"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(body).matches(ExpectedReports.DATETIME_PATTERN);
    }
}
