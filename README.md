# MyCart – Java E-Commerce Application

> **University DevOps Project** | Bacem Sakji  
> A complete DevOps implementation around an existing Java Servlet/JSP e-commerce application.

---

## Table of Contents

1. [Architecture Overview](#architecture-overview)
2. [Prerequisites](#prerequisites)
3. [Quick Start](#quick-start)
4. [Build](#build)
5. [Running Tests](#running-tests)
6. [Docker & Docker Compose](#docker--docker-compose)
7. [Kubernetes Deployment](#kubernetes-deployment)
8. [CI/CD Pipeline](#cicd-pipeline)
9. [Observability](#observability)
10. [Security](#security)
11. [REST API Reference](#rest-api-reference)
12. [Troubleshooting](#troubleshooting)
13. [Contributing](#contributing)

---

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────────┐
│                        Developer Machine                        │
│                                                                 │
│  ┌──────────┐  push  ┌──────────┐  trigger  ┌──────────────┐  │
│  │  VSCode  │───────▶│  GitHub  │──────────▶│   Jenkins    │  │
│  └──────────┘        └──────────┘            │   Pipeline   │  │
│                                              └──────┬───────┘  │
│                                                     │          │
│         ┌───────────────────────────────────────────▼──────┐   │
│         │                Jenkins Stages                     │   │
│         │  Checkout → Compile → Test → SAST → SCA →        │   │
│         │  Package WAR → Docker Build → Docker Push →       │   │
│         │  Deploy K8s → DAST                                │   │
│         └───────────────────────────────────────────────────┘   │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │                    Minikube Cluster                       │   │
│  │                                                          │   │
│  │  ┌─────────────────────┐    ┌──────────────────────┐    │   │
│  │  │   mycart-app Pod    │    │  mycart-mysql Pod     │    │   │
│  │  │  (Tomcat 9/JDK17)  │───▶│  (MySQL 8.0)          │    │   │
│  │  │  Port 8080          │    │  Port 3306             │    │   │
│  │  └────────┬────────────┘    └──────────────────────┘    │   │
│  │           │ /metrics /api/health                         │   │
│  │  NodePort 30080 (external access)                        │   │
│  └──────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────┘
```

### Component Stack

| Layer | Technology |
|---|---|
| Application Server | Apache Tomcat 9 / JDK 17 |
| Web Framework | Java Servlet / JSP (javax.servlet) |
| ORM | Hibernate 5.4.2.Final |
| Database | MySQL 8.0 |
| Build | Apache Maven 3.9+ |
| Containerization | Docker / Docker Compose |
| Orchestration | Kubernetes (Minikube) |
| CI/CD | Jenkins (Declarative Pipeline) |
| Metrics | Custom Prometheus-format `/metrics` endpoint |
| Logging | Structured JSON (stdout) |
| SAST | SpotBugs + FindSecBugs |
| SCA | OWASP Dependency-Check |
| DAST | OWASP ZAP (baseline scan) |

---

## Prerequisites

| Tool | Version | Notes |
|---|---|---|
| JDK | 17+ | Bytecode target: Java 8 |
| Apache Maven | 3.9+ | `mvn --version` |
| Docker Desktop | 4.x+ | Docker Compose v2 included |
| Minikube | 1.32+ | `minikube version` |
| kubectl | 1.28+ | Bundled with Docker Desktop |
| Jenkins | LTS | Required for CI/CD |

### Jenkins Plugins Required

- Pipeline
- Docker Pipeline
- JUnit Plugin
- Warnings Next Generation (SpotBugs reports)
- Credentials Binding
- Kubernetes CLI (optional, for K8s stage)

---

## Quick Start

```bash
# 1. Clone the repository
git clone https://github.com/bacemsakji/devops_website.git
cd devops_website

# 2. Copy env template and fill in values
cp .env.example .env
# Edit .env with your database credentials

# 3. Build the WAR
mvn clean package -DskipTests

# 4. Start with Docker Compose
docker compose up -d

# 5. Open the application
# http://localhost:8080
```

---

## Build

```bash
# Full build + tests
mvn clean package

# Build only (skip tests)
mvn clean package -DskipTests

# Tests only
mvn test

# SAST scan
mvn spotbugs:spotbugs

# SCA scan (requires NVD_API_KEY env var)
mvn dependency-check:check
```

Build output: `target/mycart.war`

---

## Running Tests

The project includes **16 unit tests** across 5 test classes:

| Test Class | Tests | What It Covers |
|---|---|---|
| `ProductTest` | 6 | Product entity validation |
| `UserTest` | 2 | User entity fields |
| `HelperTest` | 3 | Utility / helper methods |
| `CatalogApiServletTest` | 3 | REST API servlet response |
| `FactoryProviderTest` | 2 | Environment variable config |

```bash
mvn test
# Expected: Tests run: 16, Failures: 0, Errors: 0, Skipped: 0
```

---

## Docker & Docker Compose

### Environment Configuration

Copy `.env.example` to `.env` and set your credentials:

```bash
cp .env.example .env
```

**`.env.example`** (safe, committed to repo):
```
DB_HOST=db
DB_PORT=3306
DB_NAME=mycartdb
DB_USER=mycart_user
DB_PASSWORD=changeme
MYSQL_ROOT_PASSWORD=changeme_root
```

> **Never commit `.env` to Git.** It is listed in `.gitignore`.

### Starting the Stack

```bash
# Build the WAR first
mvn clean package -DskipTests

# Build Docker image and start all services
docker compose up -d --build

# View logs
docker compose logs -f app

# Stop all services
docker compose down

# Stop and remove volumes (deletes database data)
docker compose down -v
```

> **Port Note:** MySQL is exposed on host port **3307** (not 3306) to avoid conflict  
> with any locally-running MySQL. The app container uses port 3306 internally.

### Health Checks

```bash
# Application health
curl http://localhost:8080/api/health

# Prometheus metrics
curl http://localhost:8080/metrics

# Products API
curl http://localhost:8080/api/products
```

### Expected Responses

```json
// GET /api/health
{"status":"UP","service":"mycart-catalog-api","timestamp":1796053057890}

// GET /api/products
[]  // or array of product objects when database has data
```

---

## Kubernetes Deployment

### Prerequisites

```bash
# Start Minikube (2 CPU, 3 GB RAM recommended)
minikube start --cpus=2 --memory=3072

# Load the mycart image into Minikube (since we're not pushing to a registry)
# First build the WAR and Docker image:
mvn clean package -DskipTests
docker build -t mycart:latest .
minikube image load mycart:latest
```

### Deploy

```bash
# 1. Apply namespace and config (no secrets)
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/configmap.yaml

# 2. Create the database secret (NEVER commit real passwords to Git)
kubectl create secret generic mycart-db-secret -n mycart \
  --from-literal=MYSQL_ROOT_PASSWORD='YourSecureRootPassword' \
  --from-literal=MYSQL_USER='mycart_user' \
  --from-literal=MYSQL_PASSWORD='YourSecureAppPassword'

# 3. Deploy MySQL (PVC + Deployment + Service)
kubectl apply -f k8s/mysql-pvc.yaml
kubectl apply -f k8s/mysql-deployment.yaml
kubectl apply -f k8s/mysql-service.yaml

# 4. Wait for MySQL to be ready
kubectl rollout status deployment/mycart-mysql -n mycart --timeout=180s

# 5. Deploy the application
kubectl apply -f k8s/app-deployment.yaml
kubectl apply -f k8s/app-service.yaml

# 6. Wait for the app to be ready
kubectl rollout status deployment/mycart-app -n mycart --timeout=120s
```

### Verify Deployment

```bash
# Check all pods
kubectl get pods -n mycart

# Check services
kubectl get svc -n mycart

# Check pod logs
kubectl logs -l app=mycart-app -n mycart
kubectl logs -l app=mycart-mysql -n mycart

# Access the application (option 1: port-forward)
kubectl port-forward svc/mycart-app 8081:8080 -n mycart
# Then open: http://localhost:8081

# Access the application (option 2: minikube service)
minikube service mycart-app -n mycart --url
```

### Kubernetes Manifests

| File | Description |
|---|---|
| `k8s/namespace.yaml` | `mycart` namespace |
| `k8s/configmap.yaml` | Non-secret DB config (host, port, name) |
| `k8s/secret.example.yaml` | Secret template — **do not commit real values** |
| `k8s/mysql-pvc.yaml` | 1Gi persistent volume for MySQL data |
| `k8s/mysql-deployment.yaml` | MySQL 8.0 deployment with health probes |
| `k8s/mysql-service.yaml` | ClusterIP service for MySQL |
| `k8s/app-deployment.yaml` | MyCart app deployment |
| `k8s/app-service.yaml` | NodePort 30080 for external access |

---

## CI/CD Pipeline

The `Jenkinsfile` defines a 10-stage declarative pipeline:

```
Checkout → Compile → Unit Tests → SAST → SCA → Package WAR →
Docker Build → Docker Push → Deploy K8s → DAST
```

### Pipeline Parameters

| Parameter | Default | Description |
|---|---|---|
| `PUSH_IMAGE` | `false` | Whether to push image to Docker Hub |
| `DEPLOY_K8S` | `false` | Whether to deploy to Kubernetes |
| `RUN_DAST` | `false` | Whether to run OWASP ZAP scan |
| `DOCKER_IMAGE` | `bacemsakji/mycart` | Docker Hub image name |
| `IMAGE_TAG` | `latest` | Docker image tag |

### Required Jenkins Credentials

| Credential ID | Type | Used By |
|---|---|---|
| `dockerhub-credentials` | Username/Password | Docker Push stage |

### Setup Jenkins

```bash
# Start Jenkins container (pre-existing volume)
docker start jenkins
# Jenkins runs on http://localhost:8080

# Stop the compose stack first (port conflict):
docker compose stop app
```

### Environment Variables for Pipeline

Set in Jenkins → Manage Jenkins → Environment Variables:

| Variable | Description |
|---|---|
| `NVD_API_KEY` | Free API key from https://nvd.nist.gov/developers/request-an-api-key |

---

## Observability

### Metrics

The application exposes Prometheus-format metrics at `/metrics`:

```bash
curl http://localhost:8080/metrics
```

**Available metrics:**

| Metric | Type | Description |
|---|---|---|
| `mycart_requests_total` | Counter | Total HTTP requests (labeled by path) |
| `mycart_requests_global_total` | Counter | Global HTTP request count |
| `mycart_errors_total` | Counter | HTTP 5xx errors (labeled by path) |
| `mycart_request_duration_ms_total` | Counter | Total latency accumulated |
| `mycart_request_avg_duration_ms` | Gauge | Average response time per path |
| `mycart_uptime_seconds` | Gauge | Application uptime |

**Example output:**
```
# HELP mycart_requests_total Total HTTP requests
# TYPE mycart_requests_total counter
mycart_requests_total{path="/api"} 12.0
mycart_requests_total{path="/metrics"} 3.0
mycart_uptime_seconds 145.3
```

### Dashboard

Open `http://localhost:8080/dashboard.html` (also linked in the navbar as **Dashboard**).  
The page reads `/metrics` every 5 seconds and shows total requests, 5xx errors, average response time, uptime, and a per-path table.  
It has no external dependencies and works in Docker Compose and Kubernetes.

### Structured Logging

Every request produces a JSON log line to stdout:

```json
{
  "timestamp": "2026-01-01T12:00:00.000Z",
  "level": "INFO",
  "event": "http_request",
  "method": "GET",
  "path": "/api/health",
  "status": 200,
  "duration_ms": 5,
  "trace_id": "a1b2c3d4"
}
```

### Trace IDs

Each response includes an `X-Trace-ID` header for request correlation:

```bash
curl -v http://localhost:8080/api/health 2>&1 | grep X-Trace-ID
# X-Trace-ID: 3f9a1b2c
```

---

## Security

### SAST – SpotBugs + FindSecBugs

Run the static analysis:

```bash
mvn spotbugs:spotbugs
# Report: target/spotbugsXml.xml
```

**Key findings (Phase 4):**
- `PATH_TRAVERSAL_OUT` in `ProductOperationServlet` — file path handling
- `INFORMATION_EXPOSURE` via `printStackTrace()` in all DAO classes
- `TRUST_BOUNDARY_VIOLATION` in `LoginServlet` — unvalidated session data
- `SERVLET_PARAMETER` throughout — missing input validation

See [`security-report.md`](security-report.md) for full details.

### SCA – OWASP Dependency-Check

```bash
# Requires free NVD API key (https://nvd.nist.gov/developers/request-an-api-key)
export NVD_API_KEY=your-key-here
mvn dependency-check:check
# Report: target/dependency-check-report.html
```

**Known CVEs in dependencies:**
- `hibernate-core:5.4.2.Final` → CVE-2019-14900 (SQL injection via HQL)
- `mysql-connector-java:8.0.28` → CVE-2022-21363 (man-in-the-middle)

> These are inherited from the original project. Upgrading requires compatibility testing  
> (Hibernate 6+ has breaking API changes; MySQL connector upgrades may need Spring config).

### DAST – OWASP ZAP

Run against a live instance (Docker Compose stack):

```bash
# Start the stack
docker compose up -d

# Run ZAP baseline scan
docker run --rm --add-host=host.docker.internal:host-gateway \
  -v ${PWD}:/zap/wrk/:rw \
  ghcr.io/zaproxy/zaproxy:stable \
  zap-baseline.py -t http://host.docker.internal:8080 -r zap-report.html

# Report: zap-report.html
```

---

## REST API Reference

The `CatalogApiServlet` is registered at `/api/*`:

| Endpoint | Method | Description | Response |
|---|---|---|---|
| `/api/health` | GET | Service health check | `{"status":"UP","service":"mycart-catalog-api","timestamp":...}` |
| `/api/products` | GET | List all products from DB | `[{"id":1,"name":"...","price":...}]` |

> This satisfies the assignment's < 150 lines standalone API requirement.  
> The servlet itself is 86 lines of code (`src/main/java/com/learn/mycart/servlets/CatalogApiServlet.java`).

---

## Troubleshooting

### Port 3306 conflict (local MySQL)

```bash
# MySQL in docker-compose is mapped to host port 3307
docker compose ps
# Connect locally:
mysql -h 127.0.0.1 -P 3307 -u mycart_user -p
```

### Minikube image pull errors (ImagePullBackOff)

The app deployment uses `imagePullPolicy: IfNotPresent`. If you rebuild the image:

```bash
# Rebuild and reload into Minikube
mvn clean package -DskipTests
docker build -t mycart:latest .
minikube image load mycart:latest
kubectl rollout restart deployment/mycart-app -n mycart
```

### OWASP Dependency-Check NVD 403 errors

The NVD API requires a free API key since 2023:

1. Register at https://nvd.nist.gov/developers/request-an-api-key
2. Add to Jenkins: Manage Jenkins → Environment Variables → `NVD_API_KEY`
3. Or set locally: `export NVD_API_KEY=your-key && mvn dependency-check:check`

### Jenkins port 8080 conflict

Jenkins and the app both use port 8080. Options:
- Stop the compose app before starting Jenkins: `docker compose stop app`
- Change Jenkins host port in its `docker run` command to 9090

### Tomcat 404 on all pages

This was caused by a misconfigured `web.xml` servlet mapping (now fixed). If you see 404:
```bash
docker compose logs app | grep ERROR
# Check for "No servlet..." messages
```

### Application connects to localhost instead of DB container

The app reads `DB_HOST` env var. In Docker Compose, `DB_HOST=db` resolves to the MySQL container.
In Kubernetes, `DB_HOST=mycart-mysql` resolves to the ClusterIP service.

---

## Contributing

### Branch Strategy

```
master ← feature/finalization
         ├── feature/kubernetes-deployment
         ├── feature/ci-cd-pipeline
         ├── feature/observability
         ├── feature/security-scanning
         ├── feature/docker-compose
         ├── feature/app-config-tests
         └── chore/devops-baseline
```

### Commit Convention

```
feat(scope): short description     # new feature
fix(scope): short description      # bug fix
chore(scope): short description    # maintenance
docs(scope): short description     # documentation only
```

### Pull Request Process

1. Create a feature branch from `master`
2. Open a PR with a clear description of changes
3. Request a peer review (at least one approval required)
4. Merge after CI passes

---

*Project originally authored by Harshit Shakya. DevOps implementation by Bacem Sakji.*
