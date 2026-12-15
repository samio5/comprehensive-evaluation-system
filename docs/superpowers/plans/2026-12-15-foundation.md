---
title: Foundation Implementation Plan
author: Sam
date: 2026-12-15
---

# Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan
> task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A runnable Spring Boot backend with a uniform JSON response, central error handling, all
entities and mappers for the Day 2 schema, and username/password login that returns a JWT.

**Architecture:** Classic layers (Controller → Service → Mapper). Spring Security runs stateless:
a `JwtAuthenticationFilter` reads the `Authorization: Bearer` header, loads the user and puts a
`LoginUser` in the security context. Every response, including errors, is a `Result<T>`.

**Tech Stack:** Java 21, Spring Boot 3.5.16, Spring Security, MyBatis-Plus 3.5.19
(`mybatis-plus-spring-boot3-starter`), MySQL Connector/J, jjwt 0.13.0, Lombok, JUnit 5, MockMvc,
H2 (tests only, MySQL mode).

**Spec:** `docs/superpowers/specs/2026-12-15-student-evaluation-system-design.md`
**Design:** `docs/design/01-er-diagram.md`, `docs/design/02-flowcharts.md`, `sql/schema.sql`

## Global Constraints

- Backend lives in `backend/`, Maven project, package `com.sam.evaluation`, built with the Maven
  wrapper (`mvnw` / `mvnw.cmd`) so the teacher needs only a JDK.
- Java 21. Spring Boot 3 (not 4). No SQLite. MySQL 8 at runtime, H2 in MySQL mode for tests only.
- API response shape: `{ "code": 200, "message": "ok", "data": ... }`. Error codes 400, 401, 403,
  404, 409, 500 use the same shape and the same HTTP status.
- Passwords are BCrypt hashes. JWT expires after **8 hours** (NFR-01).
- Database settings come from environment variables with local defaults:
  `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`.
- Source comments: class header or Javadoc on classes and public methods, a brief note only where the
  logic is not obvious.
- Commits: author Sam, signed, `type(scope): summary`, tests green before each commit.

## Review Focus

1. **Login with a disabled account** → must fail with 401 like a wrong password, not log in.
   Test in Task 4 (`loginDisabledUserReturns401`).
2. **Request with a malformed or tampered token** → 401 JSON body, not a 500 stack trace.
   Test in Task 4 (`meWithGarbageTokenReturns401`).
3. **Valid token for a user disabled after login** → next request is rejected with 401.
   Covered by the filter loading the user on each request; test in Task 4 (`meAfterDisableReturns401`).
4. **Blank username or password** → 400 with the field name in the message.
   Test in Task 4 (`loginBlankUsernameReturns400`).
5. **Two reviewers updating the same application** → second update with the old `version` changes
   0 rows. Test in Task 3 (`staleVersionUpdateIsRejected`).

---

## File Structure

```
backend/
  pom.xml, mvnw, mvnw.cmd, .mvn/wrapper/maven-wrapper.properties
  src/main/java/com/sam/evaluation/
    EvaluationApplication.java
    common/   Result, BusinessException, GlobalExceptionHandler, Role, ApplicationStatus,
              CategoryType, ScoreMode
    config/   SecurityConfig, MybatisPlusConfig
    security/ JwtUtil, LoginUser, JwtAuthenticationFilter, SecurityUtils, RestAuthHandlers
    entity/   13 classes, one per table
    mapper/   13 interfaces extending BaseMapper
    dto/      LoginRequest, LoginResponse, UserInfo
    service/  AuthService
    controller/ AuthController
  src/main/resources/application.yml
  src/test/resources/application.yml, schema.sql (H2 copy of the tables), data.sql (test rows)
  src/test/java/com/sam/evaluation/...
```

### Task 1: Backend skeleton

**Files:** Create `backend/pom.xml`, Maven wrapper files, `EvaluationApplication.java`,
`src/main/resources/application.yml`, `src/test/resources/application.yml`,
`src/test/resources/schema.sql`, `src/test/resources/data.sql`,
Test `EvaluationApplicationTests.java`.

- [ ] **Step 1:** Write `contextLoads()` test (`@SpringBootTest`).
- [ ] **Step 2:** Run `./mvnw test` → FAIL (no application class).
- [ ] **Step 3:** Add `pom.xml` (parent `spring-boot-starter-parent:3.5.16`, `java.version` 21,
  dependencies listed in Tech Stack), the application class and both `application.yml` files.
  Main config: port 8080, MySQL datasource from env vars, `jwt.secret`, `jwt.expiration-hours: 8`,
  multipart max 5MB. Test config: `jdbc:h2:mem:eval;MODE=MySQL;DATABASE_TO_LOWER=TRUE`,
  `spring.sql.init.mode: always`.
- [ ] **Step 4:** Run `./mvnw test` → PASS. Run against local MySQL with `./mvnw spring-boot:run`
  → "Started EvaluationApplication".
- [ ] **Step 5:** Commit `chore(backend): scaffold Spring Boot project with Maven wrapper`.

### Task 2: Result wrapper and global exception handling

