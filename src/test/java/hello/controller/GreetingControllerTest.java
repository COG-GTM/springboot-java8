package hello.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(SpringExtension.class)
@WebMvcTest(GreetingController.class)
class GreetingControllerTest {

    @Autowired
    private MockMvc mvc;

    // Application's startup runners need these; the web slice does not load JDBC or the quote client.
    @MockBean
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private RestTemplate restTemplate;

    @Test
    void greetsTheWorldByDefault() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.content").value("Hello, World!"))
                .andExpect(jsonPath("$.id").isNumber());
    }

    @Test
    void greetsTheGivenName() throws Exception {
        mvc.perform(get("/").param("name", "Engineer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Hello, Engineer!"));
    }

    @Test
    void idIncrementsOnEveryCall() throws Exception {
        long first = readId(mvc.perform(get("/")).andReturn().getResponse().getContentAsString());
        long second = readId(mvc.perform(get("/")).andReturn().getResponse().getContentAsString());
        assertThat(second).isEqualTo(first + 1);
    }

    private static long readId(String json) {
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }
}
