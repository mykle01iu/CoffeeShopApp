# OTP Hotfix Test Progress

## Session

- Branch: backend/otp-security-hotfix
- Commit: 8e984e84d89ca6e85e461ba2d7b33d12e781c01b
- Working tree at start: clean
- Scope: backend only

## Git status

- `git status`: clean; branch ahead of `origin/develop` by 1 commit.
- `git diff` / `git diff --cached`: empty.

## Database

- Target: `coffee_shop_otp_test`
- MySQL: 8.0.46.
- Verified login-path: `mysql.exe --login-path=otp_test --host=127.0.0.1 --port=3306 ...`.
- `coffee_shop_otp_test` is currently empty (0 tables).
- OTP/Migration verification blocked on provision of the pre-V15 baseline.
- No credentials are stored in repository or progress files.
- No Railway or other databases accessed.

## Checkpoints

### 2026-12-22 - Git and code takeover

- Confirmed requested branch and commit.
- Confirmed no uncommitted or staged changes.
- Inspected V15 and initial OTP entity/repository/attempt/email-change code.
- Password entry is intentionally left to the user in an interactive terminal.

### 2026-12-22 - Maven verification

- `mvnw.cmd clean verify`: BUILD SUCCESS.
- 114 tests: 0 failures, 0 errors, 0 skipped.
- `git diff --check`: passed.
- Working tree now contains only the untracked progress document.

### 2026-12-22 - Local MySQL probe

- Connected successfully using `mysql_config_editor` login-path `otp_test`.
- Active database: `coffee_shop_otp_test`.
- Confirmed 0 tables; `otp_codes` and V15 cannot be checked until baseline schema is provisioned.

## Remaining

- Provision or restore the documented pre-V15 baseline into `coffee_shop_otp_test`.
- Complete MySQL baseline/schema and V15 checks.
- Run OTP/MySQL integration and concurrency tests.
- Run MySQL-specific integration tests.
- Record PASS/FAIL/SKIPPED evidence and GO/NO-GO.

## 2026-12-22 - Baseline blocker

- Repository search found no base-schema SQL that creates the pre-migration `users`, `categories`, `products`, or other core tables.
- V1 assumes `users` already exists and is an additive migration.
- Backend seed [CoffeeShopApp_seed_ngay5.sql](database/CoffeeShopApp_seed_ngay5.sql) explicitly says it runs after JPA-created tables and selects `USE coffee_shop`; it is not a baseline/schema provision script for `coffee_shop_otp_test`.
- Running V1–V14 on the empty target would therefore require inferred schema creation, contrary to the request not to infer baseline.
- No V1–V14/V15 changes were executed against `coffee_shop_otp_test`.
- MySQL migration/JDBC integration work is blocked until a verified baseline/schema or dump is available.

### 2026-12-22 - MySQL test profile prepared

- Added `src/test/resources/application-mysql-local.properties`.
- Profile uses `ddl-auto=validate`, not JPA schema creation.
- JDBC credentials are environment variables and are not stored in source.

### 2026-12-22 - Baseline import and V15

- `otp_baseline.sql` safety review: no `USE`, `DEFINER`, routines, cross-database references, TRUNCATE, or other database qualification found; it contains targeted `DROP TABLE IF EXISTS` statements for the 31 tables in the dump.
- Imported only `C:\Users\admin\mysql-test-backups\otp_baseline.sql` into `coffee_shop_otp_test` using login-path `otp_test`.
- Before import: target had 0 tables.
- After import: 31 tables; `otp_codes.purpose` = `varchar(30) utf8mb4_unicode_ci`.
- Fake baseline rows: one tier, one user, and one OTP were created.
- V15 applied successfully.
- After V15: `purpose` = `varchar(320) utf8mb4_unicode_ci`.
- Composite index `idx_otp_codes_user_purpose_used(user_id,purpose,used_at)` exists.
- OTP row count/data check: 1 row before and after; `PASSWORD_RESET` preserved.
- Long purpose inserts: 320 characters succeeded; 321 characters failed MySQL 1406 as expected.
- Local MySQL integration/JDBC tests remain blocked in this AI tool session until `TEST_DB_PASSWORD` is set securely in the Maven terminal; no password is requested or stored in chat/files.

### 2026-12-22 - JDBC handoff

- Waiting for the user to run Maven in a separate PowerShell terminal with `TEST_DB_PASSWORD` entered securely via `Read-Host`.

### 2026-12-22 - Default suite rerun

