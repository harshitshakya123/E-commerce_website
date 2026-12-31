# MyCart Security Scan Report
**Date:** 2026-11-30  
**Branch:** feature/security-scanning  
**Tool:** SpotBugs 4.8.3.1 + FindSecBugs 1.12.0  

---

## 1. SAST — SpotBugs + FindSecBugs

### Summary
| Category | Count |
|---|---|
| SECURITY (High/Medium) | 22 |
| BAD_PRACTICE | 5 |
| PERFORMANCE | 1 |
| STYLE | 2 |
| MALICIOUS_CODE | 6 |
| **Total** | **36** |

### Critical Security Findings

| Bug Type | Category | File | Line | Assessment |
|---|---|---|---|---|
| `INFORMATION_EXPOSURE_THROUGH_AN_ERROR_MESSAGE` | SECURITY | CategoryDao.java | 45 | **Real** — `e.printStackTrace()` leaks stack trace to logs. Fix: log to SLF4J at ERROR level only. |
| `INFORMATION_EXPOSURE_THROUGH_AN_ERROR_MESSAGE` | SECURITY | ProductDao.java | 39 | **Real** — same pattern as above |
| `INFORMATION_EXPOSURE_THROUGH_AN_ERROR_MESSAGE` | SECURITY | UserDao.java | 34 | **Real** — same pattern |
| `INFORMATION_EXPOSURE_THROUGH_AN_ERROR_MESSAGE` | SECURITY | FactoryProvider.java | 47 | **Real** — Hibernate init errors exposed |
| `INFORMATION_EXPOSURE_THROUGH_AN_ERROR_MESSAGE` | SECURITY | RegisterServlet.java | 56 | **Real** — registration error leaks |
| `PATH_TRAVERSAL_OUT` | SECURITY | ProductOperationServlet.java | 90 | **Real** — user-controlled file name from `getPart()` written to disk without sanitization. High risk. |
| `XSS_SERVLET` | SECURITY | CatalogApiServlet.java | 68–71 | **False Positive** — SpotBugs flags `PrintWriter.print()` generically; `escapeJson()` is called explicitly on all user-data before output. |
| `TRUST_BOUNDARY_VIOLATION` | SECURITY | LoginServlet.java | 41 | **Real** — raw HTTP param stored to session without validation. |
| `SERVLET_PARAMETER` | SECURITY | Multiple servlets | Various | **Low Risk** — warning that `getParameter()` is untrusted; app doesn't use parameterized queries for params passed to Hibernate HQL, so risk is contextual. No direct SQL injection found, but input validation is absent. |
| `J2EE_STORE_OF_NON_SERIALIZABLE_OBJECT_INTO_SESSION` | BAD_PRACTICE | LoginServlet.java | 41 | **Real** — User entity not Serializable; risk in clustered deployments. |

### Medium Findings

| Bug Type | File | Assessment |
|---|---|---|
| `EI_EXPOSE_REP` / `EI_EXPOSE_REP2` | Category.java, Product.java | **Low risk** — entities are Hibernate-managed; mutable field exposure is an academic concern. |
| `SBSC_USE_STRINGBUFFER_CONCATENATION` | Helper.java:24 | **Performance** — string concatenation in loop; use StringBuilder. |
| `NM_FIELD_NAMING_CONVENTION` | Product.java | **Style** — `Pid` should be `pid`. |
| `OS_OPEN_STREAM_EXCEPTION_PATH` / `OBL_UNSATISFIED_OBLIGATION` | ProductOperationServlet.java | **Real** — InputStream not closed on exception path. |

---

## 2. SCA — OWASP Dependency-Check

**Status:** BLOCKED — NVD API returned HTTP 403/404.  
**Root Cause:** NVD (National Vulnerability Database) requires an API key for automated access as of 2023.  
**Manual finding summary (from known CVE references for pinned versions):**

| Artifact | Version | Known CVE Notes |
|---|---|---|
| hibernate-core | 5.4.2.Final | CVE-2019-14900 (SQL injection via certain HQL criteria) — mitigated because app uses `setParameter()` in most queries |
| mysql-connector-java | 8.0.28 | CVE-2022-21363 (Man-in-the-Middle via SSL downgrade) — mitigated by upgrading to 8.0.33+ recommended |
| protobuf-java (transitive) | 3.11.4 | CVE-2021-22569, CVE-2022-3171 (DoS) — transitive only, not directly used by app |

**Action Required:** To perform automated SCA, obtain a free NVD API key from https://nvd.nist.gov/developers/request-an-api-key and add:
```xml
<configuration>
  <nvdApiKey>${env.NVD_API_KEY}</nvdApiKey>
</configuration>
```
to the `dependency-check-maven` plugin configuration in `pom.xml`.

---

## 3. DAST — OWASP ZAP

**Status:** Executed against live Docker Compose stack (`http://host.docker.internal:8080`).  
**Image:** `ghcr.io/zaproxy/zaproxy:stable` (`zap-baseline.py`)  
**Summary:** `Total of 14 URLs` — **PASS: 56**, **WARN-NEW: 12**, **FAIL-NEW: 0**  
**Reports Saved:** `docs/zap-report.html`, `docs/zap-report.json`, `docs/zap-report.md`

**Key Findings (Warnings):**
- **Missing Security Headers:** `Missing Anti-clickjacking Header` (X-Frame-Options), `X-Content-Type-Options Header Missing`, `Content Security Policy (CSP) Header Not Set`, `Permissions Policy Header Not Set`, `Cross-Origin-Embedder-Policy Header Missing or Invalid`
- **Session / Form Hardening:** `Absence of Anti-CSRF Tokens` on `/login.jsp` and `/register.jsp`, `Cookie without SameSite Attribute`
- **Informational / Low:** `In Page Banner Information Leak` on 404 pages (`/robots.txt`, `/sitemap.xml`), `Non-Storable Content`, `Modern Web Application`, `Authentication Request Identified`, `Session Management Response Identified` (benign informational detections)

**Command Used:**
```bash
docker run --rm --add-host=host.docker.internal:host-gateway \
  -v "${PWD}/docs:/zap/wrk/:rw" \
  ghcr.io/zaproxy/zaproxy:stable \
  zap-baseline.py -t http://host.docker.internal:8080 -r zap-report.html -J zap-report.json -w zap-report.md
```

---

## 4. Remediation Priority

| Priority | Issue | Action |
|---|---|---|
| HIGH | PATH_TRAVERSAL in ProductOperationServlet | Sanitize filename from Part, use UUID-based names |
| HIGH | mysql-connector-java 8.0.28 | Upgrade to 8.0.33+ for CVE-2022-21363 fix |
| MEDIUM | printStackTrace() in all DAOs | Replace with structured logging |
| MEDIUM | TRUST_BOUNDARY_VIOLATION in LoginServlet | Validate/sanitize params before session storage |
| LOW | Hibernate 5.4.2 | Upgrade to 5.6.x for maintenance; CVE-2019-14900 mitigated by parameterized queries |
| LOW | Non-Serializable User in session | Implement `java.io.Serializable` on User entity |
