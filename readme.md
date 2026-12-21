# 🎥 YouTube Multi-Language UI Validator Automation

A **production-grade end-to-end UI automation framework** engineered to **validate YouTube’s multi-language behavior across UI surfaces, menus, filters, and regional settings**.

This project is intentionally designed to behave like a **software system**, not a loose collection of Selenium scripts.  
It validates **language correctness, localization integrity, and regional behavior** using **real browser sessions**, **real UI text**, and **language detection intelligence**.

Every interaction is **safely executed**, **fully logged**, **screenshot-captured**, and **reported**, with **CI intelligence and public report hosting** built in.

---

## 📌 What This Project Validates

This framework performs **real-world validation** of YouTube’s UI across multiple languages and regions:

- Side menu language correctness (expanded & collapsed)
- Settings menu localization
- Global filter localization on search results
- `<html lang>` attribute correctness
- Region → country code mapping on YouTube logo
- Language correctness via **automatic language detection**
- UI stability across screen sizes and layouts

All validations are **data-driven**, **configuration-controlled**, and **CI-aware**.

---

## 🧠 Why This Project Stands Out

This project demonstrates:

- How to design **UI automation as a maintainable system**
- How to test **highly dynamic, real-world SPAs**
- How to build **deep observability** into automation
- How to validate **language correctness beyond string matching**
- How to integrate **CI, reporting, and notifications cleanly**

---

## 📑 Table of Contents

- Technology Stack
- Key Highlights (including Failure-Tolerant Loops / LoopGuard)
- Architecture
- Architecture Diagrams
- Execution Flow
- Language Intelligence (Lingua)
- Test Grouping
- Folder Structure
- Running Tests
- Engineering Decisions Explained
- Extending the Framework
- How the Data Is Read
- Canary Mode
- Troubleshooting
- Disclaimers
- License

---

## 🧰 Technology Stack

### Core Language & Build
- **Java 21** (compiled with `release 21`; CI runs on JDK 24)
- **Maven**

### Browser Automation
- **Selenium 4.27**
- **WebDriverManager**
- Chrome, Firefox, Edge
- Configurable headless, GPU, sandbox, extensions

### Test Execution Engine
- **TestNG 7.10**
  - Parallel execution
  - Retry analyzers
  - Custom listeners
  - Suite-based execution
  - Test groups (feature groups used as CI shards, plus `lingua` / `non-lingua`)

### Data & Configuration
- **Apache POI** (Excel-driven tests)
- Centralized `masterdata.properties`
- Environment variable overrides
- CI-trigger-aware configuration

### Stability & Reliability Layer
- **SafeActions (custom abstraction)**:
  - Intelligent retries
  - JS click fallback
  - Page refresh recovery
  - Centralized waits
  - Structured logging
- **LoopGuard (per-language retry with retain)**:
  - Page recovery after a failed language
  - One retry of the same language, in code
  - Earlier checks kept, later languages still validated
  - Abort limits for environment vs element/code failures
  - One summary line per loop (`passed X of Y`, retries, failures, skipped detection, usual / other / unknown version counts)
- **Allowed side-menu versions**:
  - YouTube shows the Hype word, the Live word or nothing in one slot, and sometimes a localized trial offer instead of "YouTube Premium"
  - `expectedSideMenuExpanded.xlsx` holds a base text with `{slot}` and `{premium}` plus the options of each (separated by ` || `, `(none)` = entry missing)
  - The page text must equal one of the generated texts; anything else (for example "Gaming" in the slot) fails against the usual first version
  - Any word can also list its own alternatives inline as `{usual || other}` (first = usual), in the expanded and the collapsed sheet, for example `{Ev || Əsas səhifə} Shorts ...`. Only the listed words vary; the rest of the menu must still be equal, and the log says which version matched
  - YouTube shows one of two side menus per browser session (seen live 2026-12-18): the usual one, or a new one with only Home, Shorts and Subscriptions plus a folded "More" group. The page object detects the new one (`isNewSideMenuLayout`), opens "More" and reads every entry; the text is then compared with the column `Expected Text New Layout` of `expectedSideMenuExpanded.xlsx` (inline `{a || b}` alternatives work there too; only `{premium}` (same options as the usual column) and the optional `{charts}` entry after Live (options in the column `charts`, "(none) || <word>") are placeholders). The run summary counts these rows as `new layout`
  - The collapsed (mini) menu has the same two shapes. The usual one draws a word under each icon. The new one (Home, Shorts, Subscriptions, More; seen live 2026-12-19) draws no text, so the tests read each entry's link `aria-label` (the page's own name for it, also its hover tooltip) and compare it with the column `Expected Text New Layout` of `expectedSideMenuCollapsed.xlsx`. The run summary counts these rows as `icon-only menu`. Afrikaans is added to the collapsed languages whose Lingua detection is skipped (it reads the four words as Dutch); the `<html lang>` check still runs.
  - A new YouTube form is a one-cell data edit; offline checks: `mvn test -Dsurefire.suiteXmlFiles=src/main/test/java/runners/offline.xml`