- `mvnw.cmd clean verify`: BUILD SUCCESS.
- 114 tests: 0 failures, 0 errors, 0 skipped.

### 2026-12-22 - Added OTP/MySQL coverage

- Added resend invalidation for unused OTP purpose codes.
- Capped failed OTP attempts with an atomic `attempt_count < 5` update.
- Extended Stage8 coverage for resend invalidation, email-change success/revocation, independent-transaction wrong attempts, two-connection claim, two-request OTP confirmation, and email/password update rollback.
- Default Stage8 run: 14 tests, 0 failures, 0 errors, 5 MySQL-only tests skipped.
- Clean test compilation with `--release 17`: BUILD SUCCESS.
- Java 17 runtime is not installed/selected in the local environment observed; Java 26 is active. Java 21 is installed. Runtime compatibility with Java 17 remains a blocker for a runtime-level PASS claim.

### 2026-12-22 - Full default Maven suite

- `mvnw.cmd clean verify`: BUILD SUCCESS.
- 121 tests, 0 failures, 0 errors, 5 skipped.
- The 5 skips are MySQL-only Stage8 cases because the default run uses H2.
- `git diff --check`: PASS.

### 2026-12-22 - Java 17 full verify and race-test additions

- Java 17 Temurin verification and expanded Stage8 source additions: clean test-compile BUILD SUCCESS.
- Full Java 17 `mvnw.cmd clean verify`: BUILD SUCCESS.
- 127 tests discovered, 116 passed, 11 skipped (including MySQL-only Stage8 cases under default H2), 0 failures, 0 errors.
- Dedicated email-change/password-reset resend-vs-confirm tests were added; MySQL execution is pending a new password-secured terminal run.
- A Java 17 MySQL report from the earlier 14-test run remains: 14/14 PASS on MySQL 8.0.46, but it predates the new race-test additions.

### 2026-12-22 - Final residual race/pool test additions

- Added dedicated concurrent resend/resend tests for email-change and password-reset.
- Added bounded wrong-attempt concurrency across 4 users.
- Java 17 full `clean verify` after additions: BUILD SUCCESS.
- 130 tests discovered, 116 passed, 14 skipped in default H2 run, 0 failures/errors.
- Stage8 default run: 23 tests, 9 passed and 14 MySQL-only assumptions skipped.
- Final MySQL execution of 23 tests and small-pool rerun requires secure terminal JDBC credentials.
- The earlier 20-test MySQL XML was reviewed before this final clean run and remains evidence; clean run subsequently replaced build artifacts.

### 2026-12-22 - Residual-test source count

- Stage8 source now contains 23 `@Test` methods.
- Default H2 run reports 23 tests, 9 passed and 14 MySQL-only assumptions skipped.
- Dedicated concurrent resend/resend tests and bounded cross-user wrong-attempt test are among the 23 methods.
- No final MySQL 23-test XML or small-pool XML is claimed until a password-secured terminal run is completed.

### 2026-12-22 - Final residual MySQL reports

- Default report: `C:\Users\admin\otp-stage8-results\20261222-141013\Stage8-default.xml`
- Small-pool report: `C:\Users\admin\otp-stage8-results\20261222-141013\Stage8-small-pool-4.xml`
- Both reports: Java specification 17, profile `mysql-local`, JDBC `127.0.0.1:3306/coffee_shop_otp_test`, MySQL Connector/J, MySQLDialect, MySQL 8.0.46, REPEATABLE_READ.
- Both XML suites: 23 tests, 23 testcase entries, 0 failures, 0 errors, 0 skipped.
- Default: exit 0, 13.754 seconds.
- Small pool: exit 0, 14.026 seconds.
- The XML Hibernate database-info text reports “Maximum pool size: undefined/unknown” even though the rerun was configured for pool=4; the external run/setup evidence supplied by the user identifies small pool=4. XML alone is not enough to prove runtime Hikari max size.
- The four prior failures are PASS in both final reports:
  - `concurrentPasswordResetResendsSerializeAndKeepOnlyOneActiveOtp`
  - `concurrentEmailChangeResendsSerializeAndKeepOnlyOneActiveOtp`
  - `concurrentWrongAttemptsUseIndependentTransactionsAndStopAtFive`
  - `boundedWrongAttemptConcurrencyAcrossUsersCompletesWithoutPoolFailure`
- No deadlock, Hikari connection acquisition timeout, pool-exhaustion, or nested transaction error strings are present in the two final XML reports.

