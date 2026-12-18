# Java 8 / Spring Boot 2.0 to Java 21 / Spring Boot 3.5

Migration of the shop-visit quoting service from `turbine/java8-base`. Application behaviour is unchanged:
the same 59 tests pass on both stacks and the HTTP parity replay has 0 unexplained mismatches.

## Versions

| Component | Before (`turbine/java8-base`) | After |
|---|---|---|
| Java | 8 | 21 |
| Spring Boot | 2.0.2.RELEASE | 3.5.16 |
| Spring Framework | 5.0.6 | 6.2.19 |
| Servlet container | Tomcat 8.5.31 (`javax.servlet`) | Tomcat 10.1.55 (Jakarta Servlet 6) |
| Jackson | 2.9.5 | 2.21.4 |
| H2 | 1.4.197 | 2.3.232 |
| JUnit / Mockito | JUnit 5.1 via surefire 2.22.2, Mockito 2 | JUnit 5 and Mockito 5 from the Boot BOM |
| Maven wrapper | 3.3.9 | 3.9.9 |
| Gradle wrapper / build | 4.6, `buildscript` + `compile` | 8.14.3, `plugins {}` + `implementation`, Java 21 toolchain |
| CI | Build and test on JDK 8 | Build and test on JDK 21, SonarQube on JDK 21 |

## Breaking changes resolved

| Change | Fix |
|---|---|
| `RestTemplateBuilder.setConnectTimeout(int)` / `setReadTimeout(int)` removed in Boot 3 | `connectTimeout(Duration)` / `readTimeout(Duration)` |
| Boot 3.4+ builds `RestTemplate` on the JDK `HttpClient`, whose read timeout covers the whole response | `ClientHttpRequestFactoryBuilder.simple()` keeps the 5 s timeout per read |
| Jackson 2.11+ writes the error `timestamp` offset as `+00:00` (Java 8 build: `+0000`) | `WebConfig` sets `StdDateFormat().withColonInTimeZone(false)` |
| `JdbcTemplate.query(String, Object[], RowMapper)` deprecated in Spring 5.3 | varargs `query(String, RowMapper, Object...)` |
| Trailing-slash matching off by default in Spring Framework 6 (`/shop-visits/` returned 404) | `WebConfig` turns it back on |
| Boot 2.3+ hides exception messages in error bodies | `server.error.include-message=always` |
| Boot 2.2+ disables the `_method` form override (`POST _method=DELETE` returned 405) | `spring.mvc.hiddenmethod.filter.enabled=true` |
| `@MockBean` deprecated in Boot 3.4 | `@MockitoBean` from Spring Framework 6.2 |
| `@ExtendWith(SpringExtension.class)` needed on Boot 2.0 test slices | Removed; Boot 3 test annotations include it |
| Explicit JUnit Jupiter and surefire/failsafe 2.22.2 pins | Removed; managed by the Boot 3.5 BOM |
| `Collectors.toList()` for the engine seed rows | `Stream.toList()` |

No `javax.*` imports existed in application code, so the Jakarta move is entirely inside the Boot starters.
The service uses neither Spring Security nor Spring Data, so neither was added.

## Tests

| | JDK 8 / Boot 2.0 (`turbine/java8-base`) | JDK 21 / Boot 3.5 (this branch) |
|---|---|---|
| Build | `mvn clean verify`: success | `./mvnw clean verify`: success (Gradle `build` also passes) |
| Unit and slice tests | 43 run, 43 passed | 43 run, 43 passed |
| Integration tests | 16 run, 16 passed | 16 run, 16 passed |
| Skipped or disabled | 0 | 0 |

Test code changes are limited to the annotation swaps above; no assertion changed.

## HTTP parity

`parity/capture.py` starts each jar on a free loopback port, with a local price-index stub and the same
synthetic working directory, replays the 34 requests in `parity/cases.json` (reads, a full
create/update/delete cycle, the ranking side effect, error paths, the UI page, the form override and a malformed JSON body),
and records status, media type, charset and normalized body. `00-startup.json` records the startup
feed call and engine-registry query.

| | Result |
|---|---|
| Cases compared | 35 (34 requests + startup) |
| Identical | 13 |
| Accepted differences | 22 |
| Unexplained mismatches | 0 |

Accepted differences (`parity/accepted-differences.json`):

- 22 JSON responses no longer carry `;charset=UTF-8` (Spring 5.2+, RFC 8259). Media type and bytes are the same.
- 4 framework error messages are worded differently (bad number, unsupported content type, unknown path, malformed JSON: the Jackson parser detail after 'nested exception is' is gone). Status, `error` and `path` are unchanged, and each message must match the recorded Java 21 wording exactly.

## Reproduce

```bash
# Before: JDK 8 on the base commit this branch was migrated from (the one parity/baseline was captured on)
git fetch origin turbine/java8-base
git worktree add --detach /tmp/java8-base "$(git merge-base HEAD FETCH_HEAD)"
(cd /tmp/java8-base && JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64 mvn -B clean verify)
python3 parity/capture.py --java /usr/lib/jvm/java-8-openjdk-amd64/bin/java --jar /tmp/java8-base/target/shop-visit-quoting-0.1.0.jar --out parity/baseline

# After: JDK 21 on this branch
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./mvnw -B clean verify
python3 parity/capture.py --java /usr/lib/jvm/java-21-openjdk-amd64/bin/java --jar target/shop-visit-quoting-0.1.0.jar --out parity/java21
python3 parity/compare.py parity/baseline parity/java21
```

## Caveats

- Trailing-slash matching uses a setting deprecated in Spring Framework 6; clients should move to canonical paths.
- Error bodies still include exception messages, and the `_method` override is still on with no authentication, as on Java 8. Both are kept for parity and are worth revisiting.
- A form `POST` with `_method=GET` is no longer honoured (Spring 5.1+ only overrides to PUT, DELETE or PATCH); no client of this service sends it.
- Unknown shop-visit ids still return 500 rather than 404, as on Java 8.
