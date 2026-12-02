# Todo API – CI/CD pipeline example

A to-do list REST API built with **Java 21**, **Spring Boot 4.2** and **Maven**, used to demonstrate a complete CI/CD pipeline. Each task has a title plus an optional time and notes, and can be marked completed. Tasks are held in memory, and five sample tasks are loaded at startup. The API lives under `/api/tasks`, and a simple page at `/home` shows the list:

| Method | Path | Result |
|---|---|---|
| `GET` | `/home` | HTML page showing the tasks in a table, refreshed every 3 seconds (`/` redirects here) |
| `GET` | `/api/tasks` | List all tasks |
| `GET` | `/api/tasks/{id}` | One task, or `404` |
| `POST` | `/api/tasks` | Create a task: `201` with a `Location` header, or `400` for a blank title |
| `PUT` | `/api/tasks/{id}` | Update a task (title required; fields left out keep their value, `""` clears one), or `404` |
| `DELETE` | `/api/tasks/{id}` | `204`, or `404` |

## Pipeline overview

| Stage | Tool | Where |
|---|---|---|
| Source control | Git, GitHub, a feature branch and pull request per change | this repository |
| Build and test | Maven, JUnit 5, MockMvc, `@SpringBootTest` | `pom.xml`, `src/test/`, job `build-and-test` |
| Static analysis | SpotBugs | `pom.xml` (runs in `verify`), `spotbugs-exclude.xml` |
| Security scanning | Trivy (dependencies and image) | job `build-and-test` |
| Container image | Docker multi-stage build | `Dockerfile`, `compose.yaml` |
| Publish | GitHub Container Registry | job `publish` |
| Deploy | kind (Kubernetes in GitHub Actions), kubectl | `k8s/`, job `deploy` |
| Monitoring and logging | Actuator, Micrometer, Prometheus (with alert rules), Alertmanager, Mailpit, Grafana | `application.properties`, `monitoring/` (incl. `alerts.yml` and `alertmanager.yml`), `compose.yaml` |

All CI/CD is in [`.github/workflows/ci.yml`](.github/workflows/ci.yml).

## How to run

```powershell
./mvnw verify                       # build, 19 tests and SpotBugs
docker compose up --build -d        # app + Prometheus + Alertmanager + Mailpit + Grafana
docker compose logs -f todo-api     # follow the application logs
docker compose down                 # stop everything
```

Example API calls in PowerShell. Open http://localhost:8080/home alongside, and each change appears in the table within 3 seconds:

```powershell
Invoke-RestMethod http://localhost:8080/api/tasks
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/tasks -ContentType "application/json" -Body '{"title":"Buy milk","time":"17:00","notes":"Semi-skimmed"}'
Invoke-RestMethod -Method Put -Uri http://localhost:8080/api/tasks/2 -ContentType "application/json" -Body '{"title":"Review pull requests","time":"11:00","completed":true}'
Invoke-RestMethod -Method Delete -Uri http://localhost:8080/api/tasks/3
```

The same calls are available as a **Postman collection** in [`postman/collections/Todo API/`](postman/collections/Todo%20API/), stored in Postman's file format with one file per request. Opening the repo folder as a Postman workspace loads it automatically. The eight requests run in order: health check, list, create, get, update, delete, then a `404` and a `400` example. Each has a status code test, and creating a task saves its id for the requests that follow.

`docker compose restart todo-api` resets the data to the five sample tasks. Setting `app.demo-data.enabled=false` starts the app empty.

| Service | URL |
|---|---|
| Home page | http://localhost:8080/home |
| API | http://localhost:8080/api/tasks |
| Health | http://localhost:8080/actuator/health |
| Metrics | http://localhost:8080/actuator/prometheus |
| Prometheus targets | http://localhost:9090/targets |
| Prometheus alerts | http://localhost:9090/alerts |
| Alertmanager | http://localhost:9093 |
| Mailpit (demo email inbox) | http://localhost:8025 |
| Grafana dashboard | http://localhost:3000 |

## How the pipeline behaves

- **Every push to `main` or a `feature/**` branch, and every pull request into `main`,** runs `build-and-test`. That job compiles the code, runs the tests and SpotBugs, scans the dependencies with Trivy, builds the Docker image and scans the image with Trivy.
- **`publish` and `deploy` run only on pushes to `main`,** which happens when a pull request is merged. Each depends on the job before it, so nothing is published or deployed unless every test and scan has passed. Both jobs have run successfully on `main`: the image was pushed to GHCR and deployed to kind, passing the rollout and health checks.
- **Scans enforce quality.** SpotBugs fails the build on findings at medium confidence or higher. Trivy fails it on HIGH or CRITICAL vulnerabilities that have a fix available (`ignore-unfixed`).
- **No stored secrets.** The registry login uses the short-lived `GITHUB_TOKEN` that GitHub issues for each run. The workflow defaults to read-only permissions, and only `publish` gets `packages: write`.
- **Results stay available.** Test, SpotBugs and Trivy reports are uploaded as artifacts on every run, including failed ones, and the deploy job always prints pod status and logs.

## Container and Kubernetes notes

**Dockerfile**
- **Multi-stage build.** A JDK stage builds the jar; the final image contains only a JRE and the jar.
- **Minimal base image.** The runtime uses `eclipse-temurin:21-jre-alpine`, and `apk upgrade` applies Alpine security fixes released after the base image was built.
- **Non-root.** The app runs as an unprivileged `app` user.
- **Health check.** Docker polls `/actuator/health`, and the heap is sized from the container's memory limit (`MaxRAMPercentage=75`).