### 2026-12-22 - Root-cause fixes for residual failures

- Resend now acquires an OTP-purpose pessimistic user lock as the first database read (email or phone lock query), avoiding a pre-lock consistent-read snapshot under MySQL REPEATABLE_READ.
- Resend invalidation changed from bulk JPQL clear/ID lifecycle behavior to loading unused purpose codes, setting `usedAt`, and `saveAllAndFlush`; this preserves the OTP persistence context and explicit flush ordering.
- Confirm/reset account update remains in a short explicit transaction; wrong OTP attempt persistence no longer executes nested inside an outer confirm/reset account transaction.
- Public confirm/reset no longer hold an outer transaction across wrong-attempt `REQUIRES_NEW`; wrong attempt is committed independently and the HTTP error is returned outside the account transaction.
- A 4-connection pool should not require 2 connections per wrong attempt; bounded concurrency can still queue, but nested outer+REQUIRES_NEW connection holding was removed.
- Java 17 clean test compilation: BUILD SUCCESS.
- Full verify and MySQL rerun remain pending or will be recorded separately.

### 2026-12-22 - Report preservation note

- The failing MySQL XML evidence quoted in the session was under `target/surefire-reports`, but subsequent mandatory clean verification removed that `target/` directory and the in-target copy was not durable.
- No failing report is claimed after the clean as preserved evidence; root-cause statements use the XML lines captured in the session.
- Future MySQL reruns must copy XML to a path outside `target/` (or another git-ignored external backup directory) before any clean.

### 2026-12-22 - Final MySQL Stage8 report

- Surefire XML: `target/surefire-reports/TEST-com.coffeeshop.backend.Stage8SecurityIntegrationTest.xml`.
- Java specification: 17.
- Profile: `mysql-local`.
- JDBC: `jdbc:mysql://127.0.0.1:3306/coffee_shop_otp_test`.
- Driver: MySQL Connector/J.
- Dialect: MySQLDialect.
- Database: MySQL 8.0.46.
- Isolation: REPEATABLE_READ.
- Tests: 20, failures 0, errors 0, skipped 0.
- Test elapsed: 13.064 seconds.
- Maven elapsed reported by the run: 25.793 seconds.
- XML contains exactly 20 `<testcase>` entries and exactly 20 JUnit `@Test` methods in `Stage8SecurityIntegrationTest`.
- No `@Disabled` or `@Ignore` is present in this class.
- The report predates no subsequent clean run; it was read before clean per final-review workflow.

## 20-test source/XML reconciliation

The earlier estimate of 23 tests was not a JUnit/Surefire count: it was a mixed source estimate and did not map reliably to methods carrying `@Test`. The reconciled source/XML count is 20 `@Test` methods and 20 XML `<testcase>` entries. The estimate did not justify changing or adding tests merely to reach 23.

No dedicated resend/resend test name is present in the 20 entries. Concurrent resend behavior is protected in code by the pessimistic user lock and should be reviewed as a residual risk rather than reported as executed coverage.

### 2026-12-22 - Final lock, pool, and secret review

- Email-change request/confirm and password-reset request/reset use `findByIdForOtpUpdate`, a pessimistic-write user lock.
- Lock order is consistently user row first, followed by OTP/repository operations within the same outer transaction.
- Wrong OTP uses `REQUIRES_NEW` for attempt persistence; the inner transaction updates OTP while the outer transaction retains the user lock. No observed deadlock or lock wait in the 20-test MySQL run.
- REQUIRES_NEW can require another JDBC connection because the outer transaction's connection is suspended; production Hikari capacity and concurrent wrong-attempt volume remain load-test risks, not reproduced failures.
- No real secret was found in tracked source/config/docs; test passwords and HMAC values are test fixtures/placeholders.

### 2026-12-22 - Final release-readiness review

- GO for commit/PR preparation based on 23/23 MySQL PASS under Java 17/default and pool=4 evidence supplied.
- Production migration/deploy remains separate: V15 must be backed up and applied with approved Railway/DB process.
- Local pool=4 evidence must not be presented as production capacity evidence.
- XML reports are preserved outside the repository and must not be copied into Git.
- `target/` remains ignored.
- `target/` is ignored and `application-mysql-local.properties` is under test resources.
- Test XML and Surefire reports are build artifacts and are not proposed for Git.

## FINAL GO/NO-GO