- **Stable menu read**:
  - The side menu is re-read every 500 ms until 3 reads in a row are identical, so a half-rendered menu is not compared
- **Auditable passes**:
  - One log line per comparison (`Side menu | Afrikaans | match | 123 chars | slot: Live 'Regstreeks'`)

### Language Intelligence
- **Lingua Language Detector**
  - Detects real language from UI text
  - Validates localization correctness
  - Prevents partial-translation false positives

### Logging & Diagnostics
- **Log4j2 Routing Appender**
  - Per-test logs
  - Per-run folders
  - Thread-safe logging

### Reporting
- **ExtentReports (Spark HTML)**
  - Embedded screenshots of failures
  - Linked logs
  - Failure stack traces
  - Public hosting compatible
- **Allure Report**
  - Results collected per shard
  - Merged into one combined dashboard in CI

### CI/CD & DevOps
- **GitHub Actions**
  - Push to `master`
  - Pull Request (builds the reports, never publishes)
  - Manual dispatch
  - Nightly CRON
  - Four parallel shards (`side-menu-expanded`, `side-menu-collapsed`, `settings-region`, `global-filter`) + a single `publish` job
- A shard turns red when its tests fail or none run, but only after its reports are uploaded, and the `publish` job still runs
- Artifact storage (the Extent upload runs even after earlier step failures and errors if the run folder is empty)
- GitHub Pages hosting (report hub); the `gh-pages` push is retried up to 3 times

### Notifications
- **Discord Webhooks**
  - Start alert from each shard
  - Publish-result alert from the `publish` job (status + test job result), so a missing nightly message means the run or publish never happened
  - Status indicators
  - Direct links to reports

---

## ✨ Key Highlights

### 🧾 Fully Isolated Per-Run Artifacts

Each execution produces one clean, timestamped run folder:

```
run_<timestamp>/
  reports/ExtentReport.html
  logs/<testName>/<testName>.log
  screenshots/<testName>/s<NN>_<item>_<kind>_a<attempt>.jpg
```

Allure raw results are written separately to `target/allure-results/`.

### Screenshots of failures

A picture is taken only where something went wrong, never for a passing item. It is taken right after the page was read (or right after the error) and before the next click or reload, so it shows the page as it was checked.

- **File name:** `s03_Deutsch_check-failed_a1.jpg`: picture number of the test (the report lists them in this order), language or location, what went wrong, and the attempt (`a1` first try, `a2` the retry; left out outside the loops).
- **Kinds:** `check-failed`, `failed-before-recovery`, `recovery-failed`, `loop-aborted`, `menu-not-open`, `menu-collapse-failed`, `menu-not-stable`, `lang-attr-unreadable`, `test-failed`.
- **One picture per item attempt** for failed checks, however many of its checks fail. For the settings menu and the search filter popup, which are closed before the checks run, the picture is taken while they are open, kept in memory, and saved only if a check of that item fails.
- **Limit:** at most 15 pictures per test (3 in a canary run); the rest are only logged.
- **Note:** the log line written with each picture holds the url, page title, `readyState` and `<html lang>`.
- A screenshot problem (closed browser, any error) is logged and never fails a test.

No log mixing. No ambiguity.

---

### ⚙️ Configuration-Driven Execution

Execution depth is centrally controlled:

- Fast runs for pushes
- Deep coverage for nightly CRON
- No code changes required

---

### 🧠 CI-Aware Decision Making

The framework adapts based on trigger source:

| Trigger Type | Behavior |
|-------------|---------|
| Push / PR | Reduced: first 10 languages and 10 locations (each country-code test checks the first locations of its OWN half of the list: 5 + 5 for a count of 10) |
| Nightly CRON | Full language & region validation (53 languages, 111 locations) |

