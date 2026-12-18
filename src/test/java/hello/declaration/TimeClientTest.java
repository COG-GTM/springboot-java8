package hello.declaration;

import hello.model.SimpleTimeClient;
import org.junit.jupiter.api.Test;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TimeClientTest {

    @Test
    void getZoneIdParsesValidZones() {
        assertThat(TimeClient.getZoneId("Canada/Central")).isEqualTo(ZoneId.of("Canada/Central"));
        assertThat(TimeClient.getZoneId("UTC")).isEqualTo(ZoneId.of("UTC"));
    }

    @Test
    void getZoneIdFallsBackToSystemDefaultForInvalidZone() {
        assertThat(TimeClient.getZoneId("Not/AZone")).isEqualTo(ZoneId.systemDefault());
    }

    @Test
    void setDateAndTimeAndZonedDateTime() {
        SimpleTimeClient client = new SimpleTimeClient();
        // Characterization: setDate/setDateAndTime pass (day, month, year) straight to LocalDate.of(year, month, day),
        // so callers must currently pass the year first.
        client.setDateAndTime(2024, 2, 29, 13, 45, 30);
        assertThat(client.getLocalDateTime()).isEqualTo(LocalDateTime.of(2024, 2, 29, 13, 45, 30));
        assertThat(client.toString()).isEqualTo("2024-02-29T13:45:30");

        ZonedDateTime zoned = client.getZonedDateTime("Canada/Central");
        assertThat(zoned.toLocalDateTime()).isEqualTo(client.getLocalDateTime());
        assertThat(zoned.getZone()).isEqualTo(ZoneId.of("Canada/Central"));
    }

    @Test
    void setTimeKeepsDateAndSetDateKeepsTime() {
        SimpleTimeClient client = new SimpleTimeClient();
        client.setDateAndTime(2023, 12, 31, 23, 59, 58);
        client.setTime(6, 7, 8);
        assertThat(client.getLocalDateTime()).isEqualTo(LocalDateTime.of(2023, 12, 31, 6, 7, 8));
        client.setDate(2025, 1, 15);
        assertThat(client.getLocalDateTime()).isEqualTo(LocalDateTime.of(2025, 1, 15, 6, 7, 8));
    }

    @Test
    void setDateWithDayFirstArgumentsIsRejected() {
        SimpleTimeClient client = new SimpleTimeClient();
        assertThatThrownBy(() -> client.setDate(15, 6, 2024)).isInstanceOf(DateTimeException.class);
    }

    @Test
    void newClientStartsAtNow() {
        LocalDateTime before = LocalDateTime.now();
        LocalDateTime clientNow = new SimpleTimeClient().getLocalDateTime();
        assertThat(clientNow).isBetween(before, LocalDateTime.now());
    }

    @Test
    void customPredicateIsAFunctionalInterface() {
        CustomPredicate<String> longerThanThree = s -> s.length() > 3;
        assertThat(longerThanThree.test("java")).isTrue();
        assertThat(longerThanThree.test("go")).isFalse();
    }
}