- **GO for backend hotfix review/PR preparation**, subject to approved migration and an explicit residual production load-test note.
- **NO-GO for production deploy** until V15 backup/migration/rollback is executed under the approved production process and release checks are complete.

## Production V15 migration checklist

1. Confirm target is Railway test/production-approved MySQL and `otp_codes.purpose` is `VARCHAR(30)` before change.
2. Backup/restore point: take Railway-approved backup and record backup/restore verification.
3. Apply V15 manually (repository has no Flyway runtime dependency):
   - `ALTER TABLE otp_codes MODIFY COLUMN purpose VARCHAR(320) NOT NULL;`
   - create `idx_otp_codes_user_purpose_used(user_id,purpose,used_at)`.
4. Verify column type/collation and index, then run application smoke tests.
5. Rollback: restore pre-migration backup or, only after confirming no purpose >30 and no dependency, drop composite index and alter purpose back to VARCHAR(30).
6. Rollback DDL may fail or truncate/trade data if any purpose >30 exists; V15 rollback requires reviewed data handling and backup restore is preferred.

## Pending MySQL 8.0.46 rerun

Run Stage8 with the `mysql-local` profile. The MySQL-only cases require two independent connections and transaction/constraint rollback behavior.

```powershell
Set-Location 'C:\Users\admin\CoffeeShopApp-otp-security-hotfix\backend'
$securePassword = Read-Host 'Nhap mat khau otp_test' -AsSecureString
$bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
try {
    $env:TEST_DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
    $env:TEST_DB_USERNAME = 'otp_test'
    $env:TEST_OTP_HMAC_KEY = 'test-otp-hmac-key'
    $env:SPRING_PROFILES_ACTIVE = 'mysql-local'
    $env:SPRING_DATASOURCE_URL = 'jdbc:mysql://127.0.0.1:3306/coffee_shop_otp_test?useSSL=false&serverTimezone=Asia/Bangkok&allowPublicKeyRetrieval=true'
    $env:SPRING_DATASOURCE_USERNAME = 'otp_test'
    $env:SPRING_DATASOURCE_PASSWORD = $env:TEST_DB_PASSWORD
    .\mvnw.cmd '-Dtest=Stage8SecurityIntegrationTest' test
    $code = $LASTEXITCODE
    Write-Host "Maven exit code: $code"
    Write-Host "Surefire reports: $(Join-Path (Get-Location) 'target\surefire-reports')"
} finally {
    Remove-Item Env:TEST_DB_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:TEST_DB_USERNAME -ErrorAction SilentlyContinue
    Remove-Item Env:TEST_OTP_HMAC_KEY -ErrorAction SilentlyContinue
    Remove-Item Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue
    Remove-Item Env:SPRING_DATASOURCE_URL -ErrorAction SilentlyContinue
    Remove-Item Env:SPRING_DATASOURCE_USERNAME -ErrorAction SilentlyContinue
    Remove-Item Env:SPRING_DATASOURCE_PASSWORD -ErrorAction SilentlyContinue
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    Remove-Variable securePassword -ErrorAction SilentlyContinue
}
```

Current GO/NO-GO: **NO-GO pending rerun of the expanded Stage8 MySQL-only cases and Java 17 runtime verification**.

### 2026-12-22 - Expanded Stage8 MySQL rerun

- Recorded current Surefire report: `target/surefire-reports/TEST-com.coffeeshop.backend.Stage8SecurityIntegrationTest.xml`.
- Profile: `mysql-local`.
- Database: `coffee_shop_otp_test`.
- Driver: MySQL Connector/J.
- Dialect: MySQLDialect.
- Database version: 8.0.46.
- Isolation: REPEATABLE_READ.
- Reported run: 14 tests, 0 failures, 0 errors, 0 skipped, 10.82 seconds.
- JVM properties in the report confirm this run used Java specification 26 (not Java 17).
- Java 17 runtime: not found in standard/IDE locations inspected so far; Java 21 and Java 26 installations are present.

### 2026-12-22 - Expanded diff and runtime review

- Reviewed commit-local and working-tree changes against `origin/develop`; no Client/Admin paths are included.
- Java 17 not found in the inspected standard locations or IDE JDK locations. Java 21 and Java 26 are installed. No system JAVA_HOME/PATH changes were made.
- `git diff --check` and `git diff origin/develop --check`: PASS.
- Expanded MySQL Surefire report is present and confirms 14/14 pass on MySQL 8.0.46 under Java 26.
- Runtime Java 17 verification remains pending installation or locating a Java 17 IDE JDK.