A run-size setting that is larger than the list stops the run instead of quietly checking less: with `runForAll...` off, `-DlocationCount=200` against 111 locations throws `Run setting 'locationCount' is 200 but there are only 111 rows (runForAll is off); lower it or turn runForAll on` (the key carries the `CI` suffix on a nightly). The check is skipped when the all-flag is on.
| Manual / local | Reduced by default; override with `-D` flags (`-DrunForAllLanguages=true -DrunForAllLocations=true` runs everything) |

---

### 🛡 Failure-Tolerant Loops (Retry With Retain)

Every test walks through up to 53 languages (or 111 locations) on a live site that can hiccup at any point.
A plain `try/catch` around the whole loop means one exception on language 21 throws away languages 22 to 53.

`LoopGuard` fixes that with a **retry-with-retain** flow, one language at a time:

```
language fails (exception)
   -> recover the page (reload, reopen the dropdown)
   -> retry the SAME language once
        passes  -> logged, carry on
        fails   -> recorded as one clear failure, move to the NEXT language
   -> everything checked so far is retained (soft assertions)
```

- **Retain:** every check already made is kept, and every language after a failure is still validated.
  A bad language costs one language, not the rest of the run.
- **Retry, once, in code:** the retry is for that one language only, so the log shows exactly one retry in one
  place. It is separate from the TestNG test-level retry, which would rerun the whole test and make traces hard
  to follow.
- **Retries never hide mismatches:** a text mismatch is a soft-assert result, not an exception, so it is never
  retried. Only exceptions (timing, element, driver) get a second chance.
- **Fails fast when the run is clearly broken:** the loop aborts after 3 environment failures in a row
  (lost browser session, network error, render time-out) or 5 element/code failures in a row. A passing language
  resets the counts, so one-off glitches never trigger an abort.
- **Getting ready for the next item is not blamed on the item that passed:** after an item passes, the loop opens
  the list for the next one through `prepareNext`. If that fails, the log says `Could not get the page ready after X`,
  a picture is kept, the page is recovered once, and nothing is counted: the next item fails under its own name
  if the page is really broken.
- **Readable results:** failures read `Failed at Dansk (also failed on retry) | TimeoutException: ...`, and an
  abort reads `Aborted at ... remaining items not checked`. The report separates real page differences, items
  that could not be checked (and why), and items never reached.

Why it matters: on an uncontrolled live site, flakiness is normal. This keeps a nightly run useful by validating
everything that can be validated, even when something fails, and by saying clearly what could not be.

---

### 🌍 Language Detection (Beyond Text Matching)

UI text is validated using **actual language detection**, not assumptions.

This catches:
- Mixed-language UIs
- Partial translations
- Incorrect `<html lang>` attributes

---

### 🌐 Public GitHub Pages Reports

The latest execution report is always browser-accessible through a report hub page:
- Merged Allure dashboard (all shards)
- Separate Extent report per shard (one per feature group)
- No downloads
- Shareable links
- Embedded screenshots and logs

---

## 🏗 Architecture

### High-Level Architecture

```
Tests (TestNG)
  |
BaseTest
  |
Page Objects (YouTube UI)
  |
SafeActions (Resilience Layer)
  |
Driver + Utilities
  |
Lingua (Language Detection)
  |
Logging & Reporting
```

---

## 📐 Architecture Diagrams

### 1️⃣ System Layered Architecture

```mermaid
flowchart TD
    A[TestNG Tests] --> B[BaseTest]
    B --> C[Page Objects]
    C --> D[SafeActions]
    D --> E[WebDriver]
    D --> F[WaitUtility]
    C --> G[GenericUtility]
    G --> H[Lingua Language Detector]
    B --> I[Reporting Listener]
    I --> J[ExtentReports]
    I --> K[Log4j2 Routing Logs]
```

### 2️⃣ Execution & Observability Flow

```mermaid
sequenceDiagram
    participant CI as CI Trigger
    participant Test as TestNG
    participant Driver as WebDriver
    participant UI as YouTube UI
    participant Lingua as Lingua
    participant Report as Extent Report

    CI->>Test: Trigger execution
    Test->>Driver: Initialize browser
    Driver->>UI: Load YouTube
    Test->>UI: Apply language / region
    UI->>Test: Render UI text
    Test->>Lingua: Detect language
    Lingua->>Test: Detected language
    Test->>Report: Log + Screenshot
    Report->>CI: Publish artifacts
```

### 3️⃣ CI & Notification Architecture

