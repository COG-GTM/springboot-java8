package hello.controller;

import hello.model.Topic;
import hello.service.TopicService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(SpringExtension.class)
@WebMvcTest(TopicController.class)
class TopicControllerTest {

    private static final String KOTLIN_JSON =
            "{\"id\":\"kotlin\",\"subjectName\":\"Kotlin\",\"subjectDescription\":\"Kotlin Description\"}";

    @Autowired
    private MockMvc mvc;

    // Application's startup runners need these; the web slice does not load JDBC or the quote client.
    @MockBean
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private RestTemplate restTemplate;

    @MockBean
    private TopicService topicService;

    @Test
    void listsAllTopics() throws Exception {
        given(topicService.getAllTopics()).willReturn(Arrays.asList(
                new Topic("spring", "Spring Framework", "Spring Framework Description"),
                new Topic("java", "Core Java", "Java Description")));

        mvc.perform(get("/topic"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("[{\"id\":\"spring\",\"subjectName\":\"Spring Framework\","
                        + "\"subjectDescription\":\"Spring Framework Description\"},"
                        + "{\"id\":\"java\",\"subjectName\":\"Core Java\",\"subjectDescription\":\"Java Description\"}]", true));
    }

    @Test
    void getsOneTopicById() throws Exception {
        given(topicService.getTopicWithId("java")).willReturn(new Topic("java", "Core Java", "Java Description"));

        mvc.perform(get("/topic/java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectName").value("Core Java"));
    }

    @Test
    void addsATopicFromTheJsonBody() throws Exception {
        mvc.perform(post("/topic").contentType(MediaType.APPLICATION_JSON).content(KOTLIN_JSON))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        ArgumentCaptor<Topic> captor = ArgumentCaptor.forClass(Topic.class);
        verify(topicService).addTopic(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo("kotlin");
        assertThat(captor.getValue().getSubjectName()).isEqualTo("Kotlin");
        assertThat(captor.getValue().getSubjectDescription()).isEqualTo("Kotlin Description");
    }

    @Test
    void updatesATopicById() throws Exception {
        mvc.perform(put("/topic/java").contentType(MediaType.APPLICATION_JSON).content(KOTLIN_JSON))
                .andExpect(status().isOk());

        ArgumentCaptor<Topic> captor = ArgumentCaptor.forClass(Topic.class);
        verify(topicService).updateTopic(eq("java"), captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo("kotlin");
    }

    @Test
    void deletesATopicById() throws Exception {
        mvc.perform(delete("/topic/java")).andExpect(status().isOk());
        verify(topicService).deleteTopic("java");
    }

    @Test
    void filtersByMinimumIdLength() throws Exception {
        given(topicService.filterMinimumLengthForId(4)).willReturn(Collections.singletonList(
                new Topic("spring", "Spring Framework", "Spring Framework Description")));

        mvc.perform(get("/topic/minimum/length/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("spring"));
    }

    @Test
    void rejectsANonNumericMinimumLength() throws Exception {
        mvc.perform(get("/topic/minimum/length/abc")).andExpect(status().isBadRequest());
        verify(topicService, never()).filterMinimumLengthForId(any());
    }

    @Test
    void sortsTopics() throws Exception {
        given(topicService.sortTopicsWithID()).willReturn(Collections.singletonList(
                new Topic("java", "Core Java", "Java Description")));

        mvc.perform(get("/topic/sort"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("java"));
        verify(topicService, never()).getTopicWithId(any());
    }

    @Test
    void rejectsAPostWithoutABody() throws Exception {
        mvc.perform(post("/topic").contentType(MediaType.APPLICATION_JSON)).andExpect(status().isBadRequest());
    }

    @Test
    void rejectsANonJsonPost() throws Exception {
        mvc.perform(post("/topic").contentType(MediaType.TEXT_PLAIN).content("kotlin"))
                .andExpect(status().isUnsupportedMediaType());
    }
}
