# NestFinder: Code Review (suggestions only)

Scope: static read-only review. No code was changed, built, or run. Secret values are deliberately **not** reproduced; only file and line are given. Paths are relative to `src/main/java/com/example/demo/` unless stated.

## High severity

### H1. Hardcoded credentials in source control
- **Where:** `Service/MongoConfig.java:18` (full MongoDB connection string including user and password); `src/main/resources/application.properties` lines 4 (Mongo URI), 5-7 (Cloudinary name/key/secret) and 19 (Google OAuth client secret). These are literal values, not `${ENV}` placeholders. Whether they are live is **TODO: confirm**, but assume so.
- **Why it matters:** Anyone with repo access (and git history, which keeps old values) can read/write the production database, use the Cloudinary account, and impersonate the OAuth client.
- **Fix:** Rotate all of these credentials. Replace with `${MONGODB_URI}`, `${CLOUDINARY_*}`, `${GOOGLE_CLIENT_*}` placeholders sourced from the host's secret store (Azure App Service settings / Key Vault, etc.). Consider scrubbing history (`git filter-repo`) after rotation.
- **Related (Medium):** `MongoConfig` also overrides `spring.data.mongodb.uri` and hardcodes the DB name, so configuration cannot be changed per environment and **tests/local runs hit production** (see T1). Delete the custom `MongoConfig` and set `spring.data.mongodb.uri` / `spring.data.mongodb.database`.

### H2. `/admin/getuser` is publicly accessible and likely leaks password hashes
- **Where:** `WebSecurityConfigration.java:52` (listed in `permitAll`, which is matched before `/admin/**` at line 56); `Controller/ShowingController.java:29-34`; `model/Usermodel.java:46-52, 76-77`.
- **Issue:** Any anonymous caller can list every user (username, email, role). Additionally `@JsonIgnore` is on the field `Password` (capital P) while the getter `getPassword()` maps to JSON property `password`, so the annotation probably does not hide it and the BCrypt hash may be serialized. The same entity is returned by `/adduser` (`UserDatacontroller.java:31-36`). Please verify by calling the endpoint in a safe environment.
- **Fix:** Remove `/admin/getuser` from `permitAll`; return a `UserSummaryDto` (id, username, role) instead of the entity; rename field to `password` and put `@JsonIgnore` on the getter or stop returning entities.

### H3. Unauthenticated write endpoint with unvalidated file upload
- **Where:** `WebSecurityConfigration.java:48` (`/add` permitAll), `Controller/Controlleraddhouse.java:19-36`, `cloud/CloudinaryService.java:21-25`.
- **Issue:** Anyone can create listings and upload up to 10 MB files to your Cloudinary account (cost, spam, abuse). No check of content type, size beyond the global limit, empty file, or field lengths. Listings are not tied to a user.
- **Fix:** Require authentication (`hasAnyRole`), validate content type/extension and size, use Bean Validation on a request DTO, add rate limiting, and store `ownerId` on the listing.

### H4. Role handling is inconsistent (functional and security risk)
- **Where:** `Service/UserDataservice.java:28` (stores `"USER"`), `CoustomOauth2Successhandler.java:57,72-74` (stores/uses `"ROLE_USER"` and uses it directly as the authority), `CustomUserDetails.java:26` (prepends `ROLE_`), `CoustomOauth2Successhandler.java:86` (checks `"ROLE_ADMIN"`).
- **Issue:** Google users' DB role `ROLE_USER` becomes `ROLE_ROLE_USER` if they ever go through `CustomUserDetails`; a form-registered user returning via Google gets an authority named `USER` (no prefix), so `hasRole("USER")` at `WebSecurityConfigration.java:57` fails; an admin stored as `ADMIN` is not redirected to the admin dashboard by the OAuth handler. Behaviour depends on how each account was created.
- **Fix:** Store one canonical form (e.g. `USER`/`ADMIN`) and add the `ROLE_` prefix in exactly one place. Migration of existing rows **needs testing**.

