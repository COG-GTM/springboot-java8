# Migration: Java 8 / Spring Boot 2.0 -> Java 21 / Spring Boot 3.5

## Versions

| | Before | After |
|---|---|---|
| Java (compile target / runtime) | 1.8 / JDK 8 | 21 (`maven.compiler.release` via `java.version`) / JDK 21 |
| Spring Boot | 2.0.2.RELEASE | 3.5.16 |
| Spring Framework | 5.0.6 | 6.2.19 |
| Servlet API / Tomcat | `javax.servlet` 3.1 / Tomcat 8.5 | `jakarta.servlet` 6.0 / Tomcat 10.1.55 |
| H2 | 1.4.197 | 2.3.232 |
| Tests | none | JUnit 5 (Jupiter), Mockito 5, AssertJ, MockMvc, `@SpringBootTest` |
| Maven build | `packaging=pom` (nothing compiled), Maven wrapper 3.3.9 | `packaging=jar`, Surefire + Failsafe 3.x, Maven wrapper 3.9.9 |
| Gradle build | Gradle 4.6, `compile`/`testCompile` | Gradle 8.14.3, `implementation`, Java 21 toolchain |
| CI / Sonar | JDK 8, `sonar.java.source=8` | JDK 21, `sonar.java.source=21` |

## Breaking changes resolved

1. **Build did not compile the app.** `pom.xml` used `packaging=pom`; changed to `jar` (separate commit, before the migration).
2. **Startup crashed on a dead external service.** The startup quote lookup now reads `quoter.url` (default `http://localhost:8089/api/random`), has 5 s connect/read timeouts, and logs a warning instead of failing when the service is unreachable.
3. **`javax` -> `jakarta`.** The app has no direct `javax.*` imports; the Servlet/Tomcat stack moves to `jakarta.*` through the Boot 3 starters.
4. **Trailing-slash matching removed in Spring Framework 6.** `GET /topic/` returned the list on Boot 2.0; `hello.config.WebConfig` turns `setUseTrailingSlashMatch(true)` back on so existing clients keep working.
5. **Error messages hidden by default since Boot 2.3.** `server.error.include-message=always` (`src/main/resources/application.properties`) keeps the `message` field the Java 8 build returned.
6. **`_method` form override off by default since Boot 2.2.** `spring.mvc.hiddenmethod.filter.enabled=true` keeps POST forms with `_method=DELETE` working as in the Java 8 build (parity cases 31-32). `_method=PUT` with a form body returned 415 on both stacks, because the update needs a JSON body.
7. **Deprecated JDBC API.** `JdbcTemplate.query(sql, Object[], RowMapper)` replaced with the varargs form; `Collectors.toList()` with `Stream.toList()`.
8. **Test APIs.** `@MockBean` (deprecated in Boot 3.4) replaced with `@MockitoBean`; `SpringExtension` registration dropped (implied by the Boot test annotations).
9. **Removed** `spring-boot-properties-migrator` (only useful during a 1.x -> 2.x move).

No Spring Security or Spring Data modules are used by this application, so none were added.

## Test parity

| Build | JDK / Maven | Unit tests | Integration tests | Endpoints compared | Unexplained mismatches |
|---|---|---|---|---|---|
| Before: Boot 2.0.2 | JDK 8 / Maven 3.6.3 | 43/43 pass | 15/15 pass | 32 requests + startup | baseline |
| After: Boot 3.5.16 | JDK 21 / Maven 3.9.9 | 43/43 pass | 15/15 pass | 32 requests + startup | 0 |

The same 58 tests (no test removed, disabled or skipped) ran on both stacks. The Gradle build (`./gradlew build`, JDK 21) also passes.

**HTTP parity harness** (`parity/`): `capture.py` starts the jar with a local synthetic quote stub, replays `parity/cases.json` (CRUD, filters, sort, string/file/date reports, error paths, static content), and stores status, media type, charset and normalized body per request. `compare.py` diffs two captures field by field.

Result: 33 cases, 11 identical, 22 with documented differences only (`parity/accepted-differences.json`), 0 unexplained:

- **`charset`**: Spring 5.2+ sends `application/json` without `;charset=UTF-8` (JSON is always UTF-8 per RFC 8259). Media type and body unchanged. 18 cases.
- **Framework error wording** for 3 error responses (bad path variable, unsupported media type, unknown path) and the 406 Whitelabel page for an HTML client on `/`. Status, `error` and `path` fields unchanged.

CI (`.github/workflows/build.yml`) runs `./mvnw -B clean verify` on JDK 21 and the parity comparison on every pull request.

## Reproduce

```bash
# Before: build the pre-migration commit in a worktree, then replay the current cases against it
git worktree add /tmp/java8-baseline e9a0117
(cd /tmp/java8-baseline && JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64 /usr/share/maven/bin/mvn -B clean verify)
python3 parity/capture.py --java /usr/lib/jvm/java-8-openjdk-amd64/bin/java --jar /tmp/java8-baseline/target/gs-spring-boot-0.1.0.jar --out parity/baseline

# After
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 mvn -B clean verify
python3 parity/capture.py --java /usr/lib/jvm/java-21-openjdk-amd64/bin/java --jar target/gs-spring-boot-0.1.0.jar --out parity/java21
python3 parity/compare.py parity/baseline parity/java21
```

## Decisions for a reviewer

- `server.error.include-message=always` preserves the old API contract but exposes exception messages; consider switching to the Boot 3 default once clients no longer read `message`.
- Trailing-slash matching uses an API deprecated in Spring Framework 6; plan to move clients to `/topic` and remove `WebConfig`.
- A form POST with `_method=GET` to `/topic` listed topics on Java 8 but returns 415 now: Spring Framework 5.1+ only lets the form override set PUT, DELETE or PATCH. Restoring it needs a custom filter.
- Behaviour kept as-is and pinned by tests (not fixed in this migration): unknown topic ids return 500, not 404; `setDate`/`setDateAndTime` take the year as the first argument.
- Tomcat comes from the Boot 3.5.16 BOM (10.1.55); newer 10.1.x patch releases exist and can be pinned with `<tomcat.version>` if a security advisory requires it.
- All data in the code, tests and fixtures is synthetic.
