package aero.shopvisit.declaration;

import aero.shopvisit.model.ShopClock;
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
        assertThat(TimeClient.getZoneId("America/New_York")).isEqualTo(ZoneId.of("America/New_York"));
        assertThat(TimeClient.getZoneId("UTC")).isEqualTo(ZoneId.of("UTC"));
    }

    @Test
    void getZoneIdFallsBackToSystemDefaultForInvalidZone() {
        assertThat(TimeClient.getZoneId("Not/AZone")).isEqualTo(ZoneId.systemDefault());
    }

    @Test
    void setDateAndTimeAndZonedDateTime() {
        ShopClock clock = new ShopClock();
        // Characterization: setDate/setDateAndTime pass (day, month, year) straight to LocalDate.of(year, month, day),
        // so callers must currently pass the year first.
        clock.setDateAndTime(2024, 2, 29, 13, 45, 30);
        assertThat(clock.getLocalDateTime()).isEqualTo(LocalDateTime.of(2024, 2, 29, 13, 45, 30));
        assertThat(clock.toString()).isEqualTo("2024-02-29T13:45:30");

        ZonedDateTime zoned = clock.getZonedDateTime("America/New_York");
        assertThat(zoned.toLocalDateTime()).isEqualTo(clock.getLocalDateTime());
        assertThat(zoned.getZone()).isEqualTo(ZoneId.of("America/New_York"));
    }

    @Test
    void setTimeKeepsDateAndSetDateKeepsTime() {
        ShopClock clock = new ShopClock();
        clock.setDateAndTime(2023, 12, 31, 23, 59, 58);
        clock.setTime(6, 7, 8);
        assertThat(clock.getLocalDateTime()).isEqualTo(LocalDateTime.of(2023, 12, 31, 6, 7, 8));
        clock.setDate(2025, 1, 15);
        assertThat(clock.getLocalDateTime()).isEqualTo(LocalDateTime.of(2025, 1, 15, 6, 7, 8));
    }

    @Test
    void setDateWithDayFirstArgumentsIsRejected() {
        ShopClock clock = new ShopClock();
        assertThatThrownBy(() -> clock.setDate(15, 6, 2024)).isInstanceOf(DateTimeException.class);
    }

    @Test
    void newClockStartsAtNow() {
        LocalDateTime before = LocalDateTime.now();
        LocalDateTime clockNow = new ShopClock().getLocalDateTime();
        assertThat(clockNow).isBetween(before, LocalDateTime.now());
    }

    @Test
    void customPredicateIsAFunctionalInterface() {
        CustomPredicate<Long> overFiveMillion = usd -> usd > 5000000L;
        assertThat(overFiveMillion.test(6420000L)).isTrue();
        assertThat(overFiveMillion.test(4850000L)).isFalse();
    }
}