### H5. CSRF disabled with cross-site session cookies
- **Where:** `WebSecurityConfigration.java:35`; `application.properties:14-15` (`SameSite=None`, `Secure`).
- **Issue:** Cookie-session auth with CSRF off and `SameSite=None` lets any website trigger state-changing requests (e.g. admin `DELETE /admin/delete/{id}`) from a logged-in admin's browser. CORS does not prevent such "simple" requests from being sent.
- **Fix:** Enable CSRF with `CookieCsrfTokenRepository.withHttpOnlyFalse()` and have the SPA send the token, or move to token-based auth (JWT in `Authorization` header) and drop cookies. **Needs testing** with the frontend.

## Medium severity

### M1. Account pre-hijacking / enumeration via `/adduser`
- `Service/UserDataservice.java:22-36`: registration does not verify email ownership. An attacker can pre-register a victim's email with their own password; when the victim later signs in with Google, the same account is reused (`CoustomOauth2Successhandler.java:48`). If the email exists, the existing user is returned (enumeration, and leaks entity, see H2). No password-strength or format validation.
- **Fix:** Verify email, return a generic response, validate input, only link OAuth accounts when `email_verified` is true.

### M2. Sensitive data logged
- `CoustomOauth2Successhandler.java:50` prints the whole `Usermodel` (Lombok `@Data` `toString` includes the password hash). Also `System.out.println` at `Controlleraddhouse.java:32,39`, `Houseservice.java:37`, `UserDataservice.java:34`, `CoustomOauth2Successhandler.java:60`.
- **Fix:** Use SLF4J (`@Slf4j`), log ids not objects, exclude password from `toString` (`@ToString.Exclude`).

### M3. No global exception handling; generic `RuntimeException`s
- `Service/DeleteService.java:18,28`, `Houseservice.java:40-42`, `CoustomOauth2Successhandler.java:42`. All become HTTP 500 with default error body; "not found" should be 404, validation errors 400. The unauthenticated `/error` path is also covered by `anyRequest().authenticated()`, so error bodies may surface as 401.
- **Fix:** Custom exceptions plus a `@RestControllerAdvice` (`ProblemDetail`); permit `/error`.

### M4. Missing input validation
- No `spring-boot-starter-validation` dependency; all `@RequestParam` strings unchecked (`Controlleraddhouse.java:21-29`, `UserDatacontroller.java:32-34`). `phoneNumber`, `email`, `rent` (negative allowed), `propertyType` accept anything, which also breaks `/counts` that expects `house|parking|shop`.
- **Fix:** Request DTOs with `@Valid`, `@NotBlank`, `@Email`, `@Positive`, enum for propertyType.

### M5. Entities exposed directly as API responses (DTO gap)
- `Controlleraddhouse.java:21`, `ShowingController.java:25,31`, `UserDatacontroller.java:32`. Public listings return owner email and phone for every record (PII exposure; may be intended, **TODO: confirm**).
- **Fix:** Response DTOs; decide which contact fields are public.

### M6. Regex search: full collection scan and regex injection
- `Repo/Houserepo.java:15-24`, `ShowingController.java:36-39`. The user keyword is used as a Mongo `$regex` on 7 fields: unindexed scan, user-controlled regex (expensive patterns, unescaped `.`/`*` produce surprising matches). Controller also calls the repository directly (layering skip).
- **Fix:** `Pattern.quote(keyword)` (or a Mongo text index with `$text`), minimum length, pagination, route via service.

### M7. No pagination; `findAll` on public endpoints
- `Service/ShowingService.java:19-26`, `/all`. Response grows without bound.
- **Fix:** `Pageable`/`Page<T>`; frontend change needed, so **needs testing**.

### M8. CORS configured three times and inconsistently
- `WebSecurityConfigration.java:130-145` (prod origin only), `Service/CorsConfig` (not compiled: no `.java` extension, no package; dead), `@CrossOrigin` on controllers (`Controlleraddhouse.java:10-14`, `UserDatacontroller.java:21-25`) adding localhost origins to prod. `ShowingController` and `DeleteData` have none. Allowed headers `*` with credentials.
- **Fix:** Keep one source (the Security `CorsConfigurationSource`), drive origins from a property, restrict headers; delete the dead file.

