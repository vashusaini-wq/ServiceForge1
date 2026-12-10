# ServiceForge C4 Target State Architecture

**Version:** 1.0  
**Date:** 2026-12-10  
**Status:** Draft for Review  
**Traceability:** Based on E1 Phase 5.1 Architecture C4 Model

---

## Overview

This document provides C4 model diagrams for the **target state** of ServiceForge after modernization. Diagrams show the system at three levels of abstraction with traceability to E1 baseline.

---

## Level 1: System Context Diagram

### Target State Context

```mermaid
graph TB
    subgraph "External Actors"
        Dispatcher[Dispatcher<br/>Internal User<br/>Web Browser]
        AI[AI Agent<br/>Claude/GPT<br/>MCP Client]
    end
    
    subgraph "ServiceForge System"
        SF[ServiceForge<br/>Field Service Management<br/>HTTPS + Monitoring]
    end
    
    subgraph "External Systems"
        OpenAI[OpenAI API<br/>Chat Completions<br/>gpt-4o]
        Secrets[AWS Secrets Manager<br/>Database Credentials]
        Monitoring[Prometheus/Grafana<br/>Metrics & Dashboards]
    end
    
    Dispatcher -->|"HTTPS<br/>Views calendar,<br/>books jobs,<br/>reserves parts"| SF
    AI -->|"MCP Protocol<br/>Queries availability,<br/>reserves parts"| SF
    SF -->|"HTTPS<br/>Chat completions<br/>Circuit breaker"| OpenAI
    SF -->|"HTTPS<br/>Retrieve secrets<br/>at startup"| Secrets
    SF -->|"HTTP<br/>Expose metrics<br/>/actuator/prometheus"| Monitoring
    
    style SF fill:#1168bd,stroke:#0b4884,color:#ffffff
    style Dispatcher fill:#08427b,stroke:#052e56,color:#ffffff
    style AI fill:#08427b,stroke:#052e56,color:#ffffff
    style OpenAI fill:#999999,stroke:#6b6b6b,color:#ffffff
    style Secrets fill:#999999,stroke:#6b6b6b,color:#ffffff
    style Monitoring fill:#999999,stroke:#6b6b6b,color:#ffffff
```

### Changes from E1 Baseline

| Element | E1 Baseline | Target State | Rationale |
|---------|-------------|--------------|-----------|
| **Protocol** | HTTP | HTTPS | ADR-002 (security) |
| **Secrets** | Hardcoded | AWS Secrets Manager | ADR-003 (security) |
| **Monitoring** | None | Prometheus/Grafana | ADR-006 (observability) |
| **OpenAI** | Direct call | Circuit breaker | ADR-005 (resilience) |

---

## Level 2: Container Diagram

### Target State Containers