**Interfaces — Produces:**
- `Result<T>`: fields `int code`, `String message`, `T data`; `static <T> Result<T> ok()`,
  `ok(T data)`, `static <T> Result<T> error(int code, String message)`.
- `BusinessException extends RuntimeException`: `int getCode()`; factories
  `badRequest(msg)`, `unauthorized(msg)`, `forbidden(msg)`, `notFound(msg)`, `conflict(msg)`.
- `GlobalExceptionHandler` (`@RestControllerAdvice`): BusinessException → its code;
  `MethodArgumentNotValidException` → 400, message `"field: reason"` joined by `"; "`;
  `AccessDeniedException` → 403 `"Access denied"`; any other `Exception` → 500
  `"Internal server error"` (logged, never the stack trace in the body).
- Enums `Role`, `ApplicationStatus`, `CategoryType`, `ScoreMode` with the values in `sql/schema.sql`.

- [ ] **Step 1:** Write `ResultTest` (`okWrapsData`: code 200, message "ok"; `errorHasNoData`).
- [ ] **Step 2:** Write `GlobalExceptionHandlerTest` with MockMvc standalone setup and a test-only
  controller: `businessExceptionUsesItsCode` (409 status and body code 409),
  `validationErrorReturns400WithFieldName` (message contains `"title"`),
  `unexpectedErrorReturns500WithoutDetails` (message is exactly `"Internal server error"`).
- [ ] **Step 3:** Run → FAIL. Implement. Run → PASS.
- [ ] **Step 4:** Commit `feat(common): add Result wrapper and global exception handling`.

### Task 3: Entities and mappers

**Interfaces — Produces:** one entity per table (Lombok `@Data`, `@TableName`, `@TableId(type =
IdType.AUTO)`, camelCase fields mapped from snake_case) and `XxxMapper extends BaseMapper<Xxx>`.
`SysUser.role` is `Role`, `BonusApplication.status` is `ApplicationStatus` (stored by name),
`BonusApplication.version` has `@Version`. `MybatisPlusConfig` registers
`OptimisticLockerInnerInterceptor`.

- [ ] **Step 1:** Write `MapperTest` (`@SpringBootTest`, H2 test data):
  `findsUserByUsernameWithRole` (`student` → `Role.STUDENT`, classId 1),
  `readsApplicationStatusEnum` (application 1 → `PENDING_REP`),
  `staleVersionUpdateIsRejected` (two copies of the same row; first `updateById` returns 1,
  second returns 0), `advisorClassListsAssignedClasses` (advisor 2 → classes [1, 2]).
- [ ] **Step 2:** Run → FAIL. Implement entities, mappers, config. Run → PASS.
- [ ] **Step 3:** Commit `feat(entity): add entities and MyBatis-Plus mappers for all tables`.

### Task 4: Login with JWT

**Interfaces — Produces:**
- `JwtUtil(String secret, long expirationHours)`: `String generateToken(Long userId, String
  username, Role role)`, `Long parseUserId(String token)` (throws `JwtException` when invalid or
  expired).
- `LoginUser(Long id, String username, Role role, Long classId)` record; `SecurityUtils.currentUser()`.
- `POST /api/auth/login` body `{username, password}` → `Result<LoginResponse{token, user: UserInfo}>`.
- `GET /api/auth/me` → `Result<UserInfo{id, username, realName, role, classId}>`.
- 401 and 403 from Spring Security are written as `Result` JSON by `RestAuthHandlers`.

- [ ] **Step 1:** Write `JwtUtilTest`: `tokenRoundTripsUserId`, `tamperedTokenIsRejected`,
  `expiredTokenIsRejected` (built with `expirationHours = -1`).
- [ ] **Step 2:** Write `AuthControllerTest` (`@SpringBootTest`, `@AutoConfigureMockMvc`):
  `loginReturnsTokenAndRole`, `loginWrongPasswordReturns401` (message
  `"Wrong username or password"`), `loginDisabledUserReturns401`, `loginBlankUsernameReturns400`,
  `meWithoutTokenReturns401`, `meWithTokenReturnsCurrentUser`, `meWithGarbageTokenReturns401`,
  `meAfterDisableReturns401`.
- [ ] **Step 3:** Run → FAIL. Implement `JwtUtil`, `LoginUser`, `SecurityUtils`,
  `JwtAuthenticationFilter`, `RestAuthHandlers`, `SecurityConfig` (stateless, CSRF off, CORS for
  `http://localhost:5173`, `/api/auth/login` public, everything else authenticated,
  `@EnableMethodSecurity`, `BCryptPasswordEncoder` bean), DTOs, `AuthService`, `AuthController`.
  Run → PASS.
- [ ] **Step 4:** Manual check on MySQL with seed data: `curl -X POST localhost:8080/api/auth/login`
  for `admin`, `advisor`, `rep`, `student` (password `123456`) each returns a token and the right
  role.
- [ ] **Step 5:** Commit `feat(auth): add JWT login and current-user endpoint`.

### Task 5: Docs

- [ ] Update `README.md` setup section (requirements, database script, run command, test accounts)
  and the roadmap schedule. Commit `docs: ...`.
