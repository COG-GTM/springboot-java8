package aero.shopvisit.service;

import aero.shopvisit.model.ShopVisit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ShopVisitServiceTest {

    private ShopVisitService service;

    @BeforeEach
    void setUp() {
        service = new ShopVisitService();
    }

    private static List<String> ids(List<ShopVisit> visits) {
        return visits.stream().map(ShopVisit::getId).collect(Collectors.toList());
    }

    private static ShopVisit visit(String id, long quoteUsd) {
        return new ShopVisit(id, "ESN-900001", "LEAP-1B", "Northwind Regional", "Performance restoration", quoteUsd, 70);
    }

    @Test
    void startsWithFourSyntheticShopVisitsInInductionOrder() {
        assertThat(ids(service.getAllShopVisits())).containsExactly("SV-24017", "SV-24023", "SV-24031", "SV-24038");
        ShopVisit leap = service.getAllShopVisits().get(1);
        assertThat(leap.getEsn()).isEqualTo("ESN-898114");
        assertThat(leap.getEngineModel()).isEqualTo("LEAP-1A");
        assertThat(leap.getOperator()).isEqualTo("Contoso Air");
        assertThat(leap.getQuoteUsd()).isEqualTo(6420000L);
        assertThat(leap.getTatDays()).isEqualTo(75);
    }

    @Test
    void getShopVisitReturnsTheMatchingVisit() {
        assertThat(service.getShopVisit("SV-24038").getEngineModel()).isEqualTo("GEnx-1B");
    }

    @Test
    void getUnknownShopVisitThrows() {
        assertThatThrownBy(() -> service.getShopVisit("SV-00000"))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessage("No value present");
    }

    @Test
    void addShopVisitAppendsToTheEnd() {
        service.addShopVisit(visit("SV-24045", 5100000L));
        assertThat(ids(service.getAllShopVisits())).containsExactly("SV-24017", "SV-24023", "SV-24031", "SV-24038", "SV-24045");
        assertThat(service.getShopVisit("SV-24045").getQuoteUsd()).isEqualTo(5100000L);
    }

    @Test
    void updateShopVisitReplacesInPlace() {
        service.updateShopVisit("SV-24023", visit("SV-24023", 7000000L));
        assertThat(ids(service.getAllShopVisits())).containsExactly("SV-24017", "SV-24023", "SV-24031", "SV-24038");
        assertThat(service.getShopVisit("SV-24023").getQuoteUsd()).isEqualTo(7000000L);
    }

    @Test
    void updateShopVisitCanChangeTheId() {
        service.updateShopVisit("SV-24023", visit("SV-24099", 7000000L));
        assertThat(ids(service.getAllShopVisits())).containsExactly("SV-24017", "SV-24099", "SV-24031", "SV-24038");
    }

    @Test
    void updateUnknownShopVisitIsANoOp() {
        service.updateShopVisit("SV-00000", visit("SV-00000", 1L));
        assertThat(ids(service.getAllShopVisits())).containsExactly("SV-24017", "SV-24023", "SV-24031", "SV-24038");
    }

    @Test
    void deleteShopVisitRemovesIt() {
        service.deleteShopVisit("SV-24023");
        assertThat(ids(service.getAllShopVisits())).containsExactly("SV-24017", "SV-24031", "SV-24038");
    }

    @Test
    void deleteUnknownShopVisitIsANoOp() {
        service.deleteShopVisit("SV-00000");
        assertThat(service.getAllShopVisits()).hasSize(4);
    }

    @Test
    void quotesAboveIsStrictlyGreaterThan() {
        assertThat(ids(service.quotesAbove(6000000L))).containsExactly("SV-24023", "SV-24031");
        assertThat(ids(service.quotesAbove(6420000L))).containsExactly("SV-24031");
        assertThat(ids(service.quotesAbove(0L))).containsExactly("SV-24017", "SV-24023", "SV-24031", "SV-24038");
        assertThat(service.quotesAbove(9280000L)).isEmpty();
    }

    @Test
    void rankByQuoteValueSortsTheQuoteBookInPlace() {
        assertThat(ids(service.rankByQuoteValue())).containsExactly("SV-24031", "SV-24023", "SV-24038", "SV-24017");
        assertThat(ids(service.getAllShopVisits())).containsExactly("SV-24031", "SV-24023", "SV-24038", "SV-24017");
    }

    @Test
    void quoteSummaryStreams() {
        String ids = service.joinShopVisitIds();
        assertThat(ids).isEqualTo("SV-24017:SV-24023:SV-24031:SV-24038");
        assertThat(service.engineFamilies()).isEqualTo("CFM56, GE90, GEnx, LEAP");
        assertThat(service.shopVisitIdsInSeries(ids, "SV-2403")).isEqualTo("SV-24031:SV-24038");
        assertThat(service.llpWorkscopes()).isEqualTo("[SV-24023]");
        assertThat(service.totalQuotedUsd()).isEqualTo(25860000L);
        assertThat(service.averageTatDays()).isEqualTo("75.3");
    }

    @Test
    void quoteSummaryOnAnEmptyBook() {
        service.getAllShopVisits().clear();
        assertThat(service.joinShopVisitIds()).isEmpty();
        assertThat(service.engineFamilies()).isEmpty();
        assertThat(service.shopVisitIdsInSeries("", "SV")).isEmpty();
        assertThat(service.llpWorkscopes()).isEqualTo("[]");
        assertThat(service.totalQuotedUsd()).isZero();
        assertThat(service.averageTatDays()).isEqualTo("n/a");
    }

    @Test
    void readInspectionFindingsKeepsFindingLinesWithoutThePrefix() {
        assertThat(service.readInspectionFindings()).isEqualTo("HPT stage 1 blades eroded beyond limits, "
                + "Combustor liner cracking within repair limits, LPT stage 3 LLP at 92% of life, "
                + "Fan blade leading-edge nicks blended");
    }

    @Test
    void listShopDocumentsIsSortedWithoutDotFiles() {
        String listing = service.listShopDocuments();
        assertThat(listing.split("; ")).contains("pom.xml", "workscope-notes.txt", "src").doesNotContain(".git");
        assertThat(listing.split("; ")).isSorted();
    }

    @Test
    void findAndWalkLocateWorkscopeFiles() {
        assertThat(service.findWorkscopeFiles().split("; ")).containsExactly("workscope-notes.txt");
        assertThat(service.walkWorkscopeFiles().split("; ")).containsExactly("workscope-notes.txt");
    }
}
