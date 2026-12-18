# Shop Visit Quoting Service

A small engine workscope and shop-visit quoting service: airline engines are inducted into the shop,
each shop visit carries a workscope, a quoted price and a promised turnaround (TAT). All operators,
engine serial numbers, prices and inspection findings are synthetic demo data.

Stack: Java 21, Spring Boot 3.5, embedded Tomcat 10.1, H2. See [MIGRATION.md](MIGRATION.md) for the move from Java 8 / Spring Boot 2.0.

## Build and run

Requires JDK 21 (the Maven wrapper downloads Maven).

```
./mvnw clean verify                                # unit + integration tests
java -jar target/shop-visit-quoting-0.1.0.jar      # http://localhost:8080/
```

On startup the service loads the material price index from `material.price-index.url`
(default `http://localhost:8089/api/price-index`) and seeds an in-memory engine registry.
If the feed is unreachable it logs a warning and keeps running.

## UI

`GET /` serves the quoting page: the quote book, totals and a form to add a workscope quote.

## API

| Method | Path | Description |
|---|---|---|
| GET | `/greeting?name=` | Welcome message with a request counter |
| GET | `/shop-visits` | All shop visits |
| GET | `/shop-visits/{id}` | One shop visit |
| POST | `/shop-visits` | Add a shop visit (JSON body) |
| PUT | `/shop-visits/{id}` | Replace a shop visit (JSON body) |
| DELETE | `/shop-visits/{id}` | Withdraw a shop visit |
| GET | `/shop-visits/quote-above/{usd}` | Shop visits quoted above a threshold |
| GET | `/shop-visits/ranked` | Rank the quote book by quote value, largest first |
| GET | `/reports/quote-summary` | Ids, engine families, LLP workscopes, total quoted, average TAT |
| GET | `/reports/shop-documents` | Shop document folder listing and inspection findings |
| GET | `/reports/tat-clock` | Shop clock, quote validity and shop-floor local time |

Example body:

```json
{"id":"SV-24045","esn":"ESN-900001","engineModel":"LEAP-1B","operator":"Northwind Regional",
 "workscope":"Performance restoration","quoteUsd":5100000,"tatDays":70}
```

## HTTP parity harness

`parity/` replays `parity/cases.json` against a running jar and records status, media type,
charset and normalized body for each request; `parity/baseline/` holds the Java 8 recording and `parity/java21/` the Java 21 one.

```
python3 parity/capture.py --java "$JAVA_HOME/bin/java" --jar target/shop-visit-quoting-0.1.0.jar --out parity/out
python3 parity/compare.py parity/baseline parity/out
```
