package aero.shopvisit.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ModelTest {

    @Test
    void engineAccessorsAndToString() {
        Engine engine = new Engine(7L, "ESN-956201", "CFM56-7B");
        assertThat(engine.toString()).isEqualTo("Engine{id=7, esn='ESN-956201', engineModel='CFM56-7B'}");
        engine.setId(8L);
        engine.setEsn("ESN-898114");
        engine.setEngineModel("LEAP-1A");
        assertThat(engine.getId()).isEqualTo(8L);
        assertThat(engine.getEsn()).isEqualTo("ESN-898114");
        assertThat(engine.getEngineModel()).isEqualTo("LEAP-1A");
    }

    @Test
    void greetingIsImmutable() {
        Greeting greeting = new Greeting(3L, "Welcome to the shop-visit quoting desk, guest.");
        assertThat(greeting.getId()).isEqualTo(3L);
        assertThat(greeting.getContent()).isEqualTo("Welcome to the shop-visit quoting desk, guest.");
    }

    @Test
    void priceIndexToString() {
        PriceIndexEntry entry = new PriceIndexEntry();
        entry.setId(10L);
        entry.setCatalog("SYN-2026Q4");
        PriceIndex index = new PriceIndex();
        index.setType("success");
        index.setValue(entry);
        assertThat(index.getType()).isEqualTo("success");
        assertThat(index.getValue().getId()).isEqualTo(10L);
        assertThat(index.getValue().getCatalog()).isEqualTo("SYN-2026Q4");
        assertThat(index.toString()).isEqualTo("PriceIndex{type='success', value=PriceIndexEntry{id=10, catalog='SYN-2026Q4'}}");
    }

    @Test
    void shopVisitAccessors() {
        ShopVisit visit = new ShopVisit();
        visit.setId("SV-24045");
        visit.setEsn("ESN-900001");
        visit.setEngineModel("LEAP-1B");
        visit.setOperator("Tailspin Express");
        visit.setWorkscope("Quick turn");
        visit.setQuoteUsd(1250000L);
        visit.setTatDays(21);
        assertThat(visit.getId()).isEqualTo("SV-24045");
        assertThat(visit.getEsn()).isEqualTo("ESN-900001");
        assertThat(visit.getEngineModel()).isEqualTo("LEAP-1B");
        assertThat(visit.getOperator()).isEqualTo("Tailspin Express");
        assertThat(visit.getWorkscope()).isEqualTo("Quick turn");
        assertThat(visit.getQuoteUsd()).isEqualTo(1250000L);
        assertThat(visit.getTatDays()).isEqualTo(21);
    }
}
