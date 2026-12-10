package hello;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class EndpointsIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    @Order(1)
    void greeting() throws Exception {
        mvc.perform(get("/").param("name", "Spring"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Hello, Spring!"));
    }

    @Test
    @Order(2)
    void getAllTopics() throws Exception {
        mvc.perform(get("/topic"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].id").value("spring"));
    }

    @Test
    @Order(3)
    void getTopicWithId() throws Exception {
        mvc.perform(get("/topic/java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectName").value("Core Java"));
    }

    @Test
    @Order(4)
    void addUpdateAndDeleteTopic() throws Exception {
        mvc.perform(post("/topic").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"kotlin\",\"subjectName\":\"Kotlin\",\"subjectDescription\":\"Kotlin Description\"}"))
                .andExpect(status().isOk());
        mvc.perform(put("/topic/kotlin").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"kotlin\",\"subjectName\":\"Kotlin 2\",\"subjectDescription\":\"Updated\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/topic/kotlin"))
                .andExpect(jsonPath("$.subjectName").value("Kotlin 2"));
        mvc.perform(delete("/topic/kotlin"))
                .andExpect(status().isOk());
        mvc.perform(get("/topic"))
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    @Order(5)
    void filterMinimumLengthForId() throws Exception {
        mvc.perform(get("/topic/minimum/length/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    @Order(6)
    void sortTopicsWithId() throws Exception {
        mvc.perform(get("/topic/sort"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("java"))
                .andExpect(jsonPath("$[1].id").value("javascript"))
                .andExpect(jsonPath("$[2].id").value("spring"));
    }

    @Test
    @Order(7)
    void dateTime() throws Exception {
        mvc.perform(get("/datetime"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Greetings from Spring Boot!")))
                .andExpect(content().string(containsString("[Canada/Central]")));
    }

    @Test
    @Order(8)
    void stringOperation() throws Exception {
        mvc.perform(get("/topic/string/operation"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Then Sort Then Join java:javascript")))
                .andExpect(content().string(containsString("[spring]")));
    }

    @Test
    @Order(9)
    void fileOperation() throws Exception {
        mvc.perform(get("/topic/file/operation"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("pom.xml")))
                .andExpect(content().string(containsString(" Hello, this, is, Rehman")));
    }
}
