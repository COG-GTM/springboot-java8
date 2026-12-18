# Migration notes: parity cases vs Spring Boot 2.7 / 3.x

Plan step `s1.2`. Maps each case in `parity/cases.json` (plus the `00-startup` capture) to the
behaviour changes expected when moving from the Java 8 baseline (Spring Boot 2.0.2, Spring
Framework 5.0.6, Jackson 2.9.5, Tomcat 8.5.31, H2 1.4.197) to Boot 2.7 and Boot 3.x.

Every hypothesis from the ticket was checked by running the harness, not just by reading release notes.

## How this was checked

Scratch builds outside the repo (no application code in this branch was changed):

| Run | Build | JDK | Libraries in the jar | Source edits |
|---|---|---|---|---|
| `base` | this branch as-is | 8 | Boot 2.0.2, Spring 5.0.6, Jackson 2.9.5, H2 1.4.197 | none |
| `b27` | parent `2.7.18` | 8 and 21 | Spring 5.3.31, Jackson 2.13.5, Tomcat 9.0.83, H2 2.1.214 | `setConnectTimeout`/`setReadTimeout` take `Duration.ofMillis(...)` (needed to compile) |
| `b33` | parent `3.3.4`, `java.version` 21 | 21 | Spring 6.1.13, Jackson 2.17.2, Tomcat 10.1.30, H2 2.2.224 | same `Duration` change |
| `b27r` / `b33r` | as above, plus the restoring knobs from the [knob table](#restoring-knobs) (`b27r`: K1 K2 K3 K7; `b27k4`: K1 K3 K4 K7; `b33r`: K1 K3 K4 K5 K7) | as above | as above | as above |
| `b3412` / `b358` | parent `3.4.12` / `3.5.8`, otherwise as `b33r` | 21 | Spring 6.2.x | as `b33r`; used only to run `PriceIndexUnavailableIT` |

Each run used `parity/capture.py` (same fixture cwd, price-index stub, `-Duser.timezone=Etc/UTC`). Then each was diffed
with `parity/compare.py parity/baseline <out>`:

```
base     (Boot 2.0.2, JDK 8):  compared 35 cases: 35 identical, 0 accepted differences, 0 unexplained mismatches
b27      (Boot 2.7.18, JDK 8): compared 35 cases: 11 identical, 0 accepted differences, 40 unexplained mismatches
b27      (Boot 2.7.18, JDK 21): identical to the JDK 8 run of b27 (compare.py: 35 identical)
b33      (Boot 3.3.4, JDK 21): compared 35 cases: 11 identical, 0 accepted differences, 42 unexplained mismatches
b27r     (Boot 2.7 + K2):      compared 35 cases: 33 identical, 0 accepted differences, 2 unexplained mismatches   (28 charset from force-response, 34 Jackson wording)
b27k4    (Boot 2.7 + K4):      compared 35 cases: 34 identical, 0 accepted differences, 1 unexplained mismatches   (34 Jackson wording)
b33r     (Boot 3.3 + knobs):   compared 35 cases: 31 identical, 0 accepted differences, 4 unexplained mismatches   (11, 26, 27, 34 message wording)
```

The JDK 8 and JDK 21 runs of Boot 2.7 produce the same output. Every recorded difference comes from the
Spring/Boot/Jackson upgrade, not from JDK 21.

## Hypotheses: verdicts

| # | Hypothesis | Verdict | Evidence |
|---|---|---|---|
| H1 | `05` `/shop-visits/` breaks because Spring 6 disables trailing-slash matching | **Confirmed, Boot 3 only** | 2.7: identical. 3.3: `200` -> `404`, body becomes the error JSON. |
| H2 | `08` `/shop-visits/SV-24031.json` changes because suffix pattern matching was removed | **Refuted for routing** | Boot 2.0 already sets `spring.mvc.pathmatch.use-suffix-pattern=false`, so the baseline already binds `id=SV-24031.json` and returns `500 No value present`. 2.7 and 3.3 route it the same way. Only the error-body changes (H4) apply. Do **not** turn suffix matching on: that would change the case to `200`. |
| H3 | `31` `_method=DELETE` stops working (`HiddenHttpMethodFilter` off since Boot 2.2) | **Confirmed, 2.7 and 3.3** | Without the filter, the POST reaches `getShopVisit` because its `@RequestMapping("/shop-visits/{id}")` has no method restriction. The response becomes `200` with SV-24017 JSON instead of an empty `200`. SV-24017 is not deleted, so `32` and `33` also change. |
| H4 | `07 08 11 25 26 34` error bodies: `message` omitted, `nested exception is` dropped, timestamp format changed | **Confirmed, with additions** | `message` disappears in 2.7 and 3.3 for `07 08 11 25 26 27 34`. Note that `27` is affected too. The timestamp changes from `+0000` to `+00:00`: Jackson 2.11+ `StdDateFormat` adds a colon to the offset. In 3.3, `11 26 27 34` also change wording. JSON responses also lose `charset=UTF-8` (H7). |
| H5 | `14` tat-clock and `13` shop-documents change on JDK 21 (toString, default zone, walk/find order) | **Refuted under the harness** | Identical in 2.7/JDK 21 and 3.3/JDK 21. On JDK 21 the raw `LocalDateTime.now()` has nanosecond digits (`...30.571393001`) instead of milliseconds (`...30.948`). The harness's ISO regex (`\.\d+`) and `ExpectedReports.TAT_CLOCK_PATTERN` (`[\d:.]+`) both absorb this. The zone is pinned by `-Duser.timezone=Etc/UTC`. `ShopVisitService` sorts the `Files.list`/`find`/`walk` results, so ordering is deterministic. |
| H6 | Startup: `RestTemplateBuilder.setConnectTimeout(int)`/`setReadTimeout(int)` removed in Boot 3; `JdbcTemplate.query(String, Object[], RowMapper)` deprecated; H2 2.x rejects `DROP TABLE engines IF EXISTS` / `SERIAL` | **Partly confirmed** | The `int` overloads are already gone in **Boot 2.7.18**, not just Boot 3 (compile error `int cannot be converted to java.time.Duration`). `query(String, Object[], RowMapper)` compiles with a deprecation warning on Spring 5.3.31 and 6.1.13. H2 2.1.214 and 2.2.224 both accept the DDL: `00-startup` is identical (2 engine rows logged, price index loaded). **Addition:** from Boot 3.4, `RestTemplateBuilder` auto-detects the request factory and picks `JdkClientHttpRequestFactory`, so `PriceIndexUnavailableIT.priceFeedTimeoutAppliesPerReadNotToTheWholeResponse` fails on 3.4.12 and 3.5.8 (passes on 3.3.4). The startup capture does not show this; see K8. |
| H7 | *(new)* JSON responses drop `charset=UTF-8` | **New finding, 2.7 and 3.3** | Since Spring 5.2, `MappingJackson2HttpMessageConverter` writes `application/json` without a charset. Every JSON case (including error bodies) changes `charset: "UTF-8"` -> `null`. |
| H8 | *(new)* Error `message` wording in Boot 3 | **New finding, 3.3 only** | With `include-message` restored, these still differ: `11` drops `nested exception is java.lang.NumberFormatException:`; `26` becomes `Content-Type '...' is not supported.`; `27` becomes `No static resource no/such/path.` (Spring 6.1 `NoResourceFoundException`, so Boot 3.2+; Boot 3.0/3.1 were not run); `34` drops the Jackson cause and location. In 2.7, only `34` differs: the Jackson location reads `(org.springframework.util.StreamUtils$NonClosingInputStream); line: 1, column: 19` instead of `(PushbackInputStream); ... column: 37`. |

## Per-case table

"Change?" means the recorded response in `parity/baseline/` is expected to differ **with default settings**.
H-numbers refer to the verdict table above.

| Case | Request | Boot 2.7 change? | Boot 3.x change? | Fields that differ (observed) | Why | Restoring knob |
|---|---|---|---|---|---|---|
| 00-startup | app startup | no (after compile fix) | no (after compile fix) | none | H6: H2 2.x accepts `DROP TABLE engines IF EXISTS` and `SERIAL`; feed fetch unchanged | Code: `builder.setConnectTimeout(Duration.ofMillis(...)).setReadTimeout(Duration.ofMillis(...))` (needed from 2.7). On Boot 3.4+ also K8 (keep `SimpleClientHttpRequestFactory`). Optional: `jdbcTemplate.query(sql, rowMapper, "CFM56-7B")` to clear the deprecation. |
| 01-greeting-default | GET `/greeting` | yes | yes | `charset` | H7 | Jackson converter default charset ([knob K4](#restoring-knobs)) |
| 02-greeting-name | GET `/greeting?name=Planner` | yes | yes | `charset` | H7 | K4 |
| 03-greeting-counter | GET `/greeting` | yes | yes | `charset` | H7 | K4 |
| 04-shop-visit-list | GET `/shop-visits` | yes | yes | `charset` | H7 | K4 |
| 05-shop-visit-list-trailing-slash | GET `/shop-visits/` | yes | yes | 2.7: `charset`; 3.x: `status` 200->404, `body`, `charset` | H7; H1 (Spring 6 trailing-slash matching off) | K4 + K5 (trailing-slash match) |
| 06-shop-visit-get | GET `/shop-visits/SV-24031` | yes | yes | `charset` | H7 | K4 |
| 07-shop-visit-get-unknown | GET `/shop-visits/SV-00000` | yes | yes | `body.message` missing, `body.timestamp` `+0000`->`+00:00`, `charset` | H4, H7 | K1 + K3 + K4 |
| 08-shop-visit-get-dotted-id | GET `/shop-visits/SV-24031.json` | yes | yes | `body.message` missing, `body.timestamp`, `charset` (routing unchanged) | H4, H7 (H2 refuted) | K1 + K3 + K4. No pathmatch knob. |
| 09-quote-above | GET `/shop-visits/quote-above/6000000` | yes | yes | `charset` | H7 | K4 |
| 10-quote-above-zero | GET `/shop-visits/quote-above/0` | yes | yes | `charset` | H7 | K4 |
| 11-quote-above-not-a-number | GET `/shop-visits/quote-above/lots` | yes | yes | `body.message` missing, `body.timestamp`, `charset`; 3.x wording after K1 | H4, H7, H8 | K1 + K3 + K4; 3.x wording: K6 |
| 12-quote-summary | GET `/reports/quote-summary` | no | no | none | `text/plain` via `StringHttpMessageConverter` keeps `charset=UTF-8` | - |
| 13-shop-documents | GET `/reports/shop-documents` | no | no | none | H5 refuted: results are sorted; fixture cwd is fixed | Keep `parity/fixture-cwd` and the explicit `.sorted()` calls |
| 14-tat-clock | GET `/reports/tat-clock` | no (normalized) | no (normalized) | none after normalization; raw fraction is nanoseconds on JDK 9+ | H5: precision masked by the harness regex; zone pinned | Keep `-Duser.timezone=Etc/UTC` in `capture.py`. Optional (code): truncate `LocalDateTime.now()` to millis if raw output must match. |
| 15-shop-visit-add | POST `/shop-visits` (JSON) | no | no | none | empty `200`, no content type | - |
| 16-shop-visit-list-after-add | GET `/shop-visits` | yes | yes | `charset` | H7 | K4 |
| 17-shop-visit-update | PUT `/shop-visits/SV-24045` | no | no | none | empty `200` | - |
| 18-shop-visit-get-updated | GET `/shop-visits/SV-24045` | yes | yes | `charset` | H7 | K4 |
| 19-shop-visit-update-unknown | PUT `/shop-visits/SV-00000` | no | no | none | empty `200` (update is a no-op) | - |
| 20-shop-visit-delete | DELETE `/shop-visits/SV-24045` | no | no | none | empty `200` | - |
| 21-shop-visit-delete-unknown | DELETE `/shop-visits/SV-00000` | no | no | none | empty `200` | - |
| 22-shop-visit-list-after-delete | GET `/shop-visits` | yes | yes | `charset` | H7 | K4 |
| 23-shop-visit-ranked | GET `/shop-visits/ranked` | yes | yes | `charset` | H7 | K4 |
| 24-shop-visit-list-after-rank | GET `/shop-visits` | yes | yes | `charset` | H7 | K4 |
| 25-post-no-body | POST `/shop-visits`, no body | yes | yes | `body.message` missing, `body.timestamp`, `charset` | H4, H7 (wording unchanged in 3.x) | K1 + K3 + K4 |
| 26-post-text-plain | POST `/shop-visits` `text/plain` | yes | yes | `body.message` missing, `body.timestamp`, `charset`; 3.x wording after K1 | H4, H7, H8 | K1 + K3 + K4; 3.x wording: K6 |
| 27-unknown-path | GET `/no/such/path` | yes | yes | `body.message` missing, `body.timestamp`, `charset`; wording after K1 on Boot 3.2+ (Spring 6.1+; observed on 3.3.4, not checked on 3.0/3.1) | H4, H7, H8 (Spring 6.1 `NoResourceFoundException`) | K1 + K3 + K4; 3.x wording: K6 |
| 28-static-index | GET `/index.html` | no | no | none (but K2 would add `charset=UTF-8`) | static resource | Do **not** use `server.servlet.encoding.force-response=true` for H7. Use K4. |
| 29-shop-visit-list-json-accept | GET `/shop-visits` `Accept: application/json` | yes | yes | `charset` | H7 | K4 |
| 30-root-html-accept | GET `/` `Accept: text/html` | no | no | none | welcome page unchanged | - |
| 31-form-method-override-delete | POST `/shop-visits/SV-24017` `_method=DELETE` | yes | yes | `body` ''->SV-24017 JSON, `mediaType` ''->`application/json`; also `charset` null->`UTF-8` if K4 is on without K7 | H3 | K7 `spring.mvc.hiddenmethod.filter.enabled=true` |
| 32-shop-visit-list-after-form-delete | GET `/shop-visits` | yes | yes | `body` (SV-24017 still present), `charset` | H3 cascade, H7 | K7 + K4 |
| 33-quote-summary-after-changes | GET `/reports/quote-summary` | yes | yes | `body` (SV-24017 still counted) | H3 cascade | K7 |
| 34-post-malformed-json | POST `/shop-visits` malformed JSON | yes | yes | `body.message` missing, `body.timestamp`, `charset`; wording after K1 in both | H4, H7, H8 | K1 + K3 + K4; wording: K6 (in 2.7 too) |

Summary: 24 of 34 cases change on Boot 2.7 and the same 24 on 3.x (on 3.x, `05` also changes status to 404). With K1, K3, K4, K5 and K7, the
remaining differences are only the error `message` wording: case `34` on 2.7, and cases `11 26 27 34` on 3.x.

## Restoring knobs

| Knob | Setting / code | Restores | Verified |
|---|---|---|---|
| K1 | `server.error.include-message=always` | `message` in error bodies (Boot 2.3+ default `never`) | 2.7 and 3.3 |
| | *Security trade-off:* this keeps the baseline's exposure of internal exception text to callers (e.g. `25` shows a Java handler signature). Boot changed the default to hide it. The alternative is to accept the missing `message` in `parity/accepted-differences.json` and update `ApiEndpointsIT`. Use one entry per case with exact `"from": "<baseline message>", "to": "<missing>"`, so a changed message is not masked too. Do not use `requireValue: true` here: it never accepts a missing value. Both checked with `compare.py`. Decide in the migration step. | | |
| K2 | `server.servlet.encoding.force-response=true` | JSON `charset`, but also adds `charset=UTF-8` to `28-static-index` | 2.7 (rejected: breaks 28) |
| K3 | `spring.jackson.date-format=yyyy-MM-dd'T'HH:mm:ss.SSSZ` (or a `Jackson2ObjectMapperBuilderCustomizer` with `new StdDateFormat().withColonInTimeZone(false)`) | error `timestamp` `+0000` form pinned by the harness and `ApiEndpointsIT` | 2.7 and 3.3 (`date-format`) |
| K4 | `WebMvcConfigurer.extendMessageConverters`: call `setDefaultCharset(StandardCharsets.UTF_8)` on every `MappingJackson2HttpMessageConverter` | `charset=UTF-8` on JSON responses, including error bodies, without touching static resources | 2.7 (`b27k4`: `28` stays identical) and 3.3 |
| K5 | `WebMvcConfigurer.configurePathMatch`: `configurer.setUseTrailingSlashMatch(true)` (deprecated in 6.0, still honoured in 6.1), or add the `"/shop-visits/"` alias to **every** `/shop-visits` mapping (`getAllShopVisits` and `addShopVisit`). Aliasing only `getAllShopVisits` (no method restriction) would make `POST /shop-visits/` return the list with `200` instead of saving. The alias option restores only `/shop-visits/` (the one parity case). Every other route (`/shop-visits/{id}/`, `/greeting/`, `/reports/.../`, ...) still returns 404 with a trailing slash, so prefer the configurer, which restores matching for all routes | `05` on Boot 3 | 3.3 (configurer) |
| K6 | No property exists. Either add `parity/accepted-differences.json` entries. Each entry needs `field: "response.body.message"`, `cases` as a list of capture **filenames** (`11-quote-above-not-a-number.json`, `26-post-text-plain.json`, `27-unknown-path.json`, `34-post-malformed-json.json`) or `"*"`, a `reason`, and preferably exact `from`/`to` values per case. Without `from`/`to` (only `requireValue: true`), any later non-empty wording change would also be accepted. `compare.py` reads `rule["cases"]` unconditionally and matches it against filenames, not case numbers., or add a custom `ErrorAttributes` that rewrites messages | message wording in `11 26 27 34` (3.x) and `34` (2.7) | n/a (decision for the migration step) |
| K7 | `spring.mvc.hiddenmethod.filter.enabled=true` | `31` form override, and the cascades in `32` and `33` | 2.7 and 3.3 |
| | *Security trade-off:* with the filter on, a cross-origin HTML form can POST `_method=DELETE` without a CORS preflight and reach `deleteShopVisit` (the baseline, Boot 2.0, had no CSRF or origin check). Resolved in s2.3 (decision `d-csrf`, origin check): `SameOriginFormFilter` runs before `HiddenHttpMethodFilter` and returns `403` for POSTs with a form media type or `_method` parameter whose `Origin` (or else `Referer`) is not the app's own origin or listed in `shopvisit.allowed-origins`. Requests with neither header (curl, the parity harness) still pass, so `31`-`33` are unchanged. Direct `DELETE`s remain open because the API has no authentication. | | |
| K8 | `spring.http.client.factory=simple` (Boot 3.4+), or code: `builder.requestFactory(SimpleClientHttpRequestFactory.class)` | `RestTemplate` keeps `SimpleClientHttpRequestFactory` on Boot 3.4+ (`PriceIndexUnavailableIT`) | 3.4.12 and 3.5.8 (property) |
| - | `Duration` overloads on `RestTemplateBuilder` | compile on Boot 2.7+ (`00-startup`) | 2.7 and 3.3 |

## Test impact (same root causes)

With default settings, these existing tests are expected to fail after the upgrade. Each is fixed by the knob named:
- `ApiEndpointsIT.unknownShopVisitIsAServerErrorWithTheDefaultErrorBody`: asserts `message` (K1) and a `+0000` timestamp (K3).
- `ApiEndpointsIT.collectionAlsoAnswersWithTrailingSlash`: Boot 3 trailing slash (K5).
- `PriceIndexUnavailableIT.priceFeedTimeoutAppliesPerReadNotToTheWholeResponse`: Boot 3.4+ picks `JdkClientHttpRequestFactory` (K8).

Build note: the pinned `maven-surefire-plugin`/`maven-failsafe-plugin` `2.22.2` cannot discover tests with the JUnit 5.12 that Boot 3.5.8 brings (`OutputDirectoryProvider not available`). Raise the pins to 3.x (3.5.2 was used here) or drop them to inherit Boot's versions.

## Applied on Boot 3.5 / JDK 21 (s3.2)

- `05` (K5, d-trailing-slash): a `RequestMappingHandlerMapping` subclass (via `WebMvcRegistrations`) retries a lookup path ending in `/` without it when nothing matched, for every route and method. No deprecated API: `setUseTrailingSlashMatch` is deprecated in 6.0 and removed in Spring 7. Spring 6.2 `UrlHandlerFilter` was also rejected: it runs before MVC's path cleanup, so `/shop-visits//` and `/shop-visits/;v=1` (both 200 on Boot 2.0) returned 404.
- `27`: a `DefaultErrorAttributes` subclass writes `No message available` when the error is `NoResourceFoundException`, as Boot 2.0's bare 404 did. Only applies while `message` is included.
- `11`, `26`, `34`: Spring 6 wording, recorded with exact `from`/`to` in `parity/accepted-differences.json` (sign-off in s4.1; `34` still under d-case34-wording). Result: 32 identical, 3 accepted, 0 unexplained.

## Older upgrade branches

`origin/chore/java17-spring-boot-2.7.18` and `origin/devin/1776110191-upgrade-java21` predate the current layout. They
still use package `hello` (`src/main/java/hello/Application.java`, `HelloController`, ...), so they are
reference only and not a starting point for `migration/java21-boot3`.
