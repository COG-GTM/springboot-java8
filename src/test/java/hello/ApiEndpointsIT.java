package hello;

import hello.controller.ExpectedReports;
import hello.model.Topic;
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
        properties = "quoter.url=http://127.0.0.1:1/api/random")
class ApiEndpointsIT {

    @Autowired
    private TestRestTemplate http;

    private List<String> topicIds(String path) {
        Topic[] topics = http.getForObject(path, Topic[].class);
        return Arrays.stream(topics).map(Topic::getId).collect(Collectors.toList());
    }

    @Test
    void greeting() {
        ResponseEntity<Map> response = http.getForEntity("/?name=Engineer", Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_JSON)).isTrue();
        assertThat(response.getBody().get("content")).isEqualTo("Hello, Engineer!");
    }

    @Test
    void topicQueries() {
        assertThat(topicIds("/topic")).containsExactly("spring", "java", "javascript");
        assertThat(topicIds("/topic/minimum/length/4")).containsExactly("spring", "javascript");
        Topic java = http.getForObject("/topic/java", Topic.class);
        assertThat(java.getSubjectName()).isEqualTo("Core Java");
        assertThat(java.getSubjectDescription()).isEqualTo("Java Description");
    }

    @Test
    void topicCollectionAlsoAnswersWithTrailingSlash() {
        assertThat(topicIds("/topic/")).containsExactly("spring", "java", "javascript");
    }

    @Test
    @DirtiesContext
    void sortIsPersistentBecauseItSortsTheBackingList() {
        assertThat(topicIds("/topic/sort")).containsExactly("java", "javascript", "spring");
        assertThat(topicIds("/topic")).containsExactly("java", "javascript", "spring");
    }

    @Test
    @DirtiesContext
    void crudLifecycle() {
        Topic kotlin = new Topic("kotlin", "Kotlin", "Kotlin Description");
        assertThat(http.postForEntity("/topic", kotlin, Void.class).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(topicIds("/topic")).containsExactly("spring", "java", "javascript", "kotlin");

        Topic renamed = new Topic("kotlin", "Kotlin 2", "Kotlin 2 Description");
        ResponseEntity<Void> put = http.exchange("/topic/kotlin", HttpMethod.PUT, new HttpEntity<>(renamed), Void.class);
        assertThat(put.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(http.getForObject("/topic/kotlin", Topic.class).getSubjectName()).isEqualTo("Kotlin 2");

        ResponseEntity<Void> delete = http.exchange("/topic/kotlin", HttpMethod.DELETE, null, Void.class);
        assertThat(delete.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(topicIds("/topic")).containsExactly("spring", "java", "javascript");
    }

    @Test
    void unknownTopicIsAServerErrorWithTheDefaultErrorBody() {
        ResponseEntity<Map> response = http.getForEntity("/topic/missing", Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody())
                .containsEntry("status", 500)
                .containsEntry("error", "Internal Server Error")
                .containsEntry("message", "No value present")
                .containsEntry("path", "/topic/missing")
                .containsKey("timestamp");
    }

    @Test
    void nonNumericMinimumLengthIsABadRequest() {
        ResponseEntity<Map> response = http.getForEntity("/topic/minimum/length/abc", Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsEntry("error", "Bad Request").containsEntry("path", "/topic/minimum/length/abc");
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
        ResponseEntity<Map> response = http.postForEntity("/topic", new HttpEntity<>("kotlin", headers), Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @Test
    void textReports() {
        ResponseEntity<String> strings = http.getForEntity("/topic/string/operation", String.class);
        assertThat(strings.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(strings.getHeaders().getContentType().isCompatibleWith(MediaType.TEXT_PLAIN)).isTrue();
        assertThat(strings.getBody()).isEqualTo(ExpectedReports.STRING_OPERATION_BODY);

        assertThat(http.getForObject("/datetime", String.class)).matches(ExpectedReports.DATETIME_PATTERN);
        assertThat(http.getForObject("/topic/file/operation", String.class)).endsWith(" Hello, this, is, Synthetic");
    }

    @Test
    void servesTheStaticIndexPage() {
        ResponseEntity<String> response = http.getForEntity("/index.html", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType().isCompatibleWith(MediaType.TEXT_HTML)).isTrue();
        assertThat(response.getBody()).contains("<title>Title</title>");
    }
}
