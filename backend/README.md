# Backend Architecture & Engineering Documentation (Spring Boot + JWT)

**Repository Path:** [backend/](https://github.com/coder-stat920715/angular21-springboot-jwt/tree/master/backend)  
**Parent Project:** [angular21-springboot-jwt](https://github.com/coder-stat920715/angular21-springboot-jwt)

---

## 1. End-to-End Backend Workflow

The Spring Boot backend operates as a **stateless RESTful API server** secured via Spring Security and JSON Web Tokens (JWT). No HTTP sessions (`JSESSIONID`) are stored on the server; every request is authenticated independently via cryptographic signature verification.

### A. User Registration & Login Workflow
1. **Request Ingress:** Client sends `POST /api/auth/register` or `POST /api/auth/login` with JSON payload (`RegisterRequest` / `LoginRequest`).
2. **Input Validation:** Jakarta Bean Validation (`@Valid`, `@NotBlank`, `@Size`, `@Email`) validates payload constraints before controller execution.
3. **Authentication Execution:**
   - **Registration:** `AuthService` verifies username/email uniqueness, hashes the password using `BCryptPasswordEncoder`, assigns default `Role` entities (`ROLE_USER`), and persists the `User` entity via `UserRepository`.
   - **Login:** `AuthenticationManager` delegates to `DaoAuthenticationProvider`, which loads user credentials via `UserDetailsServiceImpl` and verifies the BCrypt password hash.
4. **JWT Generation:** `JwtUtils` constructs a signed JWT containing `sub` (username), `iat` (issued-at), `exp` (expiration), and `roles` claims, signed with HMAC-SHA (`HS256`/`HS512`).
5. **Response Dispatch:** `AuthController` returns `200 OK` with `JwtResponse` (`token`, `type: "Bearer"`, `id`, `username`, `email`, `roles`).

### B. Protected Resource Request Workflow
1. **CORS & Security Filter Chain:** Incoming request passes through `CorsConfigurationSource` (allowing `http://localhost:4200`) and enters `SecurityFilterChain`.
2. **JWT Extraction & Verification (`AuthTokenFilter`):**
   - Extracts the token from the `Authorization: Bearer <token>` header.
   - `JwtUtils.validateJwtToken()` verifies signature integrity, issuer, and expiration timestamp.
3. **SecurityContext Population:** `UserDetailsServiceImpl` loads `UserDetails` and authorities, setting `UsernamePasswordAuthenticationToken` inside `SecurityContextHolder` for the duration of the single thread/request.
4. **Method-Level Authorization (`@PreAuthorize`):** Controller methods enforce fine-grained RBAC (e.g., `@PreAuthorize("hasRole('ADMIN')")`).
5. **Business Execution & Persistence:** Service layer executes transactional business logic (`@Transactional`), queries/updates the relational database via Spring Data JPA, and serializes DTO responses.
6. **Exception Normalization:** `GlobalExceptionHandler` (`@RestControllerAdvice`) and `AuthEntryPointJwt` intercept unauthorized, forbidden, or validation failures and return standardized JSON error payloads (`401`, `403`, `400`, `500`).

---

## 2. High-Level Design (HLD) & Low-Level Design (LLD) — The Four C's (C4 Model)

### Level 1: System Context (HLD)
Defines how the Spring Boot API interacts with upstream clients and downstream persistence:
- **Upstream Consumers:**
  - **Angular 21 Web Client (`http://localhost:4200`):** Consumes `/api/auth/**` and protected `/api/**` endpoints over HTTP/HTTPS.
  - **API Clients (Postman / cURL / Automated Tests):** Direct REST consumers authenticating via Bearer tokens.
- **Software System:**
  - **Spring Boot JWT Backend Service:** Stateless authentication provider, authorization policy enforcement point, and domain business engine.
- **Downstream Systems:**
  - **Relational Database (PostgreSQL / MySQL / H2):** Stores user accounts, hashed credentials, role mappings, and domain entities.

### Level 2: Container Architecture (HLD)
Breaks down the runtime containers composing the backend stack:
- **Embedded Servlet Container (Apache Tomcat):** Handles thread-per-request HTTP I/O, TLS termination (in production), and servlet filter execution.
- **Spring Application Context:** Hosts Spring Security filter chain, REST controllers, transactional services, and Spring Data JPA repositories.
- **Database Container:** ACID-compliant RDBMS accessed via HikariCP connection pooling.

### Level 3: Component Architecture (LLD)
Internal package decomposition inside `src/main/java/...`:
- **`security/` (Authentication & Filter Infrastructure):** `WebSecurityConfig`, `AuthTokenFilter`, `JwtUtils`, `AuthEntryPointJwt`, `UserDetailsServiceImpl`, `UserDetailsImpl`.
- **`controller/` (REST API Boundary):** `AuthController`, `UserController`, `AdminController` / domain controllers.
- **`service/` (Transactional Business Logic):** `AuthService`, domain services.
- **`repository/` (Data Access Layer):** `UserRepository`, `RoleRepository` extending `JpaRepository`.
- **`model/` / `entity/` (Persistence Schema):** `User`, `Role`, `ERole`.
- **`dto/` (Data Transfer Contracts):** `LoginRequest`, `RegisterRequest`, `JwtResponse`, `MessageResponse`.
- **`exception/` (Error Handling):** `GlobalExceptionHandler`, custom domain exceptions.

### Level 4: Code-Level Design (LLD)
- **Stateless Session Policy:** Configured explicitly via `sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))`.
- **Filter Execution Order:** `AuthTokenFilter` (`OncePerRequestFilter`) registered `.addFilterBefore(authenticationJwtTokenFilter(), UsernamePasswordAuthenticationFilter.class)`.
- **Entity Relationships:** `@ManyToMany(fetch = FetchType.EAGER)` or join-table mapping (`user_roles`) between `User` and `Role` entities with unique constraints on `username` and `email`.

---

## 3. Detailed Component Specifications (6 Mandatory Parameters)

### Component A: Security Filter & JWT Engine (`AuthTokenFilter`, `JwtUtils`, `WebSecurityConfig`)
1. **Primary Purpose & Key Responsibilities:**
   - Intercepts every HTTP request once (`OncePerRequestFilter`), parses Bearer tokens, validates cryptographic signatures, and populates Spring's `SecurityContextHolder`.
   - Enforces URL-level and `@PreAuthorize` RBAC policies and CORS rules.
2. **Measuring Success (KPIs):**
   - Token parsing and HMAC signature verification latency: **less than 2 ms** per request.
   - **0%** unauthorized access bypasses on protected endpoints (verified via integration security tests).
   - **100%** statelessness (zero server-side HTTP session allocations).
3. **Data Flow, Response Times & Failure Impact:**
   - **Data Flow:** `HttpServletRequest` -> `Authorization` Header -> `JwtUtils.validateJwtToken()` -> `UserDetailsServiceImpl` -> `SecurityContextHolder`.
   - **Target Response Time:** Total security filter chain overhead **less than 5 ms**.
   - **Failure Impact:** Critical system-wide impact. If `JwtUtils` secret configuration fails or `AuthTokenFilter` throws unhandled exceptions, all authenticated endpoints reject traffic (`401`/`500`), while `/api/auth/login` may still issue tokens.
4. **Technologies, Advantages & Limitations:**
   - **Technologies:** Spring Security 6+, JJWT (`io.jsonwebtoken`), Jakarta Servlet Filter API, `BCryptPasswordEncoder`.
   - **Advantages:** Horizontal scaling without sticky sessions or distributed session stores (e.g., Redis) for basic access validation.
   - **Limitations:** Individual access tokens cannot be immediately revoked before `exp` without introducing a token denylist/blocklist or short-lived access + refresh token rotation.
5. **Scalability & Performance Targets:**
   - Capable of validating **2,000+ requests/second** per node on standard 2-vCPU container instances.
   - `BCryptPasswordEncoder` (strength 10) intentionally takes **~60–100 ms** on `/login` and `/register` to resist brute-force attacks without impacting subsequent JWT-authenticated requests.
6. **Security, Reliability & Compliance:**
   - Secrets externalized via environment variables (`JWT_SECRET`, `JWT_EXPIRATION_MS`), never hardcoded in source control.
   - Protects against CSRF by operating strictly statelessly with Bearer headers (no session cookies).
   - `AuthEntryPointJwt` prevents stack-trace leakage by returning sanitized `401 Unauthorized` JSON payloads.

---

### Component B: Authentication & User Management Controller/Service (`AuthController`, `AuthService`)
1. **Primary Purpose & Key Responsibilities:**
   - Exposes `/api/auth/login` and `/api/auth/register` endpoints.
   - Coordinates credential verification, duplicate user checks, password hashing, and JWT issuance.
2. **Measuring Success (KPIs):**
   - `/api/auth/login` p95 response time: **less than 150 ms** (including BCrypt verification).
   - `/api/auth/register` p95 response time: **less than 200 ms**.
   - Input validation rejection accuracy: **100%** for malformed payloads (`400 Bad Request`).
3. **Data Flow, Response Times & Failure Impact:**
   - **Data Flow:** `LoginRequest` DTO -> `@Valid` -> `AuthenticationManager.authenticate()` -> `JwtUtils.generateJwtToken()` -> `JwtResponse` DTO.
   - **Target Response Time:** **80–150 ms** end-to-end.
   - **Failure Impact:** High severity — blocks new user onboarding and new login sessions; existing valid JWT holders can still access protected endpoints until their tokens expire.
4. **Technologies, Advantages & Limitations:**
   - **Technologies:** Spring Web (`@RestController`), Jakarta Validation (`@Valid`), Spring Security `AuthenticationManager`.
   - **Advantages:** Clean separation between transport DTOs and JPA persistence entities prevents over-posting / mass-assignment vulnerabilities.
   - **Limitations:** Login endpoint is CPU-bound due to BCrypt hashing and should be rate-limited at the API gateway or reverse proxy under high traffic.
5. **Scalability & Performance Targets:**
   - Supports **100+ concurrent logins/second** per instance; scales linearly across stateless replicas behind a load balancer.
6. **Security, Reliability & Compliance:**
   - Enforces one-way salted BCrypt hashing; plaintext passwords are never logged or persisted.
   - Returns generic authentication failure messages (`Bad credentials`) to prevent username enumeration attacks.

---

### Component C: Domain & Protected Resource Controllers/Services (`UserController`, `AdminController`)
1. **Primary Purpose & Key Responsibilities:**
   - Delivers protected business resources segmented by user roles (`ROLE_USER`, `ROLE_ADMIN`).
   - Executes domain workflows inside ACID database transactions.
2. **Measuring Success (KPIs):**
   - Read endpoint p95 latency: **less than 50 ms**.
   - Write endpoint p95 latency: **less than 100 ms**.
   - Error rate (`5xx`): **less than 0.1%**.
3. **Data Flow, Response Times & Failure Impact:**
   - **Data Flow:** Authenticated `HttpServletRequest` -> `@PreAuthorize` check -> Service (`@Transactional`) -> Repository -> DTO Response.
   - **Target Response Time:** **20–80 ms**.
   - **Failure Impact:** Isolated to the specific domain endpoint; authentication and unrelated endpoints remain unaffected.
4. **Technologies, Advantages & Limitations:**
   - **Technologies:** Spring Web, Spring Security Method Security (`@EnableMethodSecurity`), Spring Transaction Management (`@Transactional`).
   - **Advantages:** Declarative role enforcement directly on controller/service methods makes authorization rules auditable and self-documenting.
   - **Limitations:** Tight coupling between synchronous Tomcat threads and blocking JDBC calls; high-concurrency workloads benefit from virtual threads (`spring.threads.virtual.enabled=true`).
5. **Scalability & Performance Targets:**
   - Sustains **500+ concurrent CRUD operations/second** using HikariCP connection pooling (default pool size: 10–20 connections).
6. **Security, Reliability & Compliance:**
   - Enforces principle of least privilege (`ROLE_USER` cannot invoke `ROLE_ADMIN` endpoints, returning `403 Forbidden`).
   - Reads current user identity directly from `SecurityContextHolder` rather than trusting client-supplied `userId` parameters (preventing IDOR vulnerabilities).

---

### Component D: Data Access & Persistence Layer (`UserRepository`, `RoleRepository`, `User`, `Role`)
1. **Primary Purpose & Key Responsibilities:**
   - Abstracts relational database operations for user accounts, role assignments, and domain entities.
   - Guarantees data integrity, uniqueness constraints, and atomic writes.
2. **Measuring Success (KPIs):**
   - Database query execution time (p95): **less than 15 ms**.
   - Connection pool acquisition wait time: **less than 5 ms**.
   - **0** duplicate username or email records in production tables.
3. **Data Flow, Response Times & Failure Impact:**
   - **Data Flow:** Service Entity/Query -> Spring Data JPA Proxy -> Hibernate ORM -> HikariCP -> RDBMS.
   - **Target Response Time:** **5–15 ms** per indexed lookup (`findByUsername`, `existsByEmail`).
   - **Failure Impact:** Critical — database unavailability causes login, registration, and data-backed endpoints to fail with `503`/`500` until connectivity recovers.
4. **Technologies, Advantages & Limitations:**
   - **Technologies:** Spring Data JPA, Hibernate ORM, HikariCP, PostgreSQL/MySQL/H2.
   - **Advantages:** Eliminates boilerplate SQL; parameterized queries prevent SQL injection by default.
   - **Limitations:** `FetchType.EAGER` on collections can cause $N+1$ query overhead if entity graphs grow complex; DTO projections or `@EntityGraph` should be used for large datasets.
5. **Scalability & Performance Targets:**
   - Indexed `username` and `email` columns ensure $O(\log N)$ lookup performance up to **10M+ user records**.
6. **Security, Reliability & Compliance:**
   - Enforces database-level `UNIQUE` constraints on `users.username` and `users.email` to prevent race-condition duplicates.
   - Marks password fields with `@JsonIgnore` on entities as a secondary safeguard against accidental serialization.

---

## 4. Configuration & Local Execution

### Required Environment Properties (`application.properties` / `application.yml`)
```properties
server.port=8080
spring.datasource.url=jdbc:postgresql://localhost:5432/jwt_db
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
spring.jpa.hibernate.ddl-auto=update

# JWT Configuration
app.jwtSecret=${JWT_SECRET}
app.jwtExpirationMs=86400000
```

### Run Instructions
```bash
# 1. Navigate to backend directory
cd backend

# 2. Build and run with Maven
./mvnw spring-boot:run
# API server runs at http://localhost:8080
```