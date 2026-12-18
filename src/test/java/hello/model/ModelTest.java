package hello.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ModelTest {

    @Test
    void customerAccessorsAndToString() {
        Customer customer = new Customer(7L, "Sam", "Fixture");
        assertThat(customer.toString()).isEqualTo("Customer{id=7, firstName='Sam', lastName='Fixture'}");
        customer.setId(8L);
        customer.setFirstName("Alex");
        customer.setLastName("Placeholder");
        assertThat(customer.getId()).isEqualTo(8L);
        assertThat(customer.getFirstName()).isEqualTo("Alex");
        assertThat(customer.getLastName()).isEqualTo("Placeholder");
    }

    @Test
    void greetingIsImmutable() {
        Greeting greeting = new Greeting(3L, "Hello, World!");
        assertThat(greeting.getId()).isEqualTo(3L);
        assertThat(greeting.getContent()).isEqualTo("Hello, World!");
    }

    @Test
    void quoteAndValueToString() {
        Value value = new Value();
        value.setId(10L);
        value.setQuote("Synthetic quote");
        Quote quote = new Quote();
        quote.setType("success");
        quote.setValue(value);
        assertThat(quote.getType()).isEqualTo("success");
        assertThat(quote.getValue().getId()).isEqualTo(10L);
        assertThat(quote.getValue().getQuote()).isEqualTo("Synthetic quote");
        assertThat(quote.toString()).isEqualTo("Quote{type='success', value=Value{id=10, quote='Synthetic quote'}}");
    }

    @Test
    void topicAccessors() {
        Topic topic = new Topic();
        topic.setId("go");
        topic.setSubjectName("Go");
        topic.setSubjectDescription("Go Description");
        assertThat(topic.getId()).isEqualTo("go");
        assertThat(topic.getSubjectName()).isEqualTo("Go");
        assertThat(topic.getSubjectDescription()).isEqualTo("Go Description");
    }
}