**`k8s/deployment.yaml`**
- One replica.
- Readiness and liveness probes on `/actuator/health`.
- Resource requests of 250m CPU and 256Mi memory, with a 512Mi memory limit.
- Runs as non-root uid 100, with privilege escalation disabled and all Linux capabilities dropped.
- `imagePullPolicy: IfNotPresent`, so the cluster runs the image loaded into it without registry credentials. CI replaces `:latest` with the commit SHA.

**`k8s/service.yaml`** is a ClusterIP Service mapping port 80 to the container's 8080.

## Design choices

- **Version control.** Each pipeline layer was developed on its own feature branch and merged through a pull request, so every change was built and tested by CI before reaching `main`, and the history shows how the pipeline was built up step by step.
- **Testing.** I combined three levels of test so failures point at the right place. Service unit tests check the business logic. MockMvc tests check HTTP behaviour (status codes, headers, JSON) with the service mocked. An integration test starts the full application and takes a task through its whole lifecycle, catching problems between the layers that mocked tests can't see. That was demonstrated with a deliberately broken branch: the integration test failed while the mocked tests still passed. Further tests check that the home page routes work and the page is served.
- **Home page.** To make the API easy to demonstrate, a plain HTML page reads the same `GET /api/tasks` endpoint and refreshes itself, so changes made through the API are visible straight away. It's packaged inside the application, so it goes through the same build, scans and deployment as the API. Task text is inserted as plain text to avoid script injection.
- **Static analysis and security.** To catch problems in the code and in its dependencies I used two complementary tools. SpotBugs analyses the compiled code for bugs, and Trivy checks both the Maven dependencies and the finished image for known vulnerabilities. Both are enforced rather than advisory: a SpotBugs finding at medium confidence or higher, or a fixable HIGH or CRITICAL vulnerability, fails the pipeline. The image scan runs before anything is published, so a vulnerable image never reaches the registry. Trivy did block an image with a HIGH OpenSSL vulnerability, which was fixed with `apk upgrade`. The Trivy action is pinned to the commit SHA of a verified release to reduce supply-chain risk. The other actions use version tags.
- **Containerisation.** To keep the image small and limit what an attacker could use, I used a multi-stage build with a JRE-only Alpine runtime that runs as a non-root user. Docker Compose gives a one-command local environment that matches what CI builds.
- **Deployment.** To make deployment automatic and reproducible without a paid cloud account, every merge to `main` creates a fresh kind cluster in GitHub Actions and deploys the declarative manifests in `k8s/`. The cluster runs the image tagged with the exact commit SHA, so the running version is always traceable to the tested code. The pipeline only reports success once the rollout completes and `/actuator/health` responds.
- **Monitoring and logging.** To give visibility into the running application, I used Spring Boot Actuator with the Micrometer Prometheus registry, which exposes request, latency and JVM metrics with very little code. Prometheus collects them every 5 seconds, and Grafana visualises them on a dashboard provisioned from files in the repository, so no manual setup is needed. To flag an outage, an alert rule in `monitoring/alerts.yml` (`TodoApiDown`) moves to Pending as soon as Prometheus can't reach the app, and to Firing after 30 seconds, which is long enough to ignore a brief restart. A second rule, `HighTraffic`, fires when the task list gets more than 0.5 requests per second for 15 seconds. Each open home page polls about 0.33 times per second, so opening two windows triggers it. That threshold is set low for demonstration, and in production it would come from a measured baseline. Prometheus sends firing alerts to Alertmanager (`monitoring/alertmanager.yml`), which emails them, one email per alert type, and sends a second email when the alert resolves. For the demo the email goes to Mailpit, a fake SMTP server with a web inbox, so no real mail server, credentials or addresses are involved. The service logs every create, update and delete, and these logs are viewable with `docker compose logs`.

## Known limitations

- Prometheus and Grafana monitor the **local Compose** copy of the app, not the temporary kind cluster, which is deleted at the end of each CI run.
- **Alert emails go to a local fake inbox.** Alertmanager sends them to Mailpit for demonstration, and nothing leaves the machine. A production setup would point Alertmanager at a real SMTP server and keep its credentials out of the repository, for example in a secrets store.
- There is **no infrastructure-as-code tool** such as Terraform. The kind cluster and the manifests are declarative, but no cloud infrastructure is provisioned.
- Grafana's **default `admin`/`admin` login and anonymous read-only access are for local demos only**.
- There is **one SpotBugs suppression**, `EI_EXPOSE_REP2` on the `TaskController` constructor. It's a false positive caused by Spring constructor injection, and the reason is documented in `spotbugs-exclude.xml`.
- GitHub Actions shows **deprecation warnings** about Node 20-based actions and `actions/setup-java@v4`.
- Data is **in memory**, so changes are lost when the app restarts and only the sample tasks come back.
- The home page is **read-only**. Tasks are changed through the API, for example with PowerShell or curl, not from the page.

## AI use

Claude (Anthropic) was used to help generate code and configuration in this repository. I reviewed, tested and committed every change myself. Claude's integration into VS Code was used for code generation, troubleshooting and bug fixing. Decisions on the tech stack, libraries and APIs were made by myself.
