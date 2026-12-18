package aero.shopvisit.controller;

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

    // The application's startup runners need these; the web slice loads neither JDBC nor the price-index client.
    @MockBean
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private RestTemplate restTemplate;

    @Test
    void welcomesAGuestByDefault() throws Exception {
        mvc.perform(get("/greeting"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.content").value("Welcome to the shop-visit quoting desk, guest."))
                .andExpect(jsonPath("$.id").isNumber());
    }

    @Test
    void welcomesTheGivenName() throws Exception {
        mvc.perform(get("/greeting").param("name", "Planner"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Welcome to the shop-visit quoting desk, Planner."));
    }

    @Test
    void idIncrementsOnEveryCall() throws Exception {
        long first = readId(mvc.perform(get("/greeting")).andReturn().getResponse().getContentAsString());
        long second = readId(mvc.perform(get("/greeting")).andReturn().getResponse().getContentAsString());
        assertThat(second).isEqualTo(first + 1);
    }

    private static long readId(String json) {
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }
}
