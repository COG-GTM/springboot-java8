package hello.service;

import hello.model.Topic;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TopicServiceTest {

    private TopicService service;

    @BeforeEach
    void setUp() {
        service = new TopicService();
    }

    private static List<String> ids(List<Topic> topics) {
        return topics.stream().map(Topic::getId).collect(Collectors.toList());
    }

    @Test
    void startsWithThreeSeedTopicsInInsertionOrder() {
        assertThat(ids(service.getAllTopics())).containsExactly("spring", "java", "javascript");
        Topic java = service.getAllTopics().get(1);
        assertThat(java.getSubjectName()).isEqualTo("Core Java");
        assertThat(java.getSubjectDescription()).isEqualTo("Java Description");
    }

    @Test
    void getTopicWithIdReturnsMatchingTopic() {
        assertThat(service.getTopicWithId("javascript").getSubjectName()).isEqualTo("javascript Framework");
    }

    @Test
    void getTopicWithUnknownIdThrows() {
        assertThatThrownBy(() -> service.getTopicWithId("missing"))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessage("No value present");
    }

    @Test
    void addTopicAppendsToTheEnd() {
        service.addTopic(new Topic("kotlin", "Kotlin", "Kotlin Description"));
        assertThat(ids(service.getAllTopics())).containsExactly("spring", "java", "javascript", "kotlin");
        assertThat(service.getTopicWithId("kotlin").getSubjectName()).isEqualTo("Kotlin");
    }

    @Test
    void updateTopicReplacesInPlace() {
        service.updateTopic("java", new Topic("java", "Modern Java", "Java 21 Description"));
        assertThat(ids(service.getAllTopics())).containsExactly("spring", "java", "javascript");
        assertThat(service.getTopicWithId("java").getSubjectName()).isEqualTo("Modern Java");
    }

    @Test
    void updateTopicCanChangeTheId() {
        service.updateTopic("java", new Topic("jdk", "JDK", "JDK Description"));
        assertThat(ids(service.getAllTopics())).containsExactly("spring", "jdk", "javascript");
    }

    @Test
    void updateUnknownTopicIsANoOp() {
        service.updateTopic("missing", new Topic("missing", "x", "y"));
        assertThat(ids(service.getAllTopics())).containsExactly("spring", "java", "javascript");
    }

    @Test
    void deleteTopicRemovesIt() {
        service.deleteTopic("java");
        assertThat(ids(service.getAllTopics())).containsExactly("spring", "javascript");
    }

    @Test
    void deleteUnknownTopicIsANoOp() {
        service.deleteTopic("missing");
        assertThat(service.getAllTopics()).hasSize(3);
    }

    @Test
    void filterMinimumLengthIsStrictlyGreaterThan() {
        assertThat(ids(service.filterMinimumLengthForId(4))).containsExactly("spring", "javascript");
        assertThat(ids(service.filterMinimumLengthForId(6))).containsExactly("javascript");
        assertThat(ids(service.filterMinimumLengthForId(0))).containsExactly("spring", "java", "javascript");
        assertThat(service.filterMinimumLengthForId(10)).isEmpty();
    }

    @Test
    void sortTopicsWithIdSortsTheBackingListInPlace() {
        assertThat(ids(service.sortTopicsWithID())).containsExactly("java", "javascript", "spring");
        assertThat(ids(service.getAllTopics())).containsExactly("java", "javascript", "spring");
    }

    @Test
    void stringOperations() {
        String joined = service.returnAllTopicIDWithStringSlicing();
        assertThat(joined).isEqualTo("spring:java:javascript");
        assertThat(service.makeDistinctAndSortCharacters(joined)).isEqualTo(":acgijnprstv");
        assertThat(service.splitAllIdWithColonSelectIDWithJavaKeywordThenSortThenJoin(joined)).isEqualTo("java:javascript");
        assertThat(service.findIdHavingCharacter()).isEqualTo("[spring]");
    }

    @Test
    void stringOperationsOnEmptyInput() {
        assertThat(service.makeDistinctAndSortCharacters("")).isEmpty();
        assertThat(service.splitAllIdWithColonSelectIDWithJavaKeywordThenSortThenJoin("spring")).isEmpty();
    }

    @Test
    void readFileWithStreamFunctionKeepsPrintLinesWithoutThePrefix() {
        assertThat(service.readFileWithStreamFunction()).isEqualTo(" Hello, this, is, Synthetic");
    }

    @Test
    void findAllFilesInPathListsWorkingDirectorySortedWithoutDotFiles() {
        String listing = service.findAllFilesInPathAndSort();
        assertThat(listing.split("; ")).contains("pom.xml", "temp.txt", "src").doesNotContain(".git");
        assertThat(listing.split("; ")).isSorted();
    }

    @Test
    void findAndWalkLocateGradleFiles() {
        assertThat(service.findParticularFileInPathAndSort().split("; ")).contains("gradlew", "gradle");
        assertThat(service.findParticularFileInPathAndSortWithWalkFunction().split("; ")).contains("gradlew", "gradle");
    }
}
