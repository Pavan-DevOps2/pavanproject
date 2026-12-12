# Hospital Management System — Code Quality Review

## Scope and method

This is a read-only static review of the existing project. It covered the backend and frontend source structure, application configuration, authentication and authorization, representative repositories and services, and React state/API patterns. No project files were changed as part of the review, and no build or runtime tests were run.

The review identified the following high-confidence findings. It did not confirm every query path or execute the application in a production-like environment.

## Critical Issues

### C-01 — Active demo accounts are created on startup

- **Files/classes:** [`AuthSeedService`](hospital-management-backend/src/main/java/com/hospital/management/service/AuthSeedService.java#L42), [`AuthSeedService.seedUsers`](hospital-management-backend/src/main/java/com/hospital/management/service/AuthSeedService.java#L321)
- **Existing implementation:** An `ApplicationReadyEvent` handler seeds multiple named accounts with fixed passwords. New accounts are active, and `mustChangePassword` is set to `false`.
- **Problem:** If this runs in a deployed environment, known credentials can provide access to accounts with clinical, billing, or administrative permissions.
- **Recommendation:** Keep role and permission initialization separate from demo-user creation. Gate demo users to development/test environments; provision production users securely and require initial password changes.
- **Expected benefit:** Reduces the risk of unauthorized access through known credentials.
- **Risk level:** **Critical** if deployed with these accounts enabled.
- **Workflow impact:** **Yes**—initial account provisioning and first login are affected. Preserve existing real accounts and plan account migration before changing startup behavior.

### C-02 — Configured database does not match the stated SQL Server stack

- **Files:** [`pom.xml`](hospital-management-backend/pom.xml), [`application.properties`](hospital-management-backend/src/main/resources/application.properties#L3), [`OtSeedService`](hospital-management-backend/src/main/java/com/hospital/management/service/OtSeedService.java), [`README.md`](README.md)
- **Existing implementation:** The application uses the MySQL driver and JDBC URL. The README and startup SQL also describe/use MySQL, including MySQL-specific DDL.
- **Problem:** This configuration will not connect to SQL Server as stated in the requested architecture.
- **Recommendation:** Confirm the intended database before making changes. If SQL Server is the target, assess the driver, dialect, DDL/backfill scripts, and schema compatibility through a staged migration plan.
- **Expected benefit:** Resolves the database/deployment mismatch without changing API contracts.
- **Risk level:** **Critical** if SQL Server is a deployment requirement.
- **Workflow impact:** **Yes**—database deployment and migration are affected; existing data and schema need explicit compatibility testing.

## High Priority

### H-01 — Known fallback signing secret and database credentials

- **File:** [`application.properties`](hospital-management-backend/src/main/resources/application.properties#L5)
- **Existing implementation:** If environment variables are unset, the app uses `root`/`root` for the database and a source-controlled fallback JWT signing key.
- **Problem:** Deployments that omit environment configuration may expose the database and use a predictable signing key, weakening authentication.
- **Recommendation:** Make production startup fail when strong, deployment-provided secrets are absent; keep local defaults confined to an explicit development profile. Rotate any credentials used outside local development.
- **Expected benefit:** Prevents accidental deployment with known credentials or a predictable JWT key.
- **Risk level:** **High**, conditional on deployment configuration.
- **Workflow impact:** **Yes** for deployment; rotating the JWT key invalidates existing tokens and requires re-login.

### H-02 — Idle-timeout warning can reset the inactivity clock

- **File/class:** [`AuthContext`](hospital-management-frontend/src/AuthContext.jsx#L83)
- **Existing implementation:** The idle-timeout effect depends on `idleWarningSeconds` and calls `recordUserActivity(true)` whenever it runs.
- **Problem:** Updating the warning countdown reruns the effect and records fresh activity. As the warning changes each second, this can reset the idle deadline and prevent the intended automatic logout.
- **Recommendation:** Keep the timeout effect stable while the user is authenticated. Update activity only on actual user activity or an explicit “stay logged in” action; keep countdown display state separate. Add a fake-clock test for warning-to-logout behavior.
- **Expected benefit:** Restores reliable idle-session expiration.
- **Risk level:** **High**; this affects session security.
- **Workflow impact:** **Yes**—it changes when inactive users are signed out, but aligns behavior with the configured timeout.

### H-03 — Exception responses expose database and internal error details

- **File/class:** [`GlobalExceptionHandler`](hospital-management-backend/src/main/java/com/hospital/management/controller/GlobalExceptionHandler.java#L58)
- **Existing implementation:** Database constraint, unreadable-request, and unexpected-error handlers return exception/root-cause messages to clients.
- **Problem:** Responses can disclose schema names, constraint details, parser internals, or other implementation information.
- **Recommendation:** Return stable, non-sensitive client messages and log diagnostic details server-side with a correlation identifier.
- **Expected benefit:** Reduces information exposure while retaining useful troubleshooting data.
- **Risk level:** **High**.
- **Workflow impact:** **Limited**—error message text changes; clients should not depend on database-generated messages.

## Medium Priority

### M-01 — Stock endpoints paginate after loading and mapping all results

- **Files/classes:** [`CentralStoreService`](hospital-management-backend/src/main/java/com/hospital/management/service/CentralStoreService.java#L605), [`PharmacyStoreService`](hospital-management-backend/src/main/java/com/hospital/management/service/PharmacyStoreService.java#L608)
- **Existing implementation:** Aggregate queries return full result lists, which are mapped in memory and then sliced by `paginateList`.
- **Problem:** The API page size limits the response, but not database work or memory use. Large stock catalogs can increase latency and heap pressure.
- **Recommendation:** Evaluate database-side paging/aggregation while preserving current filters, zero-stock/par-level rows, totals, ordering, and response structure.
- **Expected benefit:** Reduces memory use and response latency as inventory grows.
- **Risk level:** **Medium**.
- **Workflow impact:** **Potentially**—stock views and pagination must retain current results and ordering.

### M-02 — Ward-store synchronization performs repeated lookups and duplicates logic

- **Files/classes:** [`CentralStoreService.syncWardLocations`](hospital-management-backend/src/main/java/com/hospital/management/service/CentralStoreService.java#L211), [`PharmacyStoreService.syncWardLocations`](hospital-management-backend/src/main/java/com/hospital/management/service/PharmacyStoreService.java#L543)
- **Existing implementation:** Both methods load all wards, then check location-by-ward and possibly location-by-code for each ward. Their slugging and fallback logic is nearly identical.
- **Problem:** This creates repeated database round trips and risks the two implementations drifting.
- **Recommendation:** Batch-load existing ward IDs/codes and share only domain-neutral synchronization mechanics. Preserve the different code prefixes, slug limits, names, and entity types.
- **Expected benefit:** Reduces query count and logic drift without merging the distinct pharmacy and central-store domains.
- **Risk level:** **Medium**.
- **Workflow impact:** **Yes** for store creation/synchronization; verify existing location codes and duplicate handling.

### M-03 — Broad CORS origin pattern is enabled with credentials

- **File/class:** [`SecurityConfig`](hospital-management-backend/src/main/java/com/hospital/management/security/SecurityConfig.java#L31)
- **Existing implementation:** The default origin pattern includes `https://*.trycloudflare.com`, and CORS credentials are enabled.
- **Problem:** Any matching tunnel origin is allowed to make credentialed cross-origin requests. This is broader than a production hospital deployment typically needs.
- **Recommendation:** Use explicit production origins and disable credential support if the browser does not require cookie-based authentication. Keep temporary development origins separate.
- **Expected benefit:** Narrows the set of origins permitted to interact with the API.
- **Risk level:** **Medium**.
- **Workflow impact:** **Potentially**—frontend hosting origins must be included in the allowlist.

### M-04 — Login audit trusts an unverified forwarded-IP header

- **File/class:** [`AuthController.login`](hospital-management-backend/src/main/java/com/hospital/management/controller/AuthController.java#L25)
- **Existing implementation:** The controller records `X-Forwarded-For` directly when present.
- **Problem:** A client can supply or alter that header unless a trusted proxy overwrites it, undermining the reliability of login audit records.
- **Recommendation:** Trust forwarded headers only from configured proxies and use the framework’s trusted-proxy handling.
- **Expected benefit:** Improves audit IP attribution and integrity.
- **Risk level:** **Medium**.
- **Workflow impact:** **No** API workflow change; audit IP attribution may change.

### M-05 — Oversized components and services raise maintenance risk

- **Files/classes:** [`AppShell`](hospital-management-frontend/src/App.jsx#L287), [`CentralStoreService`](hospital-management-backend/src/main/java/com/hospital/management/service/CentralStoreService.java), [`PharmacyStoreService`](hospital-management-backend/src/main/java/com/hospital/management/service/PharmacyStoreService.java)
- **Existing implementation:** `App.jsx` is about 3,100 lines and contains substantial shell/registration state; the two inventory services are about 1,800 and 1,500 lines, spanning master data, procurement, stock, issues, and reports.
- **Problem:** Large units make focused testing and safe changes harder, particularly around stock and billing workflows.
- **Recommendation:** Gradually separate cohesive concerns behind existing service/controller and component boundaries; first add characterization tests for critical flows. Keep API routes and DTOs unchanged.
- **Expected benefit:** Improves readability, testability, and change isolation.
- **Risk level:** **Medium**; refactoring inventory behavior is particularly regression-sensitive.
- **Workflow impact:** **Yes**, if service boundaries or state ownership change. Refactor incrementally and preserve permission gates and transaction boundaries.

### M-06 — Failed silent token refresh can retry every second

- **File/class:** [`AuthContext`](hospital-management-frontend/src/AuthContext.jsx#L111)
- **Existing implementation:** A one-second interval attempts refresh once the ten-minute threshold is reached; a transient failure does not advance the next-attempt time.
- **Problem:** During an outage, refresh requests may be retried on each interval tick, increasing load.
- **Recommendation:** Add bounded backoff and distinguish authentication failure from transient network failure, while retaining the existing 401 logout handling.
- **Expected benefit:** Reduces repeat requests during service outages.
- **Risk level:** **Medium**.
- **Workflow impact:** **Limited**—affects session refresh during outages.

## Low Priority / Optional Improvements

### O-01 — Minimum password length is six characters

- **Files:** [`ChangePasswordRequest`](hospital-management-backend/src/main/java/com/hospital/management/dto/ChangePasswordRequest.java#L10), [`UserAdminService`](hospital-management-backend/src/main/java/com/hospital/management/service/UserAdminService.java#L88)
- **Existing implementation:** Password change, creation, and reset accept passwords as short as six characters.
- **Recommendation:** Review a stronger passphrase policy and apply it consistently, with a staged rollout so existing users are not unexpectedly locked out.
- **Expected benefit:** Improves resistance to password guessing.
- **Risk level:** **Medium**.
- **Workflow impact:** **Yes**, for password creation/reset.

### O-02 — JWT is stored in browser local storage

- **File:** [`api.js`](hospital-management-frontend/src/api.js#L48)
- **Existing implementation:** The bearer token is stored in `localStorage`.
- **Problem:** Any successful same-origin script injection could read and exfiltrate the token. The scan found no `dangerouslySetInnerHTML` usage, but this storage choice increases the impact of an XSS issue.
- **Recommendation:** Prioritize CSP and XSS defenses; assess an HttpOnly-cookie model only as a separate authentication design decision, including CSRF implications.
- **Expected benefit:** Reduces the impact of browser-side script injection or clarifies the session threat model.
- **Risk level:** **Medium**.
- **Workflow impact:** **Potentially**, if switching authentication storage.

### O-03 — Frontend test/lint commands are not defined

- **File:** [`package.json`](hospital-management-frontend/package.json#L6)
- **Existing implementation:** The package scripts define development, build, and preview commands, but not test or lint commands.
- **Problem:** There is no package-level automated check for frontend behavior or common quality regressions.
- **Recommendation:** Establish focused frontend tests and linting for authentication/session handling and high-risk clinical/billing workflows.
- **Expected benefit:** Catches frontend regressions earlier.
- **Risk level:** **Low**.
- **Workflow impact:** **No** direct runtime impact.

## Security and Quality Notes

- **SQL injection:** The targeted source scan found no confirmed user-controlled SQL string concatenation. The inspected JPQL search uses bound parameters in [`NursingVitalsRecordRepository`](hospital-management-backend/src/main/java/com/hospital/management/repository/NursingVitalsRecordRepository.java#L12). This is not proof that every query path is safe.
- **Positive controls:** The backend uses BCrypt, stateless JWT authentication, granular authority checks, and has backend service/controller tests. Selected stock repositories use pessimistic locking.
- **Frontend API usage:** API calls are centralized through the Axios client in [`api.js`](hospital-management-frontend/src/api.js); no second direct HTTP client was identified in the scan.
- **Validation and unused imports:** DTO validation is present in reviewed paths. No high-confidence repository-wide unused-import finding was identified in this static review.

## Prioritized Refactoring Roadmap

1. **Production readiness:** Disable seeded demo users in production, rotate credentials, require secure deployment secrets, and confirm the intended database engine.
2. **Session/security correctness:** Fix and test idle-timeout behavior; narrow production CORS; stop returning internal exception details; establish trusted-proxy handling.
3. **Database performance:** Move high-volume stock pagination to the database and batch ward-location lookups while preserving current business results.
4. **Regression-safe maintainability:** Add characterization tests for stock, billing, medication, and discharge workflows before splitting large services/components.
5. **Quality gates and policy:** Add frontend test/lint checks and review password policy and token-storage options through controlled rollout plans.
