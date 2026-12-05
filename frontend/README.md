# Frontend Architecture & Engineering Documentation (Angular 21)

**Repository Path:** [frontend/](https://github.com/coder-stat920715/angular21-springboot-jwt/tree/master/frontend)  
**Parent Project:** [angular21-springboot-jwt](https://github.com/coder-stat920715/angular21-springboot-jwt)

---

## 1. End-to-End Frontend Workflow

The Angular 21 Single-Page Application (SPA) manages user authentication, stateless JWT lifecycle handling, route-level authorization, and reactive state synchronization with the Spring Boot backend.

### A. Authentication & Session Initialization Flow
1. **Credential Submission:** User enters credentials in `LoginComponent` or registers via `RegisterComponent`. Reactive Forms validate input syntax client-side before dispatch.
2. **Auth API Invocation:** `AuthService` dispatches an HTTP `POST` request (`/api/auth/login` or `/api/auth/register`) via Angular's `HttpClient`.
3. **Token Persistence & Signal State Update:** Upon receiving a `200 OK` response containing the `accessToken` (and optional `refreshToken`), `TokenStorageService` persists the token and updates Angular **Signals** (`currentUser`, `isAuthenticated`, `userRoles`) for reactive UI updates across the component tree.
4. **Post-Login Navigation:** `Router` navigates the user to the protected dashboard (`/dashboard` or `/admin`), triggering route guards (`authGuard`, `roleGuard`).

### B. Authenticated API Request & Token Interception Flow
1. **Component Trigger:** A feature component requests protected domain data through a feature service (e.g., `UserService.getProfile()`).
2. **Outgoing Interception (`authInterceptor`):** Functional `HttpInterceptorFn` intercepts the outgoing `HttpRequest`, reads the active JWT from `TokenStorageService`, clones the request, and injects the header `Authorization: Bearer <token>`.
3. **Response & Error Handling (`errorInterceptor`):**
   - **2xx Success:** Payload flows back through RxJS streams / Signals to update the view.
   - **401 Unauthorized:** Triggers token refresh flow (if refresh token is configured) or executes `AuthService.logout()`, clears local state, and redirects to `/login?sessionExpired=true`.
   - **403 Forbidden:** Redirects to `/unauthorized` without terminating the valid session.

---

## 2. High-Level Design (HLD) & Low-Level Design (LLD) — The Four C's (C4 Model)

### Level 1: System Context (HLD)
Defines how the Angular 21 frontend interacts with end users and external systems.
- **Primary Actors:**
  - **End User (Standard / Admin):** Interacts with the browser UI to authenticate, view dashboards, and perform CRUD operations.
- **Software Systems:**
  - **Angular 21 Web Application (SPA):** Delivers the presentation layer, client-side routing, and token attachment.
  - **Spring Boot Backend API:** External RESTful service boundary handling authentication, JWT issuance, RBAC enforcement, and persistence.
- **System Boundaries:** All business logic validation and cryptographic JWT verification remain strictly outside the browser boundary on the backend; the frontend enforces UX-level route guards and payload formatting.

### Level 2: Container Architecture (HLD)
Breaks down the frontend runtime environment inside the client browser:
- **Angular 21 Runtime (Zoneless / Signal-Driven Change Detection):** Executes compiled ES2022+ JavaScript bundles.
- **Browser Storage Container (`sessionStorage` / `localStorage` / In-Memory Signal Store):** Holds serialized JWT claims and user metadata.
- **HTTP Communication Layer (`provideHttpClient` with Functional Interceptors):** Manages TLS-encrypted JSON communication with the backend origin (`http://localhost:8080/api`).

### Level 3: Component Architecture (LLD)
Logical modules and standalone feature units inside `src/app/`:
- **`core/auth/` (Authentication & Session Engine):** `AuthService`, `TokenStorageService`, `authGuard`, `roleGuard`.
- **`core/interceptors/` (HTTP Pipeline Middleware):** `jwtInterceptor`, `httpErrorInterceptor`.
- **`features/auth/` (Public Entry Views):** `LoginComponent`, `RegisterComponent`.
- **`features/dashboard/` (Protected Feature Views):** `DashboardComponent`, `AdminPanelComponent`, `UserProfileComponent`.
- **`shared/` (Reusable UI & Models):** `NavbarComponent`, `AlertBannerComponent`, TypeScript interfaces (`AuthResponse`, `UserPayload`, `ApiError`).

### Level 4: Code-Level Design (LLD)
- **Standalone Components & Functional APIs:** Zero `NgModule` boilerplate; uses `bootstrapApplication()`, `provideRouter()`, `provideHttpClient(withInterceptors([...]))`, `CanActivateFn`, and `HttpInterceptorFn`.
- **State Primitives:** Uses `signal()`, `computed()`, and `effect()` for synchronous UI reactivity alongside RxJS `Observable` pipelines for HTTP cancellation and retry strategies.
- **Strict TypeScript Contracts:** Enforces strict null checks and typed DTO interfaces matching Spring Boot request/response payloads.

---

## 3. Detailed Component Specifications (6 Mandatory Parameters)

### Component A: Authentication & Token Management Module (`AuthService` & `TokenStorageService`)
1. **Primary Purpose & Key Responsibilities:**
   - Executes login, registration, logout, and token decoding/expiration checks.
   - Maintains reactive authentication state (`isLoggedIn`, `roles`, `username`) using Angular Signals.
2. **Measuring Success (KPIs):**
   - Authentication state hydration time after page reload: **less than 5 ms**.
   - Zero stale-token transmissions after client-side expiration timestamp (`exp` claim) is reached.
   - 100% state synchronization across navigation bar, guards, and feature views upon login/logout.
3. **Data Flow, Response Times & Failure Impact:**
   - **Data Flow:** Credentials DTO (`{ username, password }`) -> `HttpClient.post()` -> `AuthResponse` (`{ token, type, id, username, roles }`) -> Storage & Signal store.
   - **Target Response Time:** Client-side token parsing and state mutation in **less than 2 ms** (excluding network RTT).
   - **Failure Impact:** If `AuthService` fails or corrupts storage state, users cannot attach tokens to API requests, resulting in global `401` rejections until session state is purged.
4. **Technologies, Advantages & Limitations:**
   - **Technologies:** Angular 21 Signals, TypeScript 5.x, Web Storage API, RxJS `tap`/`catchError`.
   - **Advantages:** Fine-grained DOM updates without Zone.js overhead; deterministic logout cleanup.
   - **Limitations:** Web storage (`localStorage`/`sessionStorage`) is accessible to JavaScript running on the same origin, requiring strict XSS mitigation compared to `HttpOnly` cookies.
5. **Scalability & Performance Targets:**
   - Constant $O(1)$ memory footprint per browser tab (less than 10 KB for token + decoded claims).
   - Supports instantaneous multi-component subscriptions via read-only Signals without memory leaks from unsubscribed observables.
6. **Security, Reliability & Compliance:**
   - Never persists raw user passwords in memory or storage after form submission.
   - Validates JWT structural integrity (3 Base64URL segments) and `exp` claim before trusting cached sessions.
   - Clears all sensitive session keys atomically on logout or `401` interception.

---

### Component B: HTTP Interceptors (`jwtInterceptor` & `httpErrorInterceptor`)
1. **Primary Purpose & Key Responsibilities:**
   - Automatically injects `Authorization: Bearer <JWT>` into outbound requests targeting the backend API.
   - Centralizes global HTTP status handling (`401`, `403`, `500`, network offline errors).
2. **Measuring Success (KPIs):**
   - **100%** of protected endpoint calls carry valid `Authorization` headers without manual service-level header injection.
   - Interceptor execution overhead: **less than 1 ms** per HTTP request.
3. **Data Flow, Response Times & Failure Impact:**
   - **Data Flow:** Outgoing `HttpRequest` -> Header Clone -> Backend API -> `HttpEvent` -> Error/Success stream.
   - **Target Response Time:** Middleware pass-through under **1 ms**.
   - **Failure Impact:** A misconfigured interceptor either leaks tokens to third-party URLs (if origin filtering is missing) or causes all authenticated endpoints to fail with `401 Unauthorized`.
4. **Technologies, Advantages & Limitations:**
   - **Technologies:** Angular `HttpInterceptorFn`, `HttpRequest.clone()`, RxJS `catchError`, `throwError`.
   - **Advantages:** Eliminates repetitive header code across services; guarantees uniform error handling.
   - **Limitations:** Requires explicit URL prefix checks so bearer tokens are never appended to external CDN or third-party requests.
5. **Scalability & Performance Targets:**
   - Stateless execution capable of handling **50+ concurrent HTTP requests** per page load without blocking the main UI thread.
6. **Security, Reliability & Compliance:**
   - Restricts header injection strictly to configured `environment.apiUrl` origins.
   - Prevents infinite redirect loops by excluding `/api/auth/login` from `401` auto-redirect triggers.

---

### Component C: Route Guards & Navigation Layer (`authGuard` & `roleGuard`)
1. **Primary Purpose & Key Responsibilities:**
   - Prevents unauthenticated users from loading protected routes (`/dashboard`, `/profile`).
   - Enforces Role-Based Access Control (RBAC) on administrative routes (`/admin`) based on JWT role claims (`ROLE_USER`, `ROLE_ADMIN`).
2. **Measuring Success (KPIs):**
   - **0%** unauthorized route renders (unauthenticated users redirected before component instantiation).
   - Guard evaluation latency: **less than 3 ms** per route transition.
3. **Data Flow, Response Times & Failure Impact:**
   - **Data Flow:** `ActivatedRouteSnapshot` -> `AuthService` Signal check -> `boolean | UrlTree` redirect.
   - **Target Response Time:** Synchronous resolution in **less than 3 ms**.
   - **Failure Impact:** Failure in guard logic exposes empty/broken protected UI shells (though backend APIs still block data access via `401`/`403`).
4. **Technologies, Advantages & Limitations:**
   - **Technologies:** Angular Router (`CanActivateFn`, `UrlTree`), Lazy-loaded standalone routes (`loadComponent`).
   - **Advantages:** Enables code-splitting so unauthorized users never even download admin bundle chunks.
   - **Limitations:** Client-side guards are UX controls only and can be bypassed in DevTools; backend enforcement remains authoritative.
5. **Scalability & Performance Targets:**
   - Lazy loading keeps initial bundle size under **250 KB (gzipped)** regardless of how many role-specific modules are added.
6. **Security, Reliability & Compliance:**
   - Preserves `returnUrl` query parameters safely (validated against open-redirect vulnerabilities) to restore user workflow post-login.

---

### Component D: Feature Presentation Views (`LoginComponent`, `RegisterComponent`, `DashboardComponent`)
1. **Primary Purpose & Key Responsibilities:**
   - Renders responsive forms, validation feedback, and role-aware data dashboards.
   - Translates user interactions into service calls and displays loading/error states.
2. **Measuring Success (KPIs):**
   - Largest Contentful Paint (LCP): **less than 1.5 seconds**.
   - Interaction to Next Paint (INP): **less than 100 ms**.
   - Form validation error detection rate: **100%** prior to network dispatch.
3. **Data Flow, Response Times & Failure Impact:**
   - **Data Flow:** User DOM Event -> Reactive Form / Signal -> Feature Service -> Template Control Flow (`@if`, `@for`).
   - **Target Response Time:** UI state transition within **16 ms** (60 FPS frame budget).
   - **Failure Impact:** Localized to the specific view; global navigation and authentication remain operational.
4. **Technologies, Advantages & Limitations:**
   - **Technologies:** Angular 21 built-in control flow (`@if`, `@for`, `@defer`), Reactive Forms, HTML5/CSS3.
   - **Advantages:** `@defer` blocks delay non-critical dashboard widgets; built-in control flow removes structural directive overhead.
   - **Limitations:** Complex data tables require pagination or virtual scrolling when row counts exceed 1,000 records.
5. **Scalability & Performance Targets:**
   - Supports **10,000+ DOM nodes** smoothly using `@for` with mandatory `track` expressions.
6. **Security, Reliability & Compliance:**
   - Relies on Angular's built-in DOM sanitizer (`DomSanitizer`) to prevent Cross-Site Scripting (XSS) when rendering dynamic user fields.
   - Masks password inputs and disables submit buttons during in-flight requests to prevent duplicate submissions.

---

## 4. Local Setup & Execution

```bash
# 1. Navigate to frontend directory
cd frontend

# 2. Install dependencies
npm install

# 3. Start Angular 21 development server
npm start
# Runs at http://localhost:4200
```