### M9. OAuth success URLs hardcoded; session handling manual
- `CoustomOauth2Successhandler.java:87,90` hardcode the production frontend; line 80-84 manually writes `SPRING_SECURITY_CONTEXT` into the session (Spring normally does this) and sets an authenticated token with `null` credentials and no details.
- **Fix:** `app.frontend-url` property; extend `SavedRequestAwareAuthenticationSuccessHandler` or use `HttpSessionSecurityContextRepository` properly. **Needs testing.**

### M10. `/who` probably always returns "Guest"
- `UserDatacontroller.java:46-49` checks `principal instanceof User`, but principals are `CustomUserDetails` (does not extend `User`) or a `String` email (OAuth handler). Verify; if confirmed, use `Authentication.getName()` / `@AuthenticationPrincipal`.

### M11. Dockerfile hardening
- `Dockerfile`: runs as root; `COPY . .` with no `.dockerignore` (copies `.git`, which contains the secret history); `mvn clean install` should be `package`; no dependency-layer caching; older builder image tag; no `HEALTHCHECK`; tests skipped (`-DskipTests`).
- **Fix:** Add `.dockerignore`, non-root `USER`, `mvn -B -q package`, copy `pom.xml` first for caching, set `-XX:MaxRAMPercentage`.

### M12. No CI/CD in repo; `.gitignore` gaps
- No pipeline YAML found (**TODO: confirm** where it lives). `.gitignore` does not exclude `application-*.properties`, `.env`, or `*.log`, making future secret commits easy.

## Low severity

- **Naming and structure:** package names capitalised (`Controller`, `Service`, `Repo`); classes `Controlleraddhouse`, `Houserepo`, `Usermodel`, `Housedata`; typos `CoustomOauth2Successhandler`, `WebSecurityConfigration`, "prpperty not found" (`DeleteService.java:28`), message "User deleted successfully" for property deletion (`DeleteData.java:26`). Rename (affects only compile-time; safe in a dedicated PR with tests).
- **Lombok redundancy:** `Housedata.java:15-101` and `Usermodel.java:30-68` hand-write getters/setters despite `@Data`; `Usermodel` field `Password` capitalised (`:77`) and persisted as `Password`; renaming changes the stored Mongo field name (data migration, **needs testing**).
- **Dead / unused code:** `Service/CorsConfig`; `String deleteById(int id)` in `Houserepo.java:12` and `Userrepo.java:14` (ids are Strings); `Housedata.status` never set; unused imports in `ShowingController` (`Controller`, `Usermodel` OK, `HashMap` fine, `Model` etc. in `UserDatacontroller.java:5-14`) and `UserDataservice.java:5`; redundant `@ResponseBody` on a `@RestController` (`UserDatacontroller.java:20`); debug endpoint `/k` (`Controlleraddhouse.java:38-42`).
- **Field injection** (`@Autowired` on fields) throughout controllers/services; prefer constructor injection for testability.
- **Comment/data mismatches:** `Housedata.java:112` says `HOUSE, FLAT, ROOM` but code uses `house/parking/shop` (`ShowingController.java:46-48`); `:117` says comma-separated URLs but a single URL is stored. `rent` as `Double` for money; `advancePayment` is a free-text String.
- **Counts:** three separate count queries (`ShowingController.java:46-48`); a single aggregation would suffice.
- **Cloudinary:** `CloudinaryService.java:24` stores `url` (http) instead of `secure_url`; image is uploaded before DB save and never deleted when a property is deleted (orphans); `file.getBytes()` loads whole file into memory.
- **Indexes:** only `Usermodel.email` is indexed. `findByUsername` (login path, not unique, `Userrepo.java:12`) and `propertyType` (`countByPropertyType`) are unindexed. Usernames are not unique, so duplicate usernames cause an `IncorrectResultSizeDataAccessException` at login.
- **Transactions:** none, acceptable for single-document writes; note the Cloudinary + Mongo write is not atomic.
- **Lombok `optional`/annotation processor** configured correctly; no issue.