```mermaid
flowchart LR
    A[GitHub Action Trigger] --> B1[Shard: side-menu-expanded]
    A --> B2[Shard: side-menu-collapsed]
    A --> B3[Shard: settings-region]
    A --> B4[Shard: global-filter]
    B1 --> C
    B2 --> C
    B3 --> C
    B4 --> C
    B1 --> G[Discord Webhook]
    B2 --> G
    B3 --> G
    B4 --> G
    C --> P[Publish job]
    P --> M[Merged Allure Report]
    P --> D[Per-shard Extent Reports]
    M --> E[GitHub Pages report hub]
    D --> E
```

---

## 🔁 Execution Flow

```
CI Trigger (Push / CRON / Manual)
        |
Load configuration
        |
Initialize WebDriver
        |
Open YouTube
        |
Iterate languages / regions
        |
Apply UI actions safely
        |
Extract UI text
        |
Detect language & attributes
        |
Validate expected data
        |
Capture screenshots (failures only)
        |
Generate logs & report
        |
Publish artifacts
        |
Notify Discord
```

---

## 🧪 Language Intelligence (Lingua)

The framework uses Lingua to:

- Detect the actual language rendered in UI text
- Compare against expected language mappings
- Validate `<html lang>` attribute
- Detect localization regressions early

This approach is far stronger than string comparison, but Lingua is probabilistic on short text, so the tests add safeguards:

- Untranslated English words (YouTube, Shorts, Music...) are removed before detection.
- Both Lingua's answer and the `<html lang>` attribute must match the expected values.
- For a few languages where Lingua is known to guess wrong on the side menus, only `<html lang>` is checked.
  Each skip is logged and counted in the test's summary line (`detection skipped: N`), so a green run does not hide it.
  `skipFlakyLanguageDetection=false` checks every language.

---

## 🗂 Test Grouping

Every `@Test` in `YtMasterTests` carries a TestNG group, which is also how CI splits the suite into shards:

| Group | Tests |
|---|---|
| `side-menu-expanded` (CI shard) | `verifyingSideMenuText_Expanded`, `verifyingSideMenuLanguage_Expanded` |
| `side-menu-collapsed` (CI shard) | `verifyingSideMenuText_Collapsed`, `verifyingSideMenuLanguage_Collapsed` |
| `settings-region` (CI shard) | `verifyingSettingsMenuLanguage`, `verifyingCountryCodeOnLogo_Algeria_to_Liechtenstein`, `verifyingCountryCodeOnLogo_Lithuania_to_Zimbabwe` |
| `global-filter` (CI shard) | `verifyingSearchFilterText`, `verifyingSearchFilterLanguage` |
| `lingua` | `verifyingSideMenuLanguage_Expanded`, `verifyingSideMenuLanguage_Collapsed`, `verifyingSearchFilterLanguage` |
| `non-lingua` | the other six tests |

The `groups` Maven property (empty by default = run everything) is passed to surefire, so a group is selected with `-Dgroups=<group>`.

A new test needs a feature-group tag (one of the four shard groups), otherwise it will not run in any CI shard.

---

## 📦 Folder Structure

```bash
yt_multi_language_ui_validator/
│
├── pom.xml
└── src/
    ├── main/
    │   ├── java/yt_multi_lang_ui_validator/
    │   │   ├── base/            BaseTest, BasePage
    │   │   ├── driverManager/   DriverManager
    │   │   ├── config/          ConfigManager
    │   │   ├── pages/           YtLandingPage
    │   │   ├── safeActions/     SafeActions
    │   │   ├── utilities/       GenericUtility, WaitUtility, LoopGuard, Canary,
    │   │   │                    ScreenshotUtilUpdated, ImageCompressor
    │   │   ├── lingua/          LinguaHelper
    │   │   ├── reporting/       ReportManager, Attachers, TestListenerUpdated
    │   │   ├── logger/          LoggerUtility
    │   │   ├── pathManager/     PathManager
    │   │   ├── fileReader/      FileReader, DataSheets, SheetLookup
    │   │   └── seleniumGrid/    GlobalGridUtility
    │   ├── resources/
    │   │   ├── data/*.xlsx
    │   │   └── log4j2.xml
    │   └── test/java/
    │       ├── tests/           YtMasterTests, plus the offline tests (no browser):
    │       │                    AcceptedSideMenuTextsTest, CanaryTest, DataIntegrityTest, ScreenshotNamingTest, DetectionTextTest, RetryRuleTest, ReportListenerTest, NewSideMenuLayoutTest, IconOnlyCollapsedMenuTest, SideMenuLayoutDecisionTest, SearchBoxLocatorTest, RunSizeLimitTest, PrepareNextTest, LocationListSizeTest
    │       ├── retry/           RetryFailedTest, RetryListener
    │       └── runners/         testng.xml, lingua.xml, settings-options.xml, offline.xml
    └── test/resources/
        └── masterdata.properties

.github/workflows/master.yml
.github/pages/index.html     (template of the report hub page)
```