```mermaid
graph TB
    subgraph "User Devices"
        Browser[Web Browser<br/>Chrome/Firefox/Edge]
        MCPClient[MCP Client<br/>Claude Desktop/CLI]
    end
    
    subgraph "ServiceForge System"
        subgraph "Frontend Container"
            Angular[Angular SPA<br/>TypeScript<br/>v17.3.12+<br/>Port 4200]
        end
        
        subgraph "Backend Container"
            SpringBoot[Spring Boot API<br/>Java 17<br/>v3.2.5+<br/>Port 8080<br/>+ Actuator<br/>+ Resilience4j]
        end
        
        subgraph "MCP Container"
            MCPServer[MCP Server<br/>Node.js/TypeScript<br/>stdio]
        end
        
        subgraph "Data Container"
            PostgreSQL[(PostgreSQL 15+<br/>Database<br/>Port 5432<br/>+ WAL Archiving)]
        end
        
        subgraph "Reverse Proxy"
            Nginx[nginx<br/>TLS Termination<br/>Let's Encrypt<br/>Port 443]
        end
        
        subgraph "Monitoring Stack"
            Prometheus[Prometheus<br/>Metrics<br/>Port 9090]
            Grafana[Grafana<br/>Dashboards<br/>Port 3000]
            Loki[Loki<br/>Logs<br/>Port 3100]
        end
    end
    
    subgraph "External Services"
        OpenAI[OpenAI API<br/>gpt-4o]
        Secrets[AWS Secrets Manager]
        S3[AWS S3<br/>Backups]
    end
    
    Browser -->|"HTTPS"| Nginx
    Nginx -->|"HTTP"| Angular
    Angular -->|"HTTP<br/>REST API<br/>JSON"| SpringBoot
    MCPClient -->|"MCP Protocol<br/>stdio/JSON-RPC"| MCPServer
    MCPServer -->|"HTTP<br/>REST API<br/>JSON"| SpringBoot
    SpringBoot -->|"JDBC<br/>SQL"| PostgreSQL
    SpringBoot -->|"HTTPS<br/>REST API<br/>Circuit Breaker"| OpenAI
    SpringBoot -->|"HTTPS<br/>Get secrets"| Secrets
    SpringBoot -->|"HTTP<br/>/actuator/prometheus"| Prometheus
    SpringBoot -->|"HTTP<br/>JSON logs"| Loki
    PostgreSQL -->|"pg_dump<br/>Daily backup"| S3
    PostgreSQL -->|"WAL archive"| S3
    Prometheus -->|"Query metrics"| Grafana
    Loki -->|"Query logs"| Grafana
    
    style Angular fill:#1168bd,stroke:#0b4884,color:#ffffff
    style SpringBoot fill:#1168bd,stroke:#0b4884,color:#ffffff
    style MCPServer fill:#1168bd,stroke:#0b4884,color:#ffffff
    style PostgreSQL fill:#1168bd,stroke:#0b4884,color:#ffffff
    style Nginx fill:#1168bd,stroke:#0b4884,color:#ffffff
    style Prometheus fill:#1168bd,stroke:#0b4884,color:#ffffff
    style Grafana fill:#1168bd,stroke:#0b4884,color:#ffffff
    style Loki fill:#1168bd,stroke:#0b4884,color:#ffffff
```

### Container Details

#### 1. nginx (Reverse Proxy) - NEW
**Technology:** nginx 1.24+, Let's Encrypt  
**Purpose:** TLS termination, HTTPS enforcement  
**Responsibilities:**
- Terminate TLS/SSL connections
- Redirect HTTP → HTTPS
- Add security headers (HSTS)
- Serve static files (Angular build)

**Configuration:**
```nginx
server {
  listen 443 ssl http2;
  ssl_certificate /etc/letsencrypt/live/serviceforge.internal/fullchain.pem;
  ssl_certificate_key /etc/letsencrypt/live/serviceforge.internal/privkey.pem;
  
  location / {
    root /var/www/serviceforge;
    try_files $uri $uri/ /index.html;
  }
  
  location /api {
    proxy_pass http://localhost:8080;
  }
}
```

---

#### 2. Spring Boot API (Backend Container) - ENHANCED
**Technology:** Java 17, Spring Boot 3.2.5+, Spring Security, Resilience4j  
**Changes from E1:**
- ✅ Add Spring Boot Actuator (metrics endpoint)
- ✅ Add Resilience4j (circuit breaker)
- ✅ Add Spring Security (security headers only, no auth)
- ✅ Add Logstash encoder (JSON logging)
- ✅ Externalize secrets (AWS Secrets Manager)

**New Dependencies:**
```xml
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
<dependency>
  <groupId>io.github.resilience4j</groupId>
  <artifactId>resilience4j-spring-boot3</artifactId>
</dependency>
<dependency>
  <groupId>net.logstash.logback</groupId>
  <artifactId>logstash-logback-encoder</artifactId>
</dependency>
```

---

#### 3. Angular SPA (Frontend Container) - UPGRADED
**Technology:** Angular 17.3.12+ (upgraded from 17.3.0)  
**Changes from E1:**
- ✅ Upgrade to 17.3.12+ (fixes 8 CVEs)
- ✅ Add frontend tests (Jasmine/Karma)
- ✅ Add E2E tests (Playwright)

**Build Output:** Static files served by nginx

---