## Test coverage gaps

- **T1 (High):** the only test is `HouseApplicationTests.contextLoads()` (`src/test/.../HouseApplicationTests.java`). It boots the whole context, and because of the hardcoded client in `MongoConfig.java:18` it would connect to the production database. Do not run it until H1 is fixed.
- No unit tests for services, no controller slice tests (`@WebMvcTest`), no security tests (public vs ADMIN vs USER access), no repository tests (embedded/Testcontainers Mongo), and no tests for the OAuth handler or Cloudinary service (mock it).
- **Suggested first tests:** security matrix (`/admin/**` as anonymous/user/admin), `/adduser` duplicates, `/search` special characters, `/add` validation failures.

## Dependency issues

- Spring Boot `4.0.2` (parent) is a very new major; keep on the latest 4.0.x patch. Check release notes for security fixes.
- `com.cloudinary:cloudinary-http44:1.29.0` is pinned manually and is old (the 1.x line is superseded; **TODO: confirm** latest version). Check for CVEs in its transitive HTTP client dependencies; run `./mvnw dependency:tree` / `versions:display-dependency-updates` (read-only, but **do not** run it before secrets are isolated if it triggers a test phase; it does not).
- Missing: `spring-boot-starter-validation` (needed), `spring-boot-starter-actuator` (health checks for the host), a test security dependency (`spring-security-test`).
- `pom.xml` contains empty `<licenses>`, `<developers>`, `<scm>` stubs (cosmetic).
- Run OWASP Dependency-Check or `mvn org.owasp:dependency-check-maven:check` in CI. I did not run any scanner here.

## Prioritized improvement plan (low-risk first)

| # | Action | Risk class |
|---|---|---|
| 1 | **Rotate** the Mongo, Cloudinary and Google credentials (H1) in their providers' consoles | Safe to do directly (rotation will require updating host settings at the same time; coordinate to avoid downtime) |
| 2 | Add `.dockerignore`, extend `.gitignore` (`.env`, `application-*.properties`), add README | Safe to do directly |
| 3 | Delete dead code: `Service/CorsConfig`, `deleteById(int)` methods, unused imports, `/k` endpoint | Safe to do directly (confirm frontend does not call `/k`) |
| 4 | Replace `System.out.println` with SLF4J and stop logging the user object (M2) | Safe to do directly |
| 5 | Fix typos in messages ("prpperty", property delete message) | Safe to do directly (check frontend does not match on text) |
| 6 | Move secrets to env vars; remove hardcoded `MongoConfig` (H1) | Needs testing before production (deploy with env vars set first) |
| 7 | Remove `/admin/getuser` from `permitAll` and return a DTO without password (H2) | Needs testing (confirm the admin UI sends credentials) |
| 8 | Require auth for `/add`; add validation and upload checks (H3, M4) | Needs testing (frontend flow changes) |
| 9 | Add `@RestControllerAdvice`, proper 404/400 handling (M3) | Needs testing |
| 10 | Unify role storage and `ROLE_` prefix, plus data migration (H4) | Needs testing (affects every existing login) |
| 11 | Escape or `$text`-index search; add pagination and indexes (M6, M7, Low) | Needs testing (API contract change; index creation on large collections) |
| 12 | Enable CSRF or move to token auth; consolidate CORS (H5, M8) | Needs testing with the frontend |
| 13 | Add real tests (isolated Mongo via Testcontainers) and a CI pipeline running them, plus dependency scanning | Safe to add (no runtime change) once H1 is done |
| 14 | Dockerfile hardening (non-root, `package`, caching) (M11) | Needs testing (build and run in staging) |
| 15 | Rename packages/classes, introduce DTOs, constructor injection | Needs testing (large diff; do it last, behind tests) |
