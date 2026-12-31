# MyCart – DevOps Project Presentation Outline

**Duration:** ~10 minutes  
**Author:** Bacem Sakji

---

## Slide 1 – Introduction (1 minute)

**Title:** MyCart: A Complete DevOps Implementation

- **Who:** Bacem Sakji, DevOps course project
- **What:** Took an existing Java Servlet/JSP e-commerce web application and implemented full DevOps lifecycle
- **Why:** Bridge the gap between development and operations; automate, secure, and observe the application

**Key takeaway:** DevOps is not a single tool — it's an end-to-end mindset covering source control, testing, containers, CI/CD, security, and monitoring.

---

## Slide 2 – Application Overview (1 minute)

**Show:** Architecture diagram from README.md

- **Stack:** Java 17, Tomcat 9, Hibernate ORM, MySQL 8, Maven
- **Features:** User registration/login, product browsing, shopping cart, admin dashboard
- **What we added:** REST API (`/api/health`, `/api/products`), observability, test coverage

**Key takeaway:** We preserved the original application and built DevOps tooling around it without breaking anything.

---

## Slide 3 – Source Control & Workflow (1 minute)

**Show:** GitHub repository with branches and PRs

- **Branch strategy:** One feature branch per deliverable phase (7 branches)
- **Commits:** Meaningful messages following `feat/fix/chore(scope):` convention
- **Pull Requests:** One PR per phase, open for peer review on GitHub

**Key takeaway:** Every change is traceable. The Git history tells the story of the project.

---

## Slide 4 – CI/CD Pipeline (2 minutes)

**Show:** Jenkinsfile pipeline diagram / Jenkins UI screenshot

The Jenkins declarative pipeline runs 10 stages automatically on every push:

```
Checkout → Compile → Test → SAST → SCA → Package → 
Docker Build → Docker Push → Deploy K8s → DAST
```

- **Demo moment:** Trigger a pipeline run / show test results
- **Gating:** Docker push and K8s deploy are behind `params` — safe for dev
- **Test results:** 16 unit tests, 0 failures, archived in Jenkins

**Key takeaway:** From `git push` to running container — fully automated.

---

## Slide 5 – Docker & Kubernetes (2 minutes)

**Show:** `docker compose ps`, `kubectl get pods -n mycart`

**Docker Compose:**
- Two services: `app` (Tomcat 9) + `db` (MySQL 8.0)
- Health checks, named volumes, environment variable configuration
- Credentials never in source — `.env` file with `.env.example` template

**Kubernetes (Minikube):**
- Namespace `mycart` for isolation
- ConfigMap for non-secret config, Secret for credentials
- PersistentVolumeClaim for MySQL data
- Readiness + liveness probes using `/api/health`
- NodePort 30080 for external access

**Key takeaway:** The application runs identically in Docker Compose (dev) and Kubernetes (staging/prod).

---

## Slide 6 – Security (2 minutes)

**Show:** SpotBugs report summary / security-report.md

Three layers of security scanning:

1. **SAST (SpotBugs + FindSecBugs):**
   - 36 bugs found, 22 security category
   - Most critical: `PATH_TRAVERSAL_OUT` in ProductOperationServlet
   - `printStackTrace()` exposing stack traces (INFORMATION_EXPOSURE)

2. **SCA (OWASP Dependency-Check):**
   - 2 CVEs in dependencies: Hibernate 5.4.2 (CVE-2019-14900) and MySQL Connector 8.0.28 (CVE-2022-21363)
   - Upgrading accepted as known risk — requires breaking API changes

3. **DAST (OWASP ZAP):**
   - Configured in Jenkinsfile as a gated stage
   - Runs `zap-baseline.py` against live Docker Compose stack

**Key takeaway:** Security is shifted left — found in CI/CD pipeline before code reaches production.

---

## Slide 7 – Observability (1 minute)

**Show:** `curl http://localhost:8080/metrics` output + JSON log line

Three observability signals implemented:

1. **Metrics** (`/metrics` endpoint):
   - Prometheus text format
   - Request counters per path, error counts, average latency, uptime

2. **Structured Logging:**
   - JSON log line per request to stdout
   - Compatible with Elasticsearch, Loki, Splunk

   **Dashboard:** `/dashboard.html` shows live request count, errors, average latency, and uptime from `/metrics`.

3. **Distributed Tracing:**
   - `X-Trace-ID` header on every response
   - Correlates logs with individual requests

**Key takeaway:** We can answer "Is the application healthy?" and "What happened during this request?" with actual data.

---

## Slide 8 – Conclusions & Q&A (1 minute)

**What was accomplished:**

| Requirement | Status |
|---|---|
| GitHub workflow + branches | ✅ |
| REST API (86 lines) | ✅ |
| Jenkins CI/CD (10 stages) | ✅ |
| 16 Unit Tests (0 failures) | ✅ |
| Docker Compose (verified) | ✅ |
| Kubernetes (Minikube) | ✅ |
| Observability | ✅ |
| Security scans | ✅ |
| Documentation | ✅ |

**Pending (manual):**
- Peer review on GitHub PRs (requires real reviewer)
- Docker Hub push (requires credentials + explicit approval)
- NVD API key for OWASP DC full run

**Open question for instructor:**  
Does the < 150 lines requirement apply to the new REST API component (86 lines ✅) or the full application backend?

**Demo available:** Docker Compose stack running locally — can show live metrics, health endpoint, and Kubernetes pods.

---

*Questions welcome!*