#### 4. PostgreSQL (Data Container) - ENHANCED
**Technology:** PostgreSQL 15+  
**Changes from E1:**
- ✅ Enable WAL archiving (point-in-time recovery)
- ✅ Daily pg_dump backups to S3
- ✅ Secrets from AWS Secrets Manager (not hardcoded)

**Configuration:**
```ini
# postgresql.conf
archive_mode = on
archive_command = 'aws s3 cp %p s3://serviceforge-backups/wal/%f'
wal_level = replica
```

---

#### 5. Prometheus (Metrics) - NEW
**Technology:** Prometheus 2.x  
**Purpose:** Metrics collection and alerting  
**Responsibilities:**
- Scrape /actuator/prometheus endpoint (15s interval)
- Store time-series metrics (30 days retention)
- Evaluate alerting rules
- Send alerts to Alertmanager

**Metrics Collected:**
- HTTP request rate, error rate, response time
- JVM heap usage, GC pauses, thread count
- Database connection pool usage
- Business metrics (jobs/hour, reservations/hour)

---

#### 6. Grafana (Dashboards) - NEW
**Technology:** Grafana 10.x  
**Purpose:** Metrics visualization  
**Responsibilities:**
- Display real-time dashboards
- Query Prometheus and Loki
- Alert visualization

**Dashboards:**
1. System Health (uptime, error rate, response time)
2. Business Metrics (jobs, reservations, chat usage)
3. Infrastructure (CPU, memory, disk, network)

---

#### 7. Loki (Logs) - NEW
**Technology:** Loki 2.x  
**Purpose:** Log aggregation  
**Responsibilities:**
- Collect JSON logs from Spring Boot
- Index logs by timestamp and labels
- Provide log query interface (LogQL)

**Log Format:**
```json
{
  "timestamp": "2026-12-10T14:30:00Z",
  "level": "INFO",
  "logger": "com.serviceforge.controller.TechnicianController",
  "message": "GET /api/technicians",
  "correlationId": "abc123",
  "userId": "dispatcher"
}
```

---

### Changes from E1 Baseline

| Container | E1 Status | Target Status | Change Type |
|-----------|-----------|---------------|-------------|
| **nginx** | ❌ Not present | ✅ Added | New container |
| **Spring Boot** | ✅ Present | ✅ Enhanced | Upgraded |
| **Angular** | ✅ Present | ✅ Upgraded | Security patch |
| **PostgreSQL** | ✅ Present | ✅ Enhanced | Backup config |
| **MCP Server** | ✅ Present | ✅ Maintained | No changes |
| **Prometheus** | ❌ Not present | ✅ Added | New container |
| **Grafana** | ❌ Not present | ✅ Added | New container |
| **Loki** | ❌ Not present | ✅ Added | New container |

---

## Level 3: Component Diagram (Backend Container)

### Target State Components

```mermaid
graph TB
    subgraph "Spring Boot API Container"
        subgraph "Controller Layer"
            TechCtrl[TechnicianController<br/>@RestController]
            ResvCtrl[ReservationController<br/>@RestController]
            ChatCtrl[ChatController<br/>@RestController]
        end
        
        subgraph "Service Layer"
            TechSvc[TechnicianAvailabilityService<br/>@Service]
            PartSvc[PartsReservationService<br/>@Service]
            ChatOrch[ChatOrchestrator<br/>@Service<br/>+ @CircuitBreaker]
            OpenAIClient[OpenAiChatClient<br/>@Component]
            MCPClient[McpStdioClient<br/>@Component]
        end
        
        subgraph "Repository Layer"
            TechRepo[TechnicianRepository<br/>@Repository]
            JobRepo[JobRepository<br/>@Repository]
            PartRepo[PartRepository<br/>@Repository<br/>+ @Lock PESSIMISTIC]
            ResvRepo[ReservationRepository<br/>@Repository]
            ChatRepo[ChatPendingReservationRepository<br/>@Repository]
        end
        
        subgraph "Security Layer - NEW"
            SecConfig[SecurityConfig<br/>@Configuration<br/>Security Headers]
        end
        
        subgraph "Observability Layer - NEW"
            Actuator[Spring Boot Actuator<br/>/actuator/prometheus<br/>/actuator/health]
            LogConfig[Logback Config<br/>JSON Logging]
        end
    end
    
    TechCtrl -->|uses| TechSvc
    ResvCtrl -->|uses| PartSvc
    ChatCtrl -->|uses| ChatOrch
    
    ChatOrch -->|@CircuitBreaker| OpenAIClient
    
    TechSvc -->|uses| TechRepo
    TechSvc -->|uses| JobRepo
    PartSvc -->|uses| PartRepo
    PartSvc -->|uses| ResvRepo
    
    SecConfig -->|configures| TechCtrl
    SecConfig -->|configures| ResvCtrl
    SecConfig -->|configures| ChatCtrl
    
    Actuator -->|exposes| TechSvc
    Actuator -->|exposes| PartSvc
    Actuator -->|exposes| ChatOrch
    
    style SecConfig fill:#ff9900,stroke:#cc7a00,color:#ffffff
    style Actuator fill:#ff9900,stroke:#cc7a00,color:#ffffff
    style LogConfig fill:#ff9900,stroke:#cc7a00,color:#ffffff
```

