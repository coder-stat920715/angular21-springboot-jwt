# Angular 21 + Spring Boot JWT Authentication & Employee Management

A full-stack reference application demonstrating an Angular 21 single-page application (SPA) integrated with a Spring Boot 3.5 / Java 21 REST backend. The application authenticates users with Spring Security and signed JWT access tokens, then uses the token to access a protected employee endpoint.

> **Architecture accuracy note**
>
> This repository is a **modular full-stack application with a single Spring Boot backend**, not a set of independently deployed microservices. The terms *authentication component*, *employee component*, and *security component* below describe logical responsibilities inside the backend. They are not separate deployable services, databases, or network processes. This distinction is important when presenting the project in an architecture interview.
>
> The repository's documented API surface is `POST /api/auth/login` and `GET /api/employees`. The KPI values in this README are suggested operational targets, not measured production SLAs. Confirm the implementation against source code before treating any proposed extension as an existing feature.

---

## Table of contents

1. [Project overview](#1-project-overview)
2. [Capabilities and technology stack](#2-capabilities-and-technology-stack)
3. [Architecture at a glance](#3-architecture-at-a-glance)
4. [C4 model — the four levels of abstraction](#4-c4-model--the-four-levels-of-abstraction)
5. [End-to-end workflow](#5-end-to-end-workflow)
6. [Angular application startup and frontend responsibilities](#6-angular-application-startup-and-frontend-responsibilities)
7. [Backend architecture and request processing](#7-backend-architecture-and-request-processing)
8. [REST API catalogue — Angular to Spring Boot](#8-rest-api-catalogue--angular-to-spring-boot)
9. [Component design using the six required dimensions](#9-component-design-using-the-six-required-dimensions)
10. [Design patterns and architectural patterns](#10-design-patterns-and-architectural-patterns)
11. [Security design and production considerations](#11-security-design-and-production-considerations)
12. [Reliability, observability and performance](#12-reliability-observability-and-performance)
13. [Build and run locally](#13-build-and-run-locally)
14. [Testing and troubleshooting](#14-testing-and-troubleshooting)
15. [Known scope and future microservices evolution](#15-known-scope-and-future-microservices-evolution)
16. [How to explain this project in an interview](#16-how-to-explain-this-project-in-an-interview)

---

## 1. Project overview

The application demonstrates a typical browser-to-backend security flow:

- An Angular 21 SPA displays the login and employee experience.
- The user submits credentials to the Spring Boot authentication endpoint.
- Spring Security delegates credential verification through its authentication infrastructure.
- On successful authentication, the backend returns a signed JWT in the `accessToken` response property.
- Angular stores the access token for this learning demo.
- An Angular functional HTTP interceptor attaches the token as `Authorization: Bearer <JWT>` to protected API calls.
- A Spring Security Resource Server validates the bearer token before the request reaches a protected controller.
- The employee API returns employee records to the Angular UI.

The project is useful for learning the responsibilities and interaction points between a modern Angular SPA and a secured Java REST API.

### Goals

1. Demonstrate stateless, token-based authentication.
2. Separate UI rendering, API communication, authentication state and backend business responsibilities.
3. Protect employee data behind Spring Security.
4. Centralize outgoing token attachment in an HTTP interceptor.
5. Protect client-side navigation with a route guard.
6. Provide a reproducible local development setup.

### What this project is — and is not

| Area | Current project description |
|---|---|
| Application style | Full-stack SPA + REST backend |
| Backend deployment unit | One Spring Boot application |
| Frontend | Angular 21 standalone application |
| Authentication | JWT bearer-token authentication |
| JWT signing algorithm | HS256 |
| Employee API | Protected REST endpoint |
| Database | No production database architecture is documented in the repository README; do not claim persistent database storage unless verified in source |
| Microservices | Logical separation of responsibilities, but no independently deployed microservices are documented |
| API gateway / service discovery | Not documented as implemented |
| Distributed messaging | Not documented as implemented |

---

## 2. Capabilities and technology stack

| Layer | Technology | Responsibility |
|---|---|---|
| Browser UI | Angular 21 | Login and employee screens |
| Language | TypeScript | Frontend type safety and application logic |
| Reactive HTTP | Angular `HttpClient` + RxJS | Asynchronous REST calls |
| Navigation | Angular Router | SPA route handling |
| Route protection | Functional route guard | Prevents unauthenticated navigation to protected views |
| Request security | Functional HTTP interceptor | Adds the bearer token to outgoing API requests |
| Backend framework | Spring Boot 3.5 | REST application and dependency configuration |
| Backend language | Java 21 | Authentication and employee API implementation |
| Security | Spring Security | Authentication and authorization enforcement |
| Token protocol | JWT / JWS with HS256 | Signed bearer access token |
| Token validation | Spring Security OAuth2 Resource Server | Validates bearer token before controller execution |
| Password handling | BCrypt in the demo user configuration | Password hash comparison rather than plain-text password comparison |
| Build | Maven | Backend dependency management and build |
| Frontend package manager | npm | Frontend dependency installation and scripts |

---

## 3. Architecture at a glance

### 3.1 Logical architecture

```mermaid
flowchart TB
    U["User / Browser"]
    SPA["Angular 21 SPA<br/>Login + Employee UI"]
    ROUTER["Angular Router + Route Guard"]
    AUTHUI["Authentication Service"]
    HTTP["Angular HttpClient"]
    INTERCEPTOR["JWT HTTP Interceptor"]
    API["Spring Boot REST API :8080"]
    SECURITY["Spring Security Filter Chain"]
    AUTH["Authentication Endpoint / AuthenticationManager"]
    JWT["JWT Issuer / JWT Decoder"]
    EMP["Employee Controller + Employee Logic"]
    DATA["Demo employee data source"]

    U --> SPA
    SPA --> ROUTER
    ROUTER --> AUTHUI
    AUTHUI --> HTTP
    HTTP --> INTERCEPTOR
    INTERCEPTOR -->|"HTTP + Bearer token"| API
    API --> SECURITY
    SECURITY --> AUTH
    AUTH --> JWT
    SECURITY --> EMP
    EMP --> DATA
```

The diagram is logical. The authentication, token and employee responsibilities are parts of the same Spring Boot deployment in this repository.

### 3.2 Runtime boundaries

- **Browser boundary:** Angular runs in the user's browser. It is responsible for presentation, client-side navigation and attaching the access token to API requests.
- **Network boundary:** HTTP connects the browser to the backend. CORS controls which browser origins may call the API.
- **Backend trust boundary:** Spring Security validates the bearer token. A frontend route guard is not a security boundary; a caller can invoke the API directly.
- **Application boundary:** Controllers expose HTTP contracts and delegate to backend logic.
- **Configuration boundary:** The signing secret is supplied through `JWT_SECRET`, not committed as application source.

---

## 4. C4 model — the four levels of abstraction

C4 means **Context, Containers, Components and Code**. It is a way to describe the same system at progressively more detailed levels.

### 4.1 Level 1 — System Context

**Question answered:** Who uses the system, and what external systems does it interact with?

```mermaid
flowchart LR
    PERSON["Employee / Administrator<br/>Person"]
    SYSTEM["Employee Management Demo<br/>Angular SPA + Spring Boot API"]
    BROWSER["Web Browser"]
    ENV["Runtime configuration<br/>JWT_SECRET"]

    PERSON -->|"Signs in and views employees"| BROWSER
    BROWSER -->|"Uses the application"| SYSTEM
    ENV -.->|"Supplies signing secret"| SYSTEM
```

**Context description**

- The user interacts with the application through a web browser.
- The Angular SPA communicates with the Spring Boot backend using REST/JSON.
- The backend authenticates credentials and issues a signed JWT.
- The browser sends that token on subsequent protected API calls.
- The backend uses a configured secret to sign and validate HS256 tokens.

There is no separately documented third-party identity provider, external employee system, or database in the repository's published overview.

### 4.2 Level 2 — Container

**Question answered:** What are the major executable applications or deployable units?

```mermaid
flowchart LR
    B["Browser"]
    FE["Frontend container<br/>Angular 21 SPA<br/>Development URL :4200"]
    BE["Backend container<br/>Spring Boot 3.5 / Java 21<br/>REST API :8080"]
    CFG["Environment<br/>JWT_SECRET"]

    B --> FE
    FE -->|"HTTP / JSON<br/>Authorization: Bearer JWT"| BE
    CFG -.-> BE
```

In C4 terminology, a *container* is an application or data store boundary, not necessarily a Docker container.

| Container | Technology | Responsibility | Interface |
|---|---|---|---|
| Angular SPA | Angular 21 / TypeScript | Screens, routing, client-side auth state, HTTP requests | Browser UI |
| Spring Boot API | Java 21 / Spring Boot 3.5 | Login, token issuance/validation, employee REST API | HTTP REST on port 8080 |
| Browser | Chrome or another modern browser | Executes SPA and stores demo access token | UI + HTTP |

### 4.3 Level 3 — Component

**Question answered:** What logical components live inside each container?

**Angular components**

- Application bootstrap and global providers.
- Router and route definitions.
- Login view and authentication service.
- Functional authentication guard.
- Functional JWT HTTP interceptor.
- Employee view and employee API service.
- TypeScript request/response models, where defined.

**Spring Boot components**

- Application bootstrap and configuration.
- Security filter chain and CORS policy.
- Login controller / authentication entry point.
- Authentication manager and configured authentication provider.
- JWT creation service / encoder.
- JWT decoder and Resource Server bearer-token processing.
- Employee controller and employee retrieval logic.

> Exact Java and TypeScript class names should be taken from the checked-out source tree. This documentation uses responsibility names where the published repository overview does not expose the full source listing.

### 4.4 Level 4 — Code

**Question answered:** How is a specific component implemented?

Representative code-level responsibilities:

| Code concern | Implementation concept |
|---|---|
| Angular bootstrap | `bootstrapApplication(...)` loads the root standalone component and providers |
| HTTP setup | `provideHttpClient(withInterceptors([...]))` registers the functional interceptor |
| Token storage | Login response `accessToken` is saved for subsequent requests in this demo |
| Request cloning | Interceptor clones the immutable `HttpRequest` and adds the Authorization header |
| Route protection | Guard checks authentication state before allowing a protected route |
| Login authentication | Spring `AuthenticationManager` delegates to an authentication provider |
| Password check | BCrypt password encoder verifies the submitted password against the configured hash |
| JWT signing | Backend signs a token using HS256 and the configured secret |
| Bearer validation | Resource Server extracts and validates the token before the protected controller is invoked |
| Authorization | Security filter-chain rules determine whether a request is public or authenticated |

---

## 5. End-to-end workflow

### 5.1 Application startup

1. The browser loads `index.html`.
2. Angular's generated JavaScript bundles are loaded.
3. Angular bootstraps the root standalone component.
4. The application configuration registers providers such as the router and `HttpClient`.
5. The functional JWT interceptor is registered with `HttpClient`.
6. Angular evaluates the initial route and renders the corresponding page.
7. The backend starts independently on port `8080`, builds the Spring application context and configures the security filter chain.

### 5.2 Login workflow

```mermaid
sequenceDiagram
    actor User
    participant UI as Angular Login Component
    participant Auth as Angular Auth Service
    participant HTTP as HttpClient + JWT Interceptor
    participant API as Spring Boot
    participant AM as AuthenticationManager
    participant JWT as JWT Service

    User->>UI: Enter username and password
    UI->>Auth: login(credentials)
    Auth->>HTTP: POST /api/auth/login
    Note over HTTP: Login is public; no bearer token is required
    HTTP->>API: JSON credentials
    API->>AM: Authenticate credentials
    AM-->>API: Authentication result
    API->>JWT: Generate signed access token
    JWT-->>API: JWT
    API-->>HTTP: 200 + accessToken
    HTTP-->>Auth: Login response
    Auth->>Auth: Store accessToken
    Auth-->>UI: Login success
    UI->>User: Navigate to employee view
```

**Key points**

- Login is a public endpoint; a user cannot be expected to have a token before signing in.
- The backend validates credentials. Angular does not authenticate the password itself.
- The access token is signed by the backend. The frontend should treat it as an opaque credential.
- The response property documented by this project is `accessToken`.

### 5.3 Protected employee retrieval workflow

```mermaid
sequenceDiagram
    actor User
    participant UI as Angular Employee Component
    participant Service as Employee Service
    participant Interceptor as JWT Interceptor
    participant API as Spring Boot API
    participant Security as Spring Security Resource Server
    participant Controller as Employee Controller

    User->>UI: Open employee page
    UI->>Service: getEmployees()
    Service->>Interceptor: HttpClient GET
    Interceptor->>Interceptor: Read stored access token
    Interceptor->>Interceptor: Clone request and add Bearer header
    Interceptor->>API: GET /api/employees + Authorization
    API->>Security: Authenticate bearer token
    Security->>Security: Verify signature and token validity
    alt Token valid
        Security->>Controller: Continue authenticated request
        Controller-->>API: Employee list
        API-->>UI: 200 OK + JSON array
        UI->>User: Render employee list
    else Token missing or invalid
        Security-->>UI: 401 Unauthorized
        UI->>User: Show sign-in / session-expired state
    end
```

### 5.4 Logout workflow

The frontend demo can remove its locally stored access token when the user logs out. With a stateless access-token design, deleting the token in the browser does **not** cryptographically revoke a copy already stolen by an attacker. A production system needs an explicit revocation strategy, short token lifetime, refresh-token rotation, or an identity provider.

### 5.5 Failure scenarios

| Scenario | Expected behaviour |
|---|---|
| Wrong username/password | Login rejected; show a generic authentication error |
| Login response has no `accessToken` | Do not navigate to the protected screen; report login response problem |
| Token not stored | Interceptor cannot attach it; protected API should return 401 |
| Token expired or signature invalid | Resource Server rejects request; normally 401 |
| Authenticated user lacks required authority | 403 Forbidden |
| Backend unavailable | HTTP/network error; stop loading and show retry state |
| CORS rejects browser request | Browser reports a CORS/network error; inspect preflight and backend CORS config |
| Employee endpoint returns empty array | Render an empty state, not an infinite spinner |

---

## 6. Angular application startup and frontend responsibilities

### 6.1 Standalone Angular architecture

This project uses Angular 21 standalone APIs. In a standalone application, **feature components do not need to be declared in traditional `NgModule` classes**. The application is bootstrapped using `bootstrapApplication`, and global providers are registered through the application configuration.

This is an important interview point: describe the logical application areas as *features/components/services/providers*, not as traditional Angular NgModules unless the source actually contains `@NgModule`.

### 6.2 Initial startup sequence

```mermaid
flowchart TD
    A["index.html"] --> B["Load main.ts"]
    B --> C["bootstrapApplication(AppComponent, appConfig)"]
    C --> D["Register providers"]
    D --> E["Router + HttpClient + functional interceptors"]
    E --> F["Render root AppComponent"]
    F --> G["Resolve current route"]
    G --> H{"Protected route?"}
    H -->|"No"| I["Render public login page"]
    H -->|"Yes"| J["Execute auth guard"]
    J --> K{"Authenticated?"}
    K -->|"Yes"| L["Render protected employee page"]
    K -->|"No"| I
```

### 6.3 Frontend logical modules / feature areas

| Logical area | Main responsibility | When it runs | Backend interaction |
|---|---|---|---|
| Bootstrap / app configuration | Starts Angular and registers global providers | Once during application startup | None directly |
| Root application component | Hosts the application shell and router outlet | Every SPA session | None directly |
| Router / route configuration | Maps URL paths to views | On initial load and navigation | None directly |
| Login feature | Captures credentials and displays login outcome | When user visits login | `POST /api/auth/login` |
| Authentication service | Encapsulates login, token storage, token lookup and logout behaviour | On login and auth-state checks | Login endpoint |
| Authentication guard | Controls client-side navigation | Before protected route activation | Usually no call by itself; may inspect local token state |
| HTTP interceptor | Adds bearer token to eligible outgoing requests | For each configured `HttpClient` request | Adds header; does not itself define an endpoint |
| Employee feature/component | Loads and displays employee data | After successful navigation | `GET /api/employees` |
| Employee API service | Encapsulates employee HTTP URL and response type | When employee view requests data | `GET /api/employees` |
| Shared models | Defines compile-time TypeScript contracts | During compilation/runtime use | No network call |

The table describes responsibilities, not a claim that the repository uses a particular folder naming convention.

### 6.4 What happens inside the interceptor?

1. `HttpClient` creates an immutable `HttpRequest`.
2. Angular invokes the registered functional interceptor.
3. The interceptor reads the token from the configured token store.
4. If a token exists, the interceptor creates a cloned request with `Authorization: Bearer <token>`.
5. The interceptor passes the cloned request to the next handler.
6. The backend validates the token.
7. The response returns through the observable chain to the calling component.

The interceptor should avoid adding a bearer token to unrelated third-party origins. A production implementation should check that the request URL belongs to the trusted backend API origin.

### 6.5 Guard versus interceptor

| Route guard | HTTP interceptor |
|---|---|
| Runs during route navigation | Runs during HTTP request processing |
| Controls whether a route can activate | Modifies or observes HTTP requests/responses |
| Checks client-side authentication state | Adds bearer token to API calls |
| Improves navigation experience | Centralizes cross-cutting HTTP behaviour |
| Does not secure backend endpoints | Does not replace backend authorization |

**Security rule:** A malicious client can bypass Angular entirely and call the backend directly. Spring Security must enforce authentication and authorization on every protected server endpoint.

---

## 7. Backend architecture and request processing

### 7.1 Backend logical layers

```mermaid
flowchart TB
    CLIENT["Angular / HTTP Client"]
    FILTER["Spring Security Filter Chain"]
    AUTHN["Authentication / Bearer Token Processing"]
    AUTHZ["Authorization Rules"]
    CTRL["REST Controller"]
    SERVICE["Application / Business Logic"]
    SOURCE["Employee Data Source"]

    CLIENT --> FILTER
    FILTER --> AUTHN
    AUTHN --> AUTHZ
    AUTHZ --> CTRL
    CTRL --> SERVICE
    SERVICE --> SOURCE
```

### 7.2 Authentication request

- The login endpoint accepts the username and password.
- Spring Security's `AuthenticationManager` coordinates authentication.
- The configured authentication provider loads/validates the user credentials.
- BCrypt is used for password verification in the demo setup.
- On success, the application issues a signed access token.
- The API returns the token as `accessToken`.

### 7.3 Protected request

- The browser sends `Authorization: Bearer <token>`.
- Spring Security's Resource Server bearer-token support extracts the token.
- The JWT decoder validates the token signature and its configured validity checks.
- If valid, Spring Security establishes an authenticated security context.
- Authorization rules are evaluated.
- Only then does the request reach the protected employee controller.

### 7.4 Statelessness

The backend does not need to maintain a traditional HTTP session for each authenticated browser. Each protected request carries its bearer token and is independently authenticated. This supports horizontal scaling more easily, provided all validating instances use compatible verification configuration and token policy.

With HS256, every verifier that possesses the shared secret can also sign tokens. For a distributed microservices environment, asymmetric signing (for example RS256 or ES256) is often preferable: the identity service keeps the private signing key while resource services validate with public keys.

---

## 8. REST API catalogue — Angular to Spring Boot

The repository's published documentation confirms these two application endpoints. Do not infer additional endpoints from the presence of a frontend screen.

### 8.1 Endpoint summary

| Method | Endpoint | Authentication | Angular use case | Expected success |
|---|---|---|---|---|
| `POST` | `/api/auth/login` | Public | User submits login form | `200 OK` with `accessToken` |
| `GET` | `/api/employees` | Bearer JWT required | Employee screen loads records | `200 OK` with employee JSON array |

### 8.2 Login API

**Request**

```http
POST http://localhost:8080/api/auth/login
Content-Type: application/json
```

```json
{
  "username": "admin",
  "password": "admin123"
}
```

**Response shape**

```json
{
  "accessToken": "<signed-jwt>"
}
```

The response may include additional metadata depending on the controller implementation. The documented token field is `accessToken`.

**Angular use case**

- User opens the login screen.
- User enters credentials and submits the form.
- The authentication service invokes the login endpoint.
- On success, the service stores `accessToken` and the application navigates to the protected employee screen.
- On failure, the UI should display a safe error message and remain on the login page.

### 8.3 Employee API

**Request**

```http
GET http://localhost:8080/api/employees
Authorization: Bearer <accessToken>
```

**Example response**

```json
[
  {
    "id": 1,
    "name": "Rahul",
    "email": "rahul@example.com",
    "department": "IT"
  },
  {
    "id": 2,
    "name": "Amit",
    "email": "amit@example.com",
    "department": "Finance"
  },
  {
    "id": 3,
    "name": "Priya",
    "email": "priya@example.com",
    "department": "HR"
  }
]
```

**Angular use case**

- The employee view is activated after login.
- The employee service calls `GET /api/employees`.
- The interceptor attaches the bearer token.
- Spring Security validates the token.
- The API returns the employee array.
- Angular renders the records and exits its loading state.

### 8.4 Security responses

| Status | Meaning | Frontend handling |
|---|---|---|
| `200` | Request succeeded | Render returned data |
| `400` | Invalid request payload | Show validation feedback |
| `401` | Missing, malformed, expired or invalid authentication | Clear invalid local auth state and request sign-in |
| `403` | Authenticated identity is not authorized | Show access-denied state |
| `404` | Route/resource not found | Show not-found or configuration error |
| `5xx` | Backend failure | Show generic error and allow retry |

`OPTIONS` may also be sent by the browser as a CORS preflight request. It is a browser protocol request, not an application business endpoint.

---

## 9. Component design using the six required dimensions

The six dimensions below are applied to each logical component. KPI and latency values are **recommended starting targets** for a small demo, not measured values or guarantees.

### 9.1 Angular SPA / application shell

**1. Primary Purpose & Key Responsibilities**

- Bootstraps the Angular application.
- Hosts the root view and router outlet.
- Registers application-wide providers.
- Owns the high-level navigation experience.

**2. Measuring Success (KPIs)**

- Initial application load time.
- Largest Contentful Paint (LCP).
- JavaScript bundle size.
- Frontend runtime error rate.
- Route navigation success rate.

Suggested targets: LCP below 2.5 seconds on a representative production device/network; no uncaught runtime errors in normal user journeys.

**3. Data Flow, Response Times & Failure Impact**

- Loads static application assets from the web server.
- Activates the configured route.
- Delegates API work to feature services.
- A bootstrap or bundle failure prevents the whole SPA from starting.
- The shell should not wait synchronously for employee data.

**4. Technologies, Advantages & Limitations**

- Angular 21 standalone APIs, TypeScript, Angular Router.
- Advantages: component composition, dependency injection, typed code and mature routing.
- Limitations: browser execution is untrusted; client-side checks cannot enforce data access.

**5. Scalability & Performance Targets**

- Lazy-load large feature areas as the application grows.
- Keep the initial bundle small.
- Use OnPush/change-detection-friendly patterns and track list items by stable IDs.
- Avoid unnecessary global state and duplicate API calls.

**6. Security, Reliability & Compliance**

- Do not put secrets in frontend environment files or bundles.
- Apply a restrictive Content Security Policy where feasible.
- Avoid rendering untrusted HTML.
- Keep authorization enforcement on the backend.
- Ensure error messages do not reveal internal stack traces.

### 9.2 Login feature + Authentication Service

**1. Primary Purpose & Key Responsibilities**

- Capture and validate login form input.
- Call `POST /api/auth/login`.
- Read `accessToken` from the response.
- Store the demo access token and expose authentication state.
- Support client-side logout by removing the stored token.

**2. Measuring Success (KPIs)**

- Login success/failure rate.
- Login API latency.
- Authentication-related frontend error rate.
- Invalid token storage incidents.
- Successful navigation after login.

Suggested target: login API p95 below 500 ms in a local or lightly loaded environment, excluding network variance.

**3. Data Flow, Response Times & Failure Impact**

- Credentials flow from form → auth service → HttpClient → backend.
- Token flows from backend response → auth service → token store.
- Login failure must not create authenticated client state.
- If token persistence fails, the next protected API call will fail with 401.

**4. Technologies, Advantages & Limitations**

- Angular forms, HttpClient, RxJS, TypeScript.
- Advantages: encapsulates auth HTTP logic and keeps components thin.
- Limitations: browser storage is accessible to JavaScript; local token presence does not prove server-side validity.

**5. Scalability & Performance Targets**

- Avoid duplicate login submissions.
- Disable the submit action while a request is in flight.
- Keep auth state centralized rather than duplicating token logic in components.
- Use short-lived access tokens and a refresh strategy in a production design.

**6. Security, Reliability & Compliance**

- Use HTTPS outside localhost.
- Never log passwords or complete JWTs.
- Show generic authentication failure messages.
- Do not persist passwords.
- Consider a Backend-for-Frontend (BFF) with Secure, HttpOnly, SameSite cookies for browser applications where appropriate.
- Apply account lockout/rate limiting and audit controls in a real identity system.

### 9.3 Angular HTTP Interceptor

**1. Primary Purpose & Key Responsibilities**

- Intercepts outgoing Angular HttpClient requests.
- Reads the access token from the configured token store.
- Clones eligible requests and adds `Authorization: Bearer <token>`.
- Provides one consistent place for cross-cutting HTTP behaviour.

**2. Measuring Success (KPIs)**

- Percentage of protected API requests carrying the expected authorization header.
- 401 rate caused by missing tokens.
- Interceptor execution errors.
- Accidental token forwarding to non-API origins (target: zero).

**3. Data Flow, Response Times & Failure Impact**

- Runs in the request pipeline before the network call.
- Adds only a small in-memory header-processing cost.
- A missing token or incorrect storage key causes protected calls to be unauthenticated.
- An interceptor exception can break every HTTP request using that HttpClient chain.

**4. Technologies, Advantages & Limitations**

- Angular functional interceptor and immutable `HttpRequest` cloning.
- Advantages: centralizes token attachment and avoids repeating header code in every service.
- Limitations: it cannot make a token valid, grant permissions, or secure endpoints by itself.

**5. Scalability & Performance Targets**

- Keep interceptor logic O(1) per request.
- Do not perform a network call for every request just to read a token.
- Attach the token only to the trusted backend origin.
- Keep the chain short and deterministic.

**6. Security, Reliability & Compliance**

- Never attach bearer tokens to arbitrary external URLs.
- Do not log token values.
- Handle missing token safely.
- Use a carefully designed 401 response policy to avoid redirect loops.
- Avoid implementing refresh-token concurrency without single-flight handling.

### 9.4 Angular Route Guard

**1. Primary Purpose & Key Responsibilities**

- Checks client-side authentication state before activating protected routes.
- Redirects unauthenticated users to the login route.
- Improves navigation and user experience.

**2. Measuring Success (KPIs)**

- Correct redirect rate for unauthenticated navigation.
- Protected route activation correctness.
- Guard execution error rate.
- No unauthorized UI route activation in normal flows.

**3. Data Flow, Response Times & Failure Impact**

- Router invokes the guard before activating a route.
- Guard checks the auth service/token state.
- A false positive can expose a screen in the browser, but backend data must still remain protected.
- A false negative can block a valid user from reaching the screen.

**4. Technologies, Advantages & Limitations**

- Angular Router functional guards and dependency injection.
- Advantages: centralized navigation policy.
- Limitations: client-side logic is modifiable and is never a substitute for backend authorization.

**5. Scalability & Performance Targets**

- Keep guard checks local and fast.
- Avoid repeated API calls during every navigation unless the product requires server-side session validation.
- Use role/permission claims only as UI hints; enforce permissions on the server.

**6. Security, Reliability & Compliance**

- Backend endpoints must independently enforce authentication and authorization.
- Avoid storing sensitive authorization decisions only in browser state.
- Do not trust a manually edited localStorage value.

### 9.5 Spring Boot Authentication / JWT Issuer

**1. Primary Purpose & Key Responsibilities**

- Receives login credentials through the public login endpoint.
- Delegates credential verification to Spring Security authentication infrastructure.
- Uses the configured password encoder for password verification.
- Issues a signed JWT on successful authentication.
- Returns the token in the `accessToken` response field.

**2. Measuring Success (KPIs)**

- Login success and rejection counts.
- Login p50/p95/p99 latency.
- Authentication provider failure rate.
- JWT issuance failure rate.
- Password verification duration.

Suggested target: p95 login processing below 500 ms under a small demo load; establish real targets through load testing.

**3. Data Flow, Response Times & Failure Impact**

- Receives username/password JSON.
- AuthenticationManager delegates to the configured provider and user lookup mechanism.
- On success, JWT signing occurs and the response is returned.
- Authentication infrastructure outage prevents new users from logging in.
- Existing unexpired tokens may remain usable if validation is stateless and the backend is otherwise healthy.

**4. Technologies, Advantages & Limitations**

- Spring Boot, Spring Security AuthenticationManager/provider, BCrypt, JWT encoder/signing.
- Advantages: established security framework and stateless access-token model.
- Limitations: HS256 shared-secret distribution becomes a concern when multiple independent services validate tokens.

**5. Scalability & Performance Targets**

- Keep login processing stateless where possible.
- Scale backend instances horizontally when configuration and signing material are consistent.
- Rate-limit login attempts.
- Avoid expensive external calls in the critical login path.
- Monitor BCrypt cost and capacity-plan authentication throughput.

**6. Security, Reliability & Compliance**

- Use a strong randomly generated secret (at least 32 decoded bytes for HS256).
- Store secrets in a secret manager/environment configuration, never source control.
- Use HTTPS.
- Never log passwords or token contents.
- Use generic login errors to reduce account enumeration.
- Add MFA, lockout, audit events, refresh-token rotation and revocation controls for production.
- Do not put sensitive personal or financial data in JWT claims.

### 9.6 Spring Security Resource Server / Authorization

**1. Primary Purpose & Key Responsibilities**

- Extracts bearer tokens from incoming requests.
- Validates token signature and validity.
- Creates the authenticated security context.
- Applies URL-level authentication/authorization rules.
- Rejects unauthenticated access to protected APIs.

**2. Measuring Success (KPIs)**

- Valid/invalid token counts.
- 401 and 403 rates.
- JWT decoder validation latency.
- Authentication filter exceptions.
- Unauthorized access attempts.

**3. Data Flow, Response Times & Failure Impact**

- Request enters the Spring Security filter chain.
- Bearer token is extracted and decoded.
- Signature and configured claims are validated.
- Security context is populated for valid authentication.
- Invalid or missing credentials stop access to protected controller methods.
- A broken security configuration can either block legitimate users or expose protected routes.

**4. Technologies, Advantages & Limitations**

- Spring Security filter chain and OAuth2 Resource Server JWT support.
- Advantages: standardized bearer-token handling and consistent security enforcement before controller logic.
- Limitations: JWT validation alone does not provide immediate revocation unless additional state or short token lifetimes are used.

**5. Scalability & Performance Targets**

- JWT validation should be local and fast for HS256.
- Keep security configuration consistent across instances.
- For asymmetric JWT validation, cache and refresh trusted public keys safely.
- Monitor decoder and filter-chain latency.

**6. Security, Reliability & Compliance**

- Deny by default for protected APIs.
- Separate authentication (who are you?) from authorization (what can you do?).
- Return 401 for missing/invalid authentication and 403 for insufficient permission.
- Protect secrets and signing keys.
- Use least privilege and audit security-sensitive actions.
- Avoid treating Angular route guards as access controls.

### 9.7 Employee REST API / Employee logic

**1. Primary Purpose & Key Responsibilities**

- Exposes employee information through `GET /api/employees`.
- Applies backend access rules before returning data.
- Returns a JSON collection for the Angular employee view.

**2. Measuring Success (KPIs)**

- API request volume.
- HTTP 2xx/4xx/5xx rate.
- p50/p95/p99 response latency.
- Employee list size and serialization time.
- Error rate and data correctness.

Suggested target: p95 below 300 ms for a small in-memory/demo dataset; production targets must account for persistence, data volume and network latency.

**3. Data Flow, Response Times & Failure Impact**

- Angular employee service calls the endpoint.
- Interceptor adds the bearer token.
- Spring Security validates it.
- Controller retrieves employee data and returns JSON.
- If the endpoint fails, the employee screen cannot populate; the UI must stop its loading indicator and show an error state.

**4. Technologies, Advantages & Limitations**

- Spring MVC REST controller, Java DTO/model types and JSON serialization.
- Advantages: clear HTTP contract and decoupled browser/backend deployment.
- Limitations: a simple list endpoint is not sufficient for large datasets; production systems need pagination, filtering, sorting and persistence.

**5. Scalability & Performance Targets**

- Add pagination (`page`, `size`) and server-side filtering for large data.
- Avoid returning unbounded collections.
- Add caching only when data freshness requirements allow it.
- Load-test concurrent requests and serialization cost.
- Use database indexes if a persistent database is introduced.

**6. Security, Reliability & Compliance**

- Require authentication for employee data.
- Add role/tenant/object-level authorization if data access differs by user.
- Return only fields needed by the UI.
- Validate query parameters.
- Avoid exposing stack traces or internal identifiers.
- Apply privacy, retention and audit requirements appropriate to employee data.

### 9.8 Configuration and secret management

**1. Primary Purpose & Key Responsibilities**

- Supplies runtime configuration such as the JWT signing secret.
- Keeps environment-specific values outside source code.
- Allows local, test and production environments to use separate values.

**2. Measuring Success (KPIs)**

- Secret exposure incidents (target: zero).
- Configuration startup failure rate.
- Secret rotation success.
- Deployment configuration drift.

**3. Data Flow, Response Times & Failure Impact**

- Environment variable is read during Spring application startup.
- The Base64 value is decoded to key bytes.
- An absent or undersized key prevents secure JWT configuration and should fail fast.
- Incorrect key rotation can invalidate tokens signed with the previous key.

**4. Technologies, Advantages & Limitations**

- Spring externalized configuration and environment variables.
- Advantages: environment separation and no hard-coded production secret.
- Limitations: environment variables alone are not a complete enterprise secret-management lifecycle.

**5. Scalability & Performance Targets**

- Load configuration at startup rather than on every request.
- Coordinate key rotation across all validating instances.
- Keep environment configuration reproducible and version-controlled without storing secret values.

**6. Security, Reliability & Compliance**

- Use a cryptographically secure random 256-bit or stronger secret for HS256.
- Keep `.env` files and secrets out of Git.
- Restrict secret access by least privilege.
- Rotate exposed secrets immediately.
- Use a managed secret store in production.

---

## 10. Design patterns and architectural patterns

### 10.1 Patterns demonstrated by the project

| Pattern | Where it appears | Why it is useful |
|---|---|---|
| Layered architecture | Controller, security/authentication logic and employee logic | Separates HTTP concerns from application responsibilities |
| Dependency Injection / IoC | Angular providers and Spring-managed beans | Reduces tight coupling and makes components easier to test |
| Interceptor pattern | Angular functional HTTP interceptor | Adds cross-cutting request behaviour without duplicating code in every service |
| Guard pattern | Angular route guard | Centralizes client-side route activation checks |
| Chain of Responsibility | Spring Security filter chain | Each security filter performs a concern and passes processing onward |
| Strategy / provider selection | Spring Security authentication provider configuration | Authentication is delegated to a configured provider implementation |
| DTO / API contract pattern | JSON request and response payloads | Separates wire contracts from internal implementation |
| Stateless token authentication | JWT bearer-token flow | Avoids a server-side session for each authenticated browser |

### 10.2 Patterns not to claim as implemented without additional source evidence

The repository's published README does not establish implementation of the following:

- API Gateway pattern.
- Service discovery / Eureka.
- Centralized Config Server.
- Circuit Breaker / Resilience4j.
- Saga orchestration or choreography.
- Transactional Outbox.
- CQRS or Event Sourcing.
- Database-per-service.
- Kafka/RabbitMQ event-driven integration.
- Distributed tracing.
- Kubernetes-based service orchestration.

### 10.3 Microservice patterns to consider in a future evolution

If the application grows into independently deployable services, consider:

| Pattern | Purpose | Example application |
|---|---|---|
| API Gateway | Single client entry point, routing, throttling and cross-cutting policies | Route `/auth/**` to Identity and `/employees/**` to Employee service |
| Database per service | Independent data ownership | Identity owns identity data; Employee owns employee data |
| Circuit Breaker | Stop repeated calls to an unhealthy dependency | Protect Employee API when a downstream service is unavailable |
| Retry with backoff | Recover from transient failures | Retry safe idempotent reads with bounded exponential backoff |
| Bulkhead | Isolate resource pools | Prevent a slow downstream integration from exhausting all request threads |
| Saga | Coordinate a business transaction across services | Multi-step employee onboarding involving identity and employee records |
| Transactional Outbox | Reliably publish events after local DB commit | Publish `EmployeeCreated` without a dual-write gap |
| CQRS | Separate read and write models where justified | Optimized employee search/read projection |
| Observability correlation | Follow a request across services | Propagate trace and correlation IDs |
| Centralized configuration and secrets | Consistent configuration and controlled secret rotation | Externalized config plus secret manager |

These are design recommendations, not features currently evidenced by this repository.

---

## 11. Security design and production considerations

### 11.1 JWT security properties

- JWT is a compact claims format. A signed JWT provides integrity/authenticity, not confidentiality.
- HS256 uses HMAC-SHA256 and a shared secret.
- The signing secret must be random and sufficiently long.
- The backend must validate the signature and relevant claims such as expiration.
- Do not place passwords, card numbers, bank account data or other sensitive information in JWT claims.
- Keep access-token lifetime short enough to limit exposure.

### 11.2 Browser token storage

This demo uses browser storage for simplicity. `localStorage` is readable by JavaScript running in the page. A successful XSS attack can therefore expose a token.

For a production browser architecture, evaluate a Backend-for-Frontend (BFF) and Secure, HttpOnly, SameSite cookies. If bearer tokens are retained in browser JavaScript, apply strong XSS prevention, CSP, dependency hygiene, short token lifetime and careful token handling.

### 11.3 HS256 versus asymmetric signing

| HS256 | RS256 / ES256 |
|---|---|
| Same shared secret signs and validates | Private key signs; public key validates |
| Simple for one backend | Better fit for multiple independent resource services |
| Every validator holding secret can mint tokens | Resource services with public key cannot mint tokens |
| Secret distribution is sensitive | Public key distribution is easier; private key remains restricted |

### 11.4 Production security backlog

- HTTPS/TLS everywhere outside local development.
- Managed secret storage and key rotation.
- Database-backed users or enterprise identity provider (OIDC/OAuth2).
- MFA and account lockout.
- Refresh-token rotation and reuse detection.
- Explicit logout/revocation strategy.
- Rate limiting and brute-force protection.
- Audit logging for authentication and employee-data access.
- Role-based and object-level authorization.
- Secure browser token strategy.
- Input validation and consistent error responses.
- Dependency scanning, SAST and security testing.

---

## 12. Reliability, observability and performance

### 12.1 Frontend reliability

- Every observable subscription must handle success and failure.
- Always clear the loading state in both success and error paths.
- Display an empty state for a successful empty response.
- Do not leave the page showing “Loading employees…” after a failed request.
- Avoid logging credentials or tokens.
- Use a controlled 401 flow to prevent repeated redirects.

### 12.2 Backend observability

Recommended metrics and logs:

- Request count and latency by endpoint.
- HTTP status distribution.
- Login success/failure counters (without logging credentials).
- JWT validation failure count.
- Employee endpoint latency and error count.
- JVM heap, CPU, GC pauses and thread-pool saturation.
- Startup/configuration failures.
- Correlation ID on each request.

### 12.3 Suggested service-level objectives

These are initial engineering targets for a small demonstration environment; they are not measured repository results.

| Indicator | Suggested target |
|---|---|
| Employee GET availability | 99.9% monthly after production deployment |
| Employee GET latency | p95 below 300 ms for a small dataset |
| Login latency | p95 below 500 ms under expected load |
| Frontend uncaught runtime errors | As close to zero as possible |
| Protected endpoint without valid token | 100% rejected |
| Secret committed to repository | Zero |
| Employee list | Bounded/paginated when dataset grows |

---

## 13. Build and run locally

### 13.1 Prerequisites

- Node.js 20.19+ or 22.12+ as recommended by the repository's Angular 21 setup.
- npm.
- Java 21.
- Maven 3.6+.
- Git.

### 13.2 Clone the repository

```bash
git clone https://github.com/coder-stat920715/angular21-springboot-jwt.git
cd angular21-springboot-jwt
```

### 13.3 Configure and start the backend

Generate a cryptographically secure 32-byte secret and Base64-encode it. Do not use a public demo key in a deployed environment.

PowerShell:

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
```

Start the backend:

```bash
cd backend
mvn spring-boot:run
```

Backend base URL:

```text
http://localhost:8080
```

The repository README documents these demo credentials:

```text
Username: admin
Password: admin123
```

The demo user is configured in memory and uses BCrypt password encoding. Do not reuse these credentials in a real environment.

**IntelliJ IDEA:** If running the application from a Run Configuration, define `JWT_SECRET` in that configuration's Environment variables field. A variable set in a separate terminal does not automatically propagate to an already launched IntelliJ process.

### 13.4 Start Angular

Open another terminal:

```bash
cd frontend
npm install
npm start
```

Open:

```text
http://localhost:4200
```

Sign in using the demo credentials and navigate to the employee view.

### 13.5 Verify backend independently

Login:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"admin\",\"password\":\"admin123\"}"
```

Copy the `accessToken` from the response, then call the protected API:

```bash
curl http://localhost:8080/api/employees \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

Calling `/api/employees` without a token should return `401 Unauthorized`.

---

## 14. Testing and troubleshooting

### 14.1 Manual test checklist

| Test | Expected result |
|---|---|
| Open Angular app | Login screen renders |
| Submit valid credentials | Login succeeds and `accessToken` is stored |
| Submit invalid credentials | Login rejected; no authenticated navigation |
| Open employee route without token | Guard redirects to login |
| Call employee endpoint without token | Backend returns 401 |
| Call employee endpoint with valid token | Backend returns 200 and employee JSON |
| Tamper with token | Backend rejects token |
| Remove token from storage and reload | Protected route/API access is denied |
| Stop backend and load employees | UI exits loading state and displays an error |

### 14.2 Debugging a missing Authorization header

1. Open browser Developer Tools → Network → Fetch/XHR.
2. Select the actual `GET /api/employees` request (not an `OPTIONS` preflight).
3. Inspect Request Headers.
4. Confirm `Authorization: Bearer ...` is present.
5. Confirm the login response property is `accessToken`.
6. Confirm the auth service stores the token under the same key read by the interceptor.
7. Confirm the functional interceptor is registered in the `provideHttpClient(withInterceptors([...]))` provider.
8. Confirm the request URL matches the interceptor's trusted API URL condition.
9. Inspect backend logs for JWT decoder or security-filter failures.

### 14.3 Common issues

| Symptom | Likely cause | What to check |
|---|---|---|
| `JWT_SECRET` missing | Environment variable not set in the process launching Spring Boot | IntelliJ Run Configuration or terminal environment |
| Secret decodes to fewer than 32 bytes | Invalid/short Base64 key | Generate 32 random bytes and Base64-encode them |
| Login succeeds but employee API returns 401 | Missing/invalid bearer token | Token storage key, interceptor registration, request header |
| Employee API returns 403 | Authentication succeeded but authority is insufficient | Backend authorization rules and JWT authorities |
| CORS error | Browser origin not allowed or preflight blocked | Backend CORS configuration and OPTIONS handling |
| Loading indicator never stops | Error path does not reset loading state | Component observable error handler/finalize |
| API works in curl but not browser | CORS, wrong URL, or interceptor issue | Browser Network tab and console |

---

## 15. Known scope and future microservices evolution

### 15.1 Current architecture

The current backend is a single Spring Boot deployment. Authentication and employee responsibilities are logically separated, but they are not separate network services. This is a sensible starting point for a small learning project: it keeps local development simple while demonstrating API contracts and security boundaries.

### 15.2 Possible target architecture

```mermaid
flowchart TB
    CLIENT["Angular SPA"]
    GW["API Gateway / Ingress"]
    ID["Identity Service<br/>Login, token issuance, users"]
    EMP["Employee Service<br/>Employee profile and search"]
    DBID[("Identity Database")]
    DBEMP[("Employee Database")]
    OBS["Centralized logs, metrics and traces"]
    SECRETS["Secret manager / signing keys"]

    CLIENT --> GW
    GW --> ID
    GW --> EMP
    ID --> DBID
    EMP --> DBEMP
    ID -.-> OBS
    EMP -.-> OBS
    SECRETS -.-> ID
    SECRETS -.-> EMP
```

### 15.3 Suggested service boundaries

| Proposed service | Primary responsibility | Data ownership | Example API |
|---|---|---|---|
| Identity service | Authentication, user identity, token issuance | Users, credentials, roles, refresh tokens | `POST /api/auth/login` |
| Employee service | Employee profile and employee search | Employee records | `GET /api/employees` |
| API Gateway | Routing, throttling, edge policies | No business data ownership | Routes requests to services |

### 15.4 Evolution steps

1. Keep the existing REST contracts stable.
2. Extract identity/authentication into a separately deployable service only when ownership, scaling or release independence justify it.
3. Extract employee functionality into an independently deployable Employee service.
4. Give each service ownership of its own data store.
5. Move from shared-secret HS256 validation to asymmetric signing and public-key/JWKS distribution.
6. Add an API Gateway for routing and edge controls.
7. Add centralized configuration and secret management.
8. Add distributed tracing, metrics and structured logs.
9. Add resilience policies for synchronous service-to-service calls.
10. Introduce asynchronous events only where business workflows require them.

Do not split a small application into microservices merely to use the term. A modular monolith is often simpler and more reliable until independent deployment, scaling, team ownership or fault isolation provide a measurable benefit.

---

## 16. How to explain this project in an interview

### 16.1 30-second summary

“I built a full-stack employee application using Angular 21 and Spring Boot 3.5 with Java 21. The main focus is secure communication between a browser-based SPA and REST APIs using JWT authentication. The user logs in through a public authentication endpoint, the backend validates credentials and returns a signed JWT, and Angular stores the access token. A functional HTTP interceptor attaches the bearer token to protected API requests, while Spring Security Resource Server validates it before the employee controller is invoked. I also use Angular routing and a route guard to improve the client-side navigation experience.”

### 16.2 Two-minute architecture explanation

“I designed the application with clear frontend and backend responsibility boundaries. On the frontend, Angular uses standalone components and application-level providers. The login feature delegates authentication calls to an authentication service. After successful login, the service reads the `accessToken` returned by Spring Boot and stores it for this demo. The route guard prevents unauthenticated navigation to the employee page, and the functional HTTP interceptor adds the bearer token to outgoing backend requests.

On the backend, Spring Boot exposes REST endpoints. The login endpoint delegates credential verification to Spring Security's AuthenticationManager and configured authentication provider. Password verification uses BCrypt, and after successful authentication the application issues a signed HS256 JWT. For the employee endpoint, Spring Security Resource Server extracts the bearer token, validates it and establishes the security context before the request reaches the controller.

The employee API returns JSON, which Angular consumes through HttpClient and renders in the UI. The backend is stateless for authenticated requests, so it can be scaled horizontally if all instances share compatible token-validation configuration. I have also considered production concerns such as secret management, HTTPS, short-lived tokens, refresh-token rotation, audit logging and the move to asymmetric JWT signing if the application is split into independent services.”

### 16.3 Three-minute deep-dive structure

Use this order when the interviewer asks you to explain the implementation:

1. **Business problem:** A browser application needs to authenticate users and expose protected employee information.
2. **System context:** Angular SPA communicates with a Spring Boot REST API over HTTP/JSON.
3. **Frontend startup:** `main.ts` bootstraps the root standalone component and application providers.
4. **Login:** Login component → auth service → `POST /api/auth/login`.
5. **Backend authentication:** AuthenticationManager → configured provider → BCrypt verification.
6. **Token creation:** Backend signs JWT and returns `accessToken`.
7. **Frontend token handling:** Auth service stores the token for this demo.
8. **Protected navigation:** Route guard checks client-side auth state.
9. **Protected API request:** Employee service → HttpClient → JWT interceptor → `GET /api/employees`.
10. **Backend authorization:** Spring Security Resource Server validates token before controller invocation.
11. **Response:** Employee JSON returns to Angular and the component renders the list.
12. **Failure handling:** 401/403/network errors are handled separately and loading state is always cleared.
13. **Production improvements:** HTTPS, secret manager, safer browser token architecture, refresh rotation, audit logging, rate limiting and asymmetric signing.

### 16.4 Likely interviewer questions and strong answers

**Q1. Is this a microservices architecture?**

“Not in its current deployment model. It is a full-stack application with a single Spring Boot backend and clear logical separation of authentication, security and employee responsibilities. I would describe it as a modular backend rather than claim independently deployable microservices. The API boundaries provide a good starting point for future extraction if independent deployment or scaling becomes necessary.”

**Q2. Why use JWT instead of server-side sessions?**

“JWT allows each protected request to carry its authentication context. The backend validates the signed token without looking up a traditional server session on every request. This simplifies horizontal scaling, but token expiry, revocation, key management and secure browser storage still need careful design.”

**Q3. Why use both a route guard and a backend security filter?**

“They solve different problems. The route guard controls Angular navigation and improves user experience. The Spring Security filter chain is the actual security boundary and protects the REST endpoint even when a caller bypasses Angular and invokes the API directly.”

**Q4. What is the role of the interceptor?**

“It centralizes cross-cutting HTTP request logic. Instead of manually adding the Authorization header in every service method, the interceptor reads the token and clones eligible requests with the bearer header. It should attach tokens only to the trusted backend origin.”

**Q5. What happens when the JWT expires?**

“The Resource Server rejects the expired token, normally with 401. The frontend should clear invalid authentication state and ask the user to sign in again. A production design can add short-lived access tokens with refresh-token rotation and reuse detection.”

**Q6. Is the JWT encrypted?**

“No. A signed JWT is integrity-protected but its payload is generally readable by anyone holding the token. I would never put passwords, card details or sensitive personal information in its claims.”

**Q7. Why BCrypt?**

“BCrypt is a password hashing function designed to be computationally expensive and salted. It is used to verify a submitted password against a stored password hash; passwords should never be stored in plain text.”

**Q8. What is the difference between 401 and 403?**

“401 means the request has not provided valid authentication. 403 means the caller is authenticated but does not have permission to perform the requested operation.”

**Q9. How would you scale this application?**

“I would first measure the bottleneck. The Angular SPA can be served through a CDN or web server. The stateless Spring Boot API can run multiple instances behind a load balancer, provided they share compatible JWT validation configuration. If employee data becomes large, I would add persistent storage, pagination, filtering and indexes. If independent scaling or ownership becomes necessary, I would consider extracting bounded contexts into services.”

**Q10. What would you change before production?**

“I would move away from demo in-memory identity configuration, use an enterprise identity provider or database-backed identity, store keys in a secret manager, use HTTPS, evaluate a BFF with HttpOnly cookies, implement refresh-token rotation and revocation, add rate limiting and audit logs, enforce fine-grained employee authorization, and add automated security and integration tests.”

### 16.5 Architecture statements that create credibility

Prefer statements that distinguish implementation from future design:

- “The current system is a modular full-stack application; I am not calling it microservices because the backend is one deployment unit.”
- “The frontend guard is a UX control. The backend Resource Server is the security enforcement point.”
- “The interceptor centralizes bearer-token propagation, while the Resource Server owns token validation.”
- “JWT is signed, not encrypted; I avoid putting sensitive business data in claims.”
- “Stateless authentication improves horizontal scalability, but revocation and key rotation remain explicit design concerns.”
- “I would extract services only when independent deployment, scaling, ownership or fault isolation justifies the distributed-systems complexity.”

---

## Final note

This repository is a strong interview demonstration of Angular-to-Spring Boot integration, JWT authentication, Spring Security Resource Server validation, and separation of concerns. Present the implemented system accurately, then explain the microservices evolution as an architectural roadmap rather than a feature that already exists.
