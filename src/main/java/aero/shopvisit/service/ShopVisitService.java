package aero.shopvisit.service;

import aero.shopvisit.declaration.CustomPredicate;
import aero.shopvisit.model.ShopVisit;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * In-memory shop-visit quote book. All seed data is synthetic.
 */
@Service
public class ShopVisitService {

    private static final String FINDING_PREFIX = "FINDING:";

    private List<ShopVisit> shopVisits = new ArrayList<>(Arrays.asList(
            new ShopVisit("SV-24017", "ESN-956201", "CFM56-7B", "Northwind Regional", "Performance restoration", 4850000L, 62),
            new ShopVisit("SV-24023", "ESN-898114", "LEAP-1A", "Contoso Air", "LLP replacement and core refresh", 6420000L, 75),
            new ShopVisit("SV-24031", "ESN-904377", "GE90-115B", "Fabrikam Cargo", "Full overhaul", 9280000L, 96),
            new ShopVisit("SV-24038", "ESN-912650", "GEnx-1B", "Tailspin Express", "Hot section refurbishment", 5310000L, 68)
    ));

    public List<ShopVisit> getAllShopVisits() {
        return shopVisits;
    }

    /**
     * Stream example
     */
    public ShopVisit getShopVisit(String id) {
        return shopVisits.stream().filter(visit -> visit.getId().equals(id)).findFirst().get();
    }

    public void addShopVisit(ShopVisit shopVisit) {
        shopVisits.add(shopVisit);
    }

    /**
     * IntStream example
     */
    public void updateShopVisit(String id, ShopVisit shopVisit) {
        OptionalInt index = IntStream.range(0, shopVisits.size())
                .filter(i -> id.equals(shopVisits.get(i).getId()))
                .findFirst();
        if (index.isPresent()) shopVisits.set(index.getAsInt(), shopVisit);
    }

    /**
     * Lambda example
     */
    public void deleteShopVisit(String id) {
        shopVisits.removeIf(visit -> visit.getId().equals(id));
    }

    /**
     * Calling a functional interface
     */
    public List<ShopVisit> quotesAbove(Long usd) {
        return selectWithPredicate(shopVisits, visit -> visit.getQuoteUsd() > usd);
    }

    private static List<ShopVisit> selectWithPredicate(List<ShopVisit> visits, CustomPredicate<ShopVisit> tester) {
        List<ShopVisit> selected = new ArrayList<>();
        visits.forEach(visit -> {
            if (tester.test(visit)) selected.add(visit);
        });
        return selected;
    }

    /**
     * Comparator example: largest quotes first. Sorts the quote book itself.
     */
    public List<ShopVisit> rankByQuoteValue() {
        shopVisits.sort(Comparator.comparingLong(ShopVisit::getQuoteUsd).reversed());
        return shopVisits;
    }

    public String joinShopVisitIds() {
        List<String> ids = shopVisits.stream().map(visit -> visit.getId()).collect(Collectors.toList());
        return String.join(":", ids);
    }

    /**
     * distinct, sorted and joining on the engine family part of each model.
     */
    public String engineFamilies() {
        return shopVisits.stream()
                .map(visit -> visit.getEngineModel().split("-")[0])
                .distinct()
                .sorted()
                .collect(Collectors.joining(", "));
    }

    /**
     * Pattern.splitAsStream over the joined ids, keeping one engine program's visits.
     */
    public String shopVisitIdsInSeries(String joinedIds, String series) {
        return Pattern.compile(":")
                .splitAsStream(joinedIds)
                .filter(id -> id.startsWith(series))
                .sorted()
                .collect(Collectors.joining(":"));
    }

    /**
     * Regex as a predicate: shop visits whose workscope replaces life-limited parts.
     */
    public String llpWorkscopes() {
        Pattern llp = Pattern.compile(".*LLP.*");
        return shopVisits.stream()
                .filter(visit -> llp.asPredicate().test(visit.getWorkscope()))
                .map(ShopVisit::getId)
                .collect(Collectors.toList())
                .toString();
    }

    public long totalQuotedUsd() {
        return shopVisits.stream().mapToLong(ShopVisit::getQuoteUsd).sum();
    }

    public String averageTatDays() {
        OptionalDouble average = shopVisits.stream().mapToInt(ShopVisit::getTatDays).average();
        return average.isPresent() ? String.format(Locale.US, "%.1f", average.getAsDouble()) : "n/a";
    }

    /**
     * NIO: list the shop document folder (the working directory), try-with-resources.
     */
    public String listShopDocuments() {
        try (Stream<Path> stream = Files.list(Paths.get(""))) {
            return stream
                    .map(String::valueOf)
                    .filter(path -> !path.startsWith("."))
                    .sorted()
                    .collect(Collectors.joining("; "));
        } catch (IOException e) {
            return " Error in IO";
        }
    }

    public String findWorkscopeFiles() {
        try (Stream<Path> stream = Files.find(Paths.get(""), 25, (path, attr) ->
                String.valueOf(path).startsWith("workscope"))) {
            return stream
                    .sorted()
                    .map(String::valueOf)
                    .collect(Collectors.joining("; "));
        } catch (IOException e) {
            return " IO exception ";
        }
    }

    public String walkWorkscopeFiles() {
        try (Stream<Path> stream = Files.walk(Paths.get(""), 5)) {
            return stream
                    .map(String::valueOf)
                    .filter(path -> path.startsWith("workscope"))
                    .sorted()
                    .collect(Collectors.joining("; "));
        } catch (IOException e) {
            return " IO exception ";
        }
    }

    /**
     * BufferedReader lines() stream over the inspection notes.
     */
    public String readInspectionFindings() {
        Path path = Paths.get("workscope-notes.txt");
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            return reader
                    .lines()
                    .filter(line -> line.startsWith(FINDING_PREFIX))
                    .map(line -> line.substring(FINDING_PREFIX.length()).trim())
                    .collect(Collectors.joining(", "));
        } catch (IOException e) {
            return " IO exception ";
        }
    }
}