### New Components

#### SecurityConfig (NEW)
**Purpose:** Configure security headers without authentication  
**Responsibilities:**
- Add HSTS header (max-age=31536000)
- Add CSP header (default-src 'self')
- Add X-Frame-Options: DENY
- Add X-Content-Type-Options: nosniff

**Implementation:**
```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {
  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
      .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
      .headers(headers -> headers
        .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'self'"))
        .frameOptions(frame -> frame.deny())
        .httpStrictTransportSecurity(hsts -> hsts.maxAgeInSeconds(31536000))
      )
      .csrf(csrf -> csrf.disable());
    return http.build();
  }
}
```

---

#### Spring Boot Actuator (NEW)
**Purpose:** Expose metrics and health endpoints  
**Endpoints:**
- `/actuator/health` - Health check (liveness/readiness)
- `/actuator/prometheus` - Prometheus metrics
- `/actuator/info` - Application info

**Configuration:**
```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,prometheus,info
  metrics:
    export:
      prometheus:
        enabled: true
```

---

#### Circuit Breaker (NEW)
**Purpose:** Protect against OpenAI API failures  
**Configuration:**
```java
@Service
public class ChatOrchestrator {
  @CircuitBreaker(name = "openai", fallbackMethod = "fallbackChatResponse")
  public ChatResponse chat(ChatRequest request) {
    return openAiClient.complete(request);
  }
  
  private ChatResponse fallbackChatResponse(ChatRequest request, Exception e) {
    return new ChatResponse("Chat service temporarily unavailable.", null, null);
  }
}
```

---

### Changes from E1 Baseline

| Component | E1 Status | Target Status | Change Type |
|-----------|-----------|---------------|-------------|
| **Controllers** | ✅ Present | ✅ Maintained | No changes |
| **Services** | ✅ Present | ✅ Enhanced | Add @CircuitBreaker |
| **Repositories** | ✅ Present | ✅ Maintained | No changes |
| **SecurityConfig** | ❌ Not present | ✅ Added | New component |
| **Actuator** | ❌ Not present | ✅ Added | New component |
| **LogConfig** | ⚠️ Default | ✅ Enhanced | JSON logging |

---

## Traceability Tables

### Level 1: System Context Traceability

| Element | E1 Baseline | Target State | ADR Reference |
|---------|-------------|--------------|---------------|
| **Dispatcher → ServiceForge** | HTTP | HTTPS | ADR-002 |
| **ServiceForge → OpenAI** | Direct call | Circuit breaker | ADR-005 |
| **ServiceForge → Secrets** | Hardcoded | AWS Secrets Manager | ADR-003 |
| **ServiceForge → Monitoring** | None | Prometheus/Grafana | ADR-006 |

---

### Level 2: Container Traceability

