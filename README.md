# Angular 21 + Spring Boot JWT Authentication Demo

A runnable learning project containing:
- Angular 21 standalone frontend
- Spring Boot 3.5 / Java 21 backend
- Spring Security JWT authentication (HS256)
- Functional Angular HTTP interceptor and route guard
- Protected employee REST APIs
- CORS configured for `http://localhost:4200`

## Prerequisites
- Node.js 20.19+ or 22.12+ (recommended for Angular 21)
- npm
- Java 21
- Maven 3.6+

## 1. Start the backend

Open a terminal in `backend/`.

Generate a 32-byte random secret encoded as Base64. Example using Java:
```java
import java.security.SecureRandom;
import java.util.Base64;
public class GenerateSecret {
  public static void main(String[] args) {
    byte[] bytes = new byte[32];
    new SecureRandom().nextBytes(bytes);
    System.out.println(Base64.getEncoder().encodeToString(bytes));
  }
}
```

Set the environment variable in PowerShell:
```powershell
$env:JWT_SECRET="PASTE_GENERATED_BASE64_SECRET_HERE"
```

Or in macOS/Linux:
```bash
export JWT_SECRET="PASTE_GENERATED_BASE64_SECRET_HERE"
```

Start:
```bash
mvn spring-boot:run
```

Backend URL: `http://localhost:8080`

Demo credentials:
- Username: `admin`
- Password: `admin123`

The demo user is in-memory and the password is BCrypt encoded. Replace it with database-backed user management before production.

## 2. Test backend with curl

Login:
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

Copy `accessToken` from the response, then:
```bash
curl http://localhost:8080/api/employees \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

Calling `/api/employees` without a token should return `401 Unauthorized`.

## 3. Start Angular

Open a second terminal in `frontend/`:
```bash
npm install
npm start
```

Open `http://localhost:4200`, sign in with the demo credentials, and view employees.

## Request flow
1. Angular posts credentials to `/api/auth/login`.
2. Spring Security's `AuthenticationManager` validates them.
3. The backend issues a signed JWT.
4. Angular stores the token for this demo.
5. The functional HTTP interceptor adds `Authorization: Bearer <token>` to backend API calls.
6. Spring Security Resource Server validates signature and expiry before the controller is reached.

## Security notes
This is a teaching/demo project, not a production banking authentication design.
- `localStorage` is used only to make the example easy to run. JavaScript can read it; XSS can expose the token. Prefer a BFF with Secure, HttpOnly, SameSite cookies for many browser applications.
- Use HTTPS outside localhost.
- Keep `JWT_SECRET` out of source control and use a secrets manager.
- Use a database or an enterprise identity provider (OIDC/OAuth2) rather than the demo in-memory user.
- Add refresh-token rotation, revocation/logout semantics, rate limiting, audit logging, account lockout, and robust error handling as required.
- The demo uses HS256. For distributed microservices, consider asymmetric signing (e.g. RS256/ES256) so resource servers only need public keys.
- JWT payloads are signed, not encrypted. Do not put passwords, card numbers, or sensitive personal data in claims.

## Project structure
```text
angular21-springboot-jwt/
  backend/
    pom.xml
    src/main/java/com/example/jwt/
    src/main/resources/application.yml
  frontend/
    package.json
    angular.json
    tsconfig*.json
    src/
```
