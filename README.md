# Demo Automation Framework

BDD test suite for the [Conduit (RealWorld)](https://github.com/gothinkster/realworld) app, written in Java. It tests
the REST API, the web UI and the Postgres database underneath. Features run in parallel and clean up their own data.

[![Tests](https://github.com/bbankita/demo-automation-framework/actions/workflows/tests.yml/badge.svg?branch=main)](https://github.com/bbankita/demo-automation-framework/actions/workflows/tests.yml)
![Java](https://img.shields.io/badge/Java-11-007396?logo=openjdk&logoColor=white)
![Cucumber](https://img.shields.io/badge/Cucumber-7-23D96C?logo=cucumber&logoColor=white)
![Selenium](https://img.shields.io/badge/Selenium-4-43B02A?logo=selenium&logoColor=white)
![Rest Assured](https://img.shields.io/badge/Rest%20Assured-5-blue)
![Maven](https://img.shields.io/badge/Maven-3.6%2B-C71A36?logo=apachemaven&logoColor=white)

## Highlights

- **API, UI and DB in one suite.** UI tests don't stop at what the page shows. After editing an article title, the
  test checks Postgres for the new slug.
- **Safe to run in parallel.** Each scenario gets its own contexts, HTTP client and browser through PicoContainer. No
  statics, no `ThreadLocal`.
- **Auth edge cases.** Missing, malformed and expired JWTs, plus a token whose user was deleted after it was issued.
- **Login skips the UI.** UI tests log in through the API and drop the session into `localStorage`. They're faster
  and fail for fewer unrelated reasons.
- **No sleeps.** Every UI action waits explicitly. Async checks poll with Awaitility.
- **Cleans up after itself.** Articles a scenario creates get deleted in an `@After` hook. Generated users carry a
  run tag, so leftovers are easy to find.
- **Useful failures.** A failed UI scenario attaches a screenshot. A failed API scenario attaches every request and
  response it made, with tokens masked.
- **Strict build.** A failed scenario fails the build. So does a run that matched zero scenarios.

## System under test

| Component | URL | Notes |
|---|---|---|
| Conduit API | `http://localhost:3001/api` | `Authorization: Token <jwt>`, validation errors come back as 422 |
| Conduit UI | `http://localhost:3001` | Editor and article pages |
| Postgres | `localhost:5432/conduit` | Used for setup and verification |

Runs locally in Docker. Setup lives in
[bbankita/conduit-realworld-example-app](https://github.com/bbankita/conduit-realworld-example-app).

## Test coverage

| Feature           | Layer    | Scenarios                                                                                                                                                                                                   |
|-------------------|----------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Login             | API      | valid login · missing fields (outline) · wrong credentials (outline) · malformed email                                                                                                                      |
| Registration      | API      | valid registration · missing fields (outline) · duplicate email/username                                                                                                                                    |
| Current user      | API      | valid token · missing/invalid header (outline) · expired JWT · user deleted after token issued                                                                                                              |
| Articles          | API + DB | create · missing fields (outline) · duplicate title · create without login · get by slug · list by tag · update title · delete · non-author update/delete (outline) · not-found get/update/delete (outline) |
| Article authoring | UI + DB  | publish with tags, check markdown renders · edit title, check new slug in DB and at new URL · delete after confirming the alert, check DB and profile · missing title stays on the editor                   |

## Tech stack

| What | Tools |
|---|---|
| BDD / runner | Cucumber 7, JUnit 4, Surefire (parallel) |
| DI | PicoContainer |
| API | Rest Assured 5, Jackson, java-jwt |
| UI | Selenium 4 (Selenium Manager handles drivers), Page Objects |
| DB | PostgreSQL JDBC |
| Assertions / waits | AssertJ (incl. soft assertions), Awaitility |
| Test data | Datafaker, Lombok builders |
| Logs / reports | SLF4J + Logback, Cucumber HTML, Cluecumber |

## Architecture

```mermaid
flowchart LR
    F[Feature files] --> S[Step definitions]
    S --> A[API classes<br/>UserApi, ArticleApi]
    S --> P[Page objects<br/>HomePage, EditorPage, ArticlePage, ProfilePage]
    S --> Q[Queries<br/>UserQueries, ArticleQueries]
    A --> H[HttpRestClient] --> API[(Conduit API)]
    P --> B[BrowserSession] --> UI[(Conduit UI)]
    Q --> D[DatabaseClient] --> DB[(Postgres)]
    S -.shared state.-> C[Scenario contexts<br/>CommonContext, UserContext, ArticleContext]
```

```
src/test/java/com/framework/
├── core/                 framework internals
│   ├── config/           ConfigurationReader + typed config POJOs (Configuration, Database, UserCredentials)
│   ├── http/             HttpRestClient, ApiRequest (fluent request builder)
│   ├── db/               DatabaseClient (JDBC, prepared statements)
│   ├── driver/           BrowserSession, DriverManager + Chrome/Firefox, DriverManagerFactory
│   ├── logging/          LogHelper
│   └── exceptions/       FrameworkException, UnsupportedBrowserTypeException
├── model/                request/response POJOs shared by API, UI and data tables
├── api/                  BaseApi (status checks), UserApi, ArticleApi
├── ui/                   BasePage (wait-wrapped actions), HomePage, EditorPage, ArticlePage, ProfilePage
├── db/queries/           UserQueries, ArticleQueries
├── context/              CommonContext (responses, HTTP log), UserContext, ArticleContext
├── utilities/            TestDataFactory, JwtTokenFactory/Parser, MarkdownParser
├── steps/                Cucumber glue: the runners scan only this package
│   ├── api/              AuthenticationSteps, UserManagementSteps, ArticleSteps, ApiResponseSteps
│   ├── ui/               BrowserSteps (hooks), UiAuthenticationSteps, ArticleSteps
│   ├── hooks/            SharedHooks (cleanup, failure attachments)
│   └── transformers/     DataTableTransformers
└── testrunners/          BaseTestRunner, TestRunner, FailedScenarioRunner
src/test/resources/
├── config/qa.json        per-env settings, ${ENV_VAR:default} placeholders
├── features/api/         authentication/, user_management/, articles/
├── features/ui/          article authoring
├── schemas/              JSON schemas for contract checks
└── logback-test.xml
```

Dependencies point inward: `core` imports nothing from the project; `model`, `api`, `ui`, `db` and `context` build on
`core`; only `steps` and `testrunners` wire everything together.

### Design decisions

- **One way to send requests.** Everything goes through `HttpRestClient`, and each call starts from a fresh
  `given()` on an immutable base spec. Headers and auth from one call can't leak into the next. `BaseApi.requireStatus`
  turns an unexpected status into an exception that carries the response body.
- **Contexts, not statics.** Steps share state through scenario-scoped context objects. That's the reason
  `parallel=both` works.
- **One browser per scenario.** `BrowserSession` is injected into the hooks and every page object. The first browser
  start is synchronized, so parallel threads don't fight over Selenium Manager's driver download.
- **Locators are plain `By` constants.** `BasePage` wraps click/type/getText in explicit waits with one configurable
  timeout. When a wait times out, the error names the element and the URL.
- **Traceable data.** `TestDataFactory` adds a per-run `RUN_TAG` to usernames and article titles. Conduit has no
  delete-user endpoint, so the tag is the only way to find leftover users.
- **No secrets in git.** Config values come from env vars first, then a git-ignored `.env`, then a safe default.

## Getting started

### With Docker

**You need:** Docker with Compose v2. Nothing else: no Java, Maven, browser or Conduit checkout.

`docker-compose.yml` starts Postgres, Conduit (built from its repo), the seed job, a Selenium hub with a Chrome
and a Firefox node, and the tests. Each service waits for the ones it needs to be healthy first.

```bash
docker compose run --rm --build tests                                  # everything except @known-issue, Chrome
TAGS="@smoke" docker compose run --rm --build tests                    # any tag expression
BROWSER=firefox docker compose run --rm --build tests                  # Firefox node
TAGS="@ui and @smoke" BROWSER=firefox docker compose run --rm tests    # both. --build is only needed after code changes

docker compose down        # stop the stack, keep the Maven cache
docker compose down -v     # also wipe the Maven cache
```


```powershell
$env:TAGS = "@smoke"; $env:BROWSER = "firefox"; docker compose run --rm --build tests; Remove-Item Env:TAGS, Env:BROWSER
```

| Variable | Default | Notes |
|---|---|---|
| `TAGS` | `not @known-issue` | passed to `-Dcucumber.filter.tags` |
| `BROWSER` | `chrome` | `chrome` or `firefox`. Passed to `-Dbrowser`, the hub routes the session to that node |

- Reports and `framework.log` land in your local `target/`, same as a local run.
- Watch the browsers at `http://localhost:7900` (Chrome) and `http://localhost:7901` (Firefox), password `secret`.

### Without Docker

**You need:** Java 11+, Maven 3.6.3+, Chrome or Firefox, and Conduit running locally (see the
[repo's README](https://github.com/bbankita/conduit-realworld-example-app) for the start command).

```bash
cp .env.example .env        # fill in test user, JWT secret, DB creds

mvn clean test -Dheadless=true                                  # everything
mvn clean test -Dcucumber.filter.tags="@api"                    # API only
mvn clean test -Dcucumber.filter.tags="@ui" -Dheadless=true     # UI only
mvn clean test -Dcucumber.filter.tags="@smoke"                  # smoke
mvn clean test -Dcucumber.filter.tags="@api and not @smoke"     # any tag expression works

mvn test -P rerun-failed-test-suite -Dheadless=true             # rerun last failures
mvn cluecumber:reporting                                        # merged report
```

### Run options

| Flag | Default | Notes |
|---|---|---|
| `-Denv` | `qa` | loads `config/<env>.json` |
| `-Dbrowser` | `chrome` | `chrome` or `firefox` |
| `-Dheadless` | `false` | |
| `-Dtimeout` | `10` (from config) | explicit-wait timeout, seconds |
| `-Dparallel.threads` | `4` | features run at once |
| `-Dcucumber.filter.tags` | all | any tag expression |
| `-DfailIfNoTests` | `true` | 0 scenarios run = failed build. Catches tag typos and startup errors |

### Configuration and secrets

`config/<env>.json` holds no secrets. Values can point at env vars: `${VAR}` (required) or `${VAR:default}`
(optional). Lookup order: env var → `.env` → default.

| Variable | For |
|---|---|
| `CONDUIT_API_BASE_URI` | API base URL (default `http://localhost:3001/api`) |
| `UI_BASE_URL` | UI base URL (default `http://localhost:3001`) |
| `TEST_USER_EMAIL` / `TEST_USER_USERNAME` / `TEST_USER_PASSWORD` | an existing Conduit user for UI and auth tests |
| `CONDUIT_JWT_KEY` | must match the container's JWT secret. Used to sign expired tokens |
| `CONDUIT_DB_URL` / `CONDUIT_DB_USERNAME` / `CONDUIT_DB_PASSWORD` | Postgres connection |

In CI, map these from your secret store (e.g. `CONDUIT_JWT_KEY: ${{ secrets.CONDUIT_JWT_KEY }}` in GitHub Actions).
Don't pass secrets as `-D` flags. They end up in shell history and Surefire reports.

## Reporting

| What | Where |
|---|---|
| Cucumber HTML | `target/cucumber-html/index.html` |
| Cluecumber (run + rerun merged) | `target/generated-report/index.html` |
| Rerun list | `target/failed-scenarios.txt` |
| Framework log | `target/framework.log` |

## CI

GitHub Actions runs the tests in two tiers, so pull requests get quick feedback and the full suite still runs daily.

| Workflow | Runs when | Tags | Browser |
|---|---|---|---|
| Tests (`tests.yml`) | push or pull request to `main`, or started by hand | `@smoke` | Chrome |
| Regression Tests (`nightly.yml`), `regression-test` job | daily at 02:13 UTC, or started by hand | `not @known-issue` | Chrome and Firefox, in separate jobs |
| Regression Tests (`nightly.yml`), `known-issues` job | same run as `regression-test` | `@known-issue` | Chrome |

Both workflows call the reusable workflow `.github/workflows/run-tests.yml`, which takes the tags, browser and suite name
as inputs.

Each run:

1. Checks out this repo and the [Conduit app](https://github.com/bbankita/conduit-realworld-example-app).
2. Starts Conduit and Postgres with Docker Compose and waits until they're ready.
3. Runs the selected scenarios in headless mode.
4. In the `known-issues` job, checks each result with `check_known_issues.py`.
5. Uploads the reports and log as a `test-report-<suite>-<browser>` artifact, even when tests fail. Download it from the
   run's Summary page.

**Reading a red Regression Tests run.** The job that failed tells you what happened:

| Failed job | Meaning | What to do |
|---|---|---|
| `regression-test` | a scenario outside the known issues failed | treat it as a regression |
| `known-issues` | a known issue passed, so its tag is stale | remove `@known-issue` and close the issue if the bug is fixed |
| `known-issues` | setup failed, there's no `When` step, a step has an unexpected status such as `undefined`, or a known issue has no `@issue-<number>` tag | fix the scenario or add the tag, because the result says nothing about the bug |
| `known-issues` | the report is unreadable or has no scenarios | check the Maven step's log, because the run itself went wrong |

**Known issues are checked, not ignored.** They're meant to fail, so Maven's exit code can't judge them.
`.github/scripts/check_known_issues.py` reads the Cucumber JSON instead. A scenario counts as an expected failure only if
it fails after its `When` step and has an `@issue-<number>` tag. A stale tag turns the run red on purpose, because the tag
needs removing.

To run other scenarios, go to **Actions → Regression Tests → Run workflow** and enter any tag expression. The tags apply
to `regression-test`, on both browsers. `known-issues` always runs `@known-issue`.

No secrets are needed. The defaults in `config/qa.json` match the Conduit container's.

## Tags

| Tag | Meaning                                                                                                                                                        |
|---|----------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `@api` / `@ui` | layer. UI features need `@ui`, which starts the browser                                                                                                        |
| `@smoke` | happy paths, run on every push and pull request to `main`                                                                                                      |
| `@known-issue` | fails because of an open bug. Runs in its own Regression Tests job, not in the smoke tier                                                                      |
| `@issue-<number>` | the bug behind a `@known-issue` scenario. The number refers to an [issue in the Conduit repo](https://github.com/bbankita/conduit-realworld-example-app/issues) |
| `@auth`, `@login`, `@registration`, `@user-management` | API areas                                                                                                                                                      |
| `@conduit` | UI areas                                                                                                                                                       |
| `@articles` | UI + API                                                                                                                                                  |

## Roadmap

- Run everything with one `docker compose up`: Conduit, Postgres, a Selenium Grid and the test runner, with the
  report written to the host. No local Java, Maven or browser needed
- More UI: non-authors can't edit/delete

## Troubleshooting

- **Everything fails with connection errors:** Conduit isn't running, or `:3001`/`:5432` isn't reachable.
- **Expired-JWT test gets the wrong 401:** `CONDUIT_JWT_KEY` doesn't match the container's secret.