| Container | E1 Baseline | Target State | ADR Reference |
|-----------|-------------|--------------|---------------|
| **nginx** | Not present | Added (HTTPS) | ADR-002 |
| **Spring Boot** | 3.2.5 | 3.2.5+ (Actuator, Resilience4j) | ADR-005, ADR-006 |
| **Angular** | 17.3.0 (8 CVEs) | 17.3.12+ (0 CVEs) | ADR-001 |
| **PostgreSQL** | No backups | WAL + pg_dump | ADR-008 |
| **Prometheus** | Not present | Added (metrics) | ADR-006 |
| **Grafana** | Not present | Added (dashboards) | ADR-006 |
| **Loki** | Not present | Added (logs) | ADR-006 |

---

### Level 3: Component Traceability

| Component | E1 Baseline | Target State | ADR Reference |
|-----------|-------------|--------------|---------------|
| **SecurityConfig** | Not present | Added (headers) | ADR-004 |
| **Actuator** | Not present | Added (metrics) | ADR-006 |
| **Circuit Breaker** | Not present | Added (OpenAI) | ADR-005 |
| **JSON Logging** | Plain text | Structured JSON | ADR-006 |

---

## Deployment Architecture

### Target Deployment Model

```mermaid
graph TB
    subgraph "Production Environment"
        subgraph "Application Tier"
            LB[Load Balancer<br/>nginx]
            App1[Spring Boot<br/>Instance 1]
            App2[Spring Boot<br/>Instance 2]
        end
        
        subgraph "Data Tier"
            DB[(PostgreSQL<br/>Primary)]
            DBReplica[(PostgreSQL<br/>Read Replica)]
        end
        
        subgraph "Monitoring Tier"
            Prom[Prometheus]
            Graf[Grafana]
            Loki2[Loki]
        end
        
        subgraph "External Services"
            S3[AWS S3<br/>Backups]
            Secrets2[AWS Secrets Manager]
        end
    end
    
    LB --> App1
    LB --> App2
    App1 --> DB
    App2 --> DB
    App1 --> DBReplica
    App2 --> DBReplica
    DB --> S3
    App1 --> Prom
    App2 --> Prom
    App1 --> Loki2
    App2 --> Loki2
    Prom --> Graf
    Loki2 --> Graf
    App1 --> Secrets2
    App2 --> Secrets2
    
    style LB fill:#1168bd,stroke:#0b4884,color:#ffffff
    style App1 fill:#1168bd,stroke:#0b4884,color:#ffffff
    style App2 fill:#1168bd,stroke:#0b4884,color:#ffffff
    style DB fill:#1168bd,stroke:#0b4884,color:#ffffff
```

### Deployment Characteristics

| Characteristic | Target State | Rationale |
|----------------|--------------|-----------|
| **Horizontal Scaling** | 2+ instances | Stateless backend |
| **Load Balancing** | nginx round-robin | Simple, effective |
| **Database** | Primary + read replica | Read scalability |
| **Backups** | S3 (daily + WAL) | Durability, compliance |
| **Secrets** | AWS Secrets Manager | Security best practice |
| **Monitoring** | Centralized stack | Single pane of glass |

---

## Summary

### Target Architecture Improvements

| Area | E1 Score | Target Score | Key Changes |
|------|----------|--------------|-------------|
| **Security** | 5/10 | 9/10 | HTTPS, secrets, CVE fixes |
| **Operations** | 4/10 | 9/10 | Monitoring, CI/CD, backups |
| **Resilience** | 6/10 | 8/10 | Circuit breaker, backups |
| **Observability** | 2/10 | 9/10 | Metrics, logs, dashboards |

### Implementation Effort

| Phase | Effort | Priority | ADRs |
|-------|--------|----------|------|
| **Phase 1: Security** | 8-12h | P0 | ADR-001, ADR-002, ADR-003, ADR-004 |
| **Phase 2: Operations** | 16-20h | P1 | ADR-006, ADR-007, ADR-008 |
| **Phase 3: Resilience** | 2-4h | P1 | ADR-005 |

**Total Effort:** 26-36 hours (3-5 days)

---

**Document Status:** Draft for Review  
**Last Updated:** 2026-12-10  
**Version:** 1.0