---

## ▶️ Running Tests

### Quick Smoke Run

```bash
mvn clean test
```

### Reduced Language Coverage

```bash
mvn clean test -DrunForAllLanguages=false
```

### Full Language Regression

```bash
mvn clean test -DrunForAllLanguages=true
```

### Run a Single Group

```bash
mvn clean test -Dgroups=lingua
mvn clean test -Dgroups=non-lingua
mvn clean test -Dgroups=side-menu-expanded   # or side-menu-collapsed, settings-region, global-filter
```

Run these from the `yt_multi_language_ui_validator/` folder. CI runs `mvn clean compile` and then `mvn test -Dgroups=<group>` for each of the four shard groups, as parallel shards.

---

## 🧩 Engineering Decisions Explained

### SafeActions Abstraction

Centralizes all browser interactions to:

- Reduce flakiness
- Standardize retries
- Enable recovery via refresh
- Improve observability

### LoopGuard Instead Of Test-Level Retry

- Failures in the language loops end as soft-assert failures, which the TestNG retry listener deliberately
  does not retry (it is set not to retry assertion errors)
- A whole-test retry would repeat every language and double the logs; a per-language retry is cheap and easy to trace
- Environment failures stop the loop sooner (3) than element/code failures (5), because a broken browser or
  network fails every remaining language the same way

### TestNG Over JUnit

Chosen for:

- Parallel execution
- Retry analyzers
- Listener ecosystem
- Suite flexibility

### ExtentReports + Allure

- Extent: self-contained HTML, screenshot-first debugging, one report per shard
- Allure: results from all shards merged into a single dashboard
- Both hosted together on GitHub Pages

### Log4j2 Routing

- Per-test log isolation
- Clean debugging
- No cross-thread log pollution

### CI Mode Switching

- Fast feedback for developers
- Deep coverage for nightly runs
- Zero manual toggling

---

## ➕ Extending the Framework

- Add new UI checks in `GenericUtility`
- Extend Page Objects (`YtLandingPage`) for new YouTube surfaces
- Add a language: one new row in each language sheet under `resources/data/` (same position in all of them)
- Add a test to `YtMasterTests` with one of the four feature groups, otherwise no CI shard runs it
- Tune retries and waits centrally
- Enable new browsers via `DriverManager`

---

## 🗃 How the Data Is Read

- **One list of languages drives every language test:** `LanguagesList.xlsx`. The tests loop over it in order.
- **Every expected value is looked up by name, not by row number.** For each language the test asks the other
  sheets for that language (`DataSheets.expectedLanguage().get("Dansk").get("Expected Language")`). A sheet is
  read once, kept as a name-to-row map, and columns are found by their header. The country test looks the code up by
  the country name it reads from the page.
- **A wrong sheet can no longer be compared silently.** A duplicate name stops at load. A missing name or column throws an
  error that names the file, for example `data/ApplicableLanguageExpectedAttibute.xlsx (sheet 'Attribute') has no row for 'Dansk'`.
- **Offline integrity tests** (`DataIntegrityTest`, no browser, run before the CI shards) check the sheets against each other:
  every language of the master list is in each sheet exactly once, no sheet has an unknown language, no required cell is
  blank, row counts match, and every country has a code except United States. Adding a language to one sheet and forgetting
  another fails here in a minute instead of as a confusing mismatch in a shard.

---

## 🐤 Canary Mode

A green test only proves something if it can also go red. In canary mode, **one expected value in every test is made
wrong on purpose**, so every test has to **fail**. A test that still passes in canary mode is not really checking
what it claims.

- Only expected values are spoiled (`" CANARY"` is added), never what is read from the page.
- Each check spoils a different row, so one bad row cannot hide behind another. Every spoil is logged:
  `CANARY | row 3 | 'x' spoiled on purpose to 'x CANARY', this check has to fail`
