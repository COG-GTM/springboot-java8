package aero.shopvisit.controller;

import aero.shopvisit.declaration.TimeClient;
import aero.shopvisit.model.ShopClock;
import aero.shopvisit.service.ShopVisitService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

@RestController
public class ReportController {

    private static final String SHOP_FLOOR_ZONE = "America/New_York";
    private static final int QUOTE_VALIDITY_DAYS = 30;

    @Autowired
    private ShopVisitService shopVisitService;

    @RequestMapping("/reports/quote-summary")
    public String quoteSummary() {
        String ids = shopVisitService.joinShopVisitIds();
        return "Shop visits: " + ids
                + " | Engine families: " + shopVisitService.engineFamilies()
                + " | Visits in SV-2403x: " + shopVisitService.shopVisitIdsInSeries(ids, "SV-2403")
                + " | LLP workscopes: " + shopVisitService.llpWorkscopes()
                + " | Total quoted: USD " + String.format(Locale.US, "%,d", shopVisitService.totalQuotedUsd())
                + " | Average TAT: " + shopVisitService.averageTatDays() + " days";
    }

    @RequestMapping("/reports/shop-documents")
    public String shopDocuments() {
        return "Shop documents: " + shopVisitService.listShopDocuments()
                + " | Workscope files (find): " + shopVisitService.findWorkscopeFiles()
                + " | Workscope files (walk): " + shopVisitService.walkWorkscopeFiles()
                + " | Inspection findings: " + shopVisitService.readInspectionFindings();
    }

    @RequestMapping("/reports/tat-clock")
    public String tatClock() {
        TimeClient clock = new ShopClock();
        return "Shop clock now: " + clock
                + " | Quote valid until: " + clock.getLocalDateTime().plusDays(QUOTE_VALIDITY_DAYS)
                + " | Prior-month quote cutoff: " + clock.getLocalDateTime().minus(1, ChronoUnit.MONTHS)
                + " | Leap year: " + LocalDate.now().isLeapYear()
                + " | Server zone: " + ZoneId.systemDefault()
                + " | Shop floor time: " + clock.getZonedDateTime(SHOP_FLOOR_ZONE);
    }
}