- The retry of a failed test is switched off, so a retried failure cannot turn into a pass.
- Normal runs are not changed.

**Run it locally** (from `yt_multi_language_ui_validator/`):

```bash
# PowerShell:  $env:CANARY = "true"
# bash:        export CANARY=true
mvn test -DrunForAllLanguages=false -DlanguageCount=5 -DlocationCount=5
```

All tests must fail. The switch is the `CANARY` environment variable, or `CANARY=true` in `masterdata.properties`
(the environment variable wins). Keep the run to 5 languages: the spoiled rows go up to the 5th language.

**In CI:** start a manual run (`workflow_dispatch`) and tick **canary**. Red is then the expected result, so the shard
step prints `Canary: N of M tests failed (all M must fail)` and fails only if some test passed. The reports are
published to `canary/` on GitHub Pages and never replace the real reports.

### Lost tests in CI

A green report must not hide tests that never ran (a shard cancelled or failed before its tests started). After the
shards, the `publish` job checks that all 4 shards sent a report and that every test in `YtMasterTests` has a result.
It also counts the tests that failed. If a test has no result or failed, a red box on the report hub page names it, and
the run shows an error annotation and a summary. The `publish` job itself stays green and the reports are always
published; the red shard is what makes the run red. To see it work, start a manual run with **check_lost_shard** ticked: the
`side-menu-collapsed` shard then fails before its tests start, and the box must name its two tests. Never use it on a normal run.

**Failed-test check:** a manual run with **check_failed_tests** ticked makes the tests fail the same way, but the run is judged
like a normal one. Every shard must go red with the "Maven tests step ended with 'failure'" message, and the reports must
still be published. It replaces the published hub with a failed run, so run a normal one afterwards.

---

## 🛠 Troubleshooting

- CAPTCHA may appear on YouTube → retry usually resolves it
- Increase waits only when absolutely necessary
- Verify GitHub Pages deployment if report links fail: a green CI run only means the `gh-pages` push succeeded. GitHub then runs a separate "pages build and deployment" workflow (Actions tab), which can fail or lag on its own and leave the site stale
- Scheduled (CRON) runs can be delayed or skipped by GitHub, and are auto-disabled after 60 days without repo activity; the Discord publish-result message is the quickest way to notice a missed night
- Logs are always linked inside the Extent report

---

## 🏁 Final Note

This project reflects real-world automation engineering:

- Observable
- Configurable
- Resilient
- CI-native
- Debug-friendly

---

## ⚠️ Disclaimers

- **Not affiliated with YouTube or Google.** YouTube, Google, and related marks are trademarks of Google LLC. This is an independent project and is not endorsed, sponsored, or approved by Google.
- **Terms of Service.** This framework drives YouTube's public web UI through an automated browser. Automated access may conflict with [YouTube's Terms of Service](https://www.youtube.com/t/terms). You are solely responsible for ensuring your use complies with them and with applicable laws.
- **Educational and testing purposes only.** Intended for learning, demonstration, and QA research. Do not use it for scraping, bulk data collection, traffic generation, or any activity that disrupts the service.
- **Fragile by nature.** YouTube's DOM, locators, and UI text change frequently and without notice. Test failures may indicate a UI change, A/B experiment, or CAPTCHA rather than a localization defect.
- **No guarantee of language-detection accuracy.** Language detection (Lingua) is probabilistic. Short strings, brand names, and mixed-script text can produce false positives or negatives, so results should be reviewed by a human.
- **Region and account variability.** Content and UI can differ by IP location, account, cookies, consent dialogs, and experiments. Results may not be reproducible across machines or networks.
- **Use rate limits responsibly.** Running tests in parallel or at high frequency can trigger CAPTCHAs or temporary blocks. You are responsible for any resulting consequences.
- **Credentials and secrets.** Never commit Discord webhook URLs, tokens, or account credentials. Supply them via environment variables or CI secrets.
- **Public reports.** Reports, logs, and screenshots may be published to GitHub Pages. Ensure they contain no personal or sensitive information before publishing.
- **Third-party software.** This project depends on third-party libraries (Selenium, TestNG, Lingua, Apache POI, Allure, ExtentReports, Log4j, etc.), each governed by its own license.
- **No warranty.** Provided "as is" under the MIT License, without warranty of any kind. The author is not liable for any damages arising from its use.

---

## 📄 License

Released under the [MIT License](LICENSE). Copyright (c) 2026 Sagar Jhathi.

