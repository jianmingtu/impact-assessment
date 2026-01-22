## Objective

Build a small HTTP API (Java + Spring) that lets employees request vacations and managers review, approve, or reject those requests. Add JWT-based authentication and role-based authorization so workers and managers have access to different endpoints.

## Brief

It's November and vacation season — managers must approve vacation requests while ensuring enough employees remain on site. Implement a Spring-based HTTP API to support:

- Workers submitting and viewing their vacation requests and remaining vacation balance.
- Managers viewing all requests, per-employee summaries, overlapping requests, and approving/rejecting requests.
- JWT authentication and authorization with two roles: ROLE_WORKER and ROLE_MANAGER.

The goal is a small, well-tested, maintainable codebase demonstrating good Java & Spring practices. The assignment should be completable in 2–4 hours.

Requirements & Constraints (business rules)
- Each worker has a yearly vacation allowance of 30 days by default.
- Vacation requests are inclusive of start and end dates. For simplicity, count calendar days (weekends included). Document this choice in your README.
- A worker may not create a new vacation request if it would cause their total approved vacation days in that calendar year to exceed their allowance (default 30).
- Manager approval must enforce a staffing rule: at least MIN_EMPLOYEES_ON_SITE employees must be present on any given day. Make MIN_EMPLOYEES_ON_SITE a configurable application property (default: 2). When approving a request, prevent approving if it would cause the number of employees on vacation on any day of the requested period to exceed (totalEmployees - MIN_EMPLOYEES_ON_SITE). The manager endpoint must return a clear error if approval violates that rule, listing offending date(s) and counts.
- Vacation request statuses: PENDING, APPROVED, REJECTED.
- Use ISO 8601 for date/time (UTC). Use LocalDate for vacation days (no time-of-day required).

Data model (required)

Design the following entities (you may add fields if needed):

- Employee
  - id: UUID (recommended)
  - name: String
  - role: enum or String ("ROLE_WORKER" or "ROLE_MANAGER")
  - totalVacationDaysPerYear: int (default 30)
  - hiredAt: LocalDate (optional)

- VacationRequest
  - id: UUID
  - authorId: Employee.id (the worker)
  - status: enum {PENDING, APPROVED, REJECTED}
  - resolvedBy: Employee.id (manager id) — nullable
  - requestCreatedAt: Instant (or OffsetDateTime)
  - resolvedAt: Instant (nullable)
  - vacationStartDate: LocalDate
  - vacationEndDate: LocalDate
  - comment: String (optional)

Persistence
- Use JPA (H2 in-memory database is acceptable).
- Provide reasonable JPA mappings and repositories for Employee and VacationRequest.

API spec (exact endpoints to implement)

Notes:
- Base path: /api/v1
- All endpoints require JWT Bearer authentication.
- Role restrictions are documented per endpoint (ROLE_WORKER or ROLE_MANAGER).
- Workers may only operate on their own data (enforce by checking token subject or custom claim).

Authentication & Authorization (summary)
- JWT Bearer tokens required for all endpoints.
- Tokens must include:
  - sub claim: employee id (Employee.id)
  - roles claim: array of role strings (e.g. ["ROLE_WORKER"]) or another claim mapped to authorities.
- Access rules:
  - /api/v1/worker/** endpoints: require ROLE_WORKER.
  - /api/v1/admin/** endpoints: require ROLE_MANAGER.
  - Worker-only resources must verify the token sub equals the resource owner.

Worker routes (ROLE_WORKER)
1) GET /api/v1/worker/requests
   - Query params (optional): status=pending|approved|rejected
   - Returns list of the authenticated worker's requests filtered by status if provided.
   - Authorization: ROLE_WORKER

2) GET /api/v1/worker/requests/{id}
   - Returns a single request. Only accessible if it belongs to the authenticated worker.
   - Authorization: ROLE_WORKER

3) GET /api/v1/worker/remaining-days
   - Returns:
     {
       "employeeId": "...",
       "year": 2025,
       "totalAllowed": 30,
       "takenApproved": 10,
       "remaining": 20
     }
   - Authorization: ROLE_WORKER
   - Business logic: sum approved vacation days in the current calendar year for that employee.

4) POST /api/v1/worker/requests
   - Body:
     {
       "vacationStartDate": "2025-12-20",
       "vacationEndDate": "2025-12-24",
       "comment": "Family trip"
     }
   - Creates a new request with status PENDING and requestCreatedAt set by the server.
   - If creating this request would cause the worker's approved days in that calendar year to exceed their allowance (30), reject creation with 400 and an explanatory message.
   - Authorization: ROLE_WORKER
   - Validation: startDate <= endDate.

Manager routes (ROLE_MANAGER)
1) GET /api/v1/admin/requests
   - Query params (optional): status=pending|approved (or omitted for all)
   - Returns all requests across employees filtered by status.
   - Authorization: ROLE_MANAGER

2) GET /api/v1/admin/employees/{employeeId}/overview
   - Returns summary for given employee:
     {
       "employeeId": "...",
       "name": "...",
       "totalAllowed": 30,
       "takenApproved": 12,
       "pendingRequests": [ ... ],
       "approvedRequests": [ ... ]
     }
   - Authorization: ROLE_MANAGER

3) GET /api/v1/admin/overlaps
   - Query params (optional): year=2025
   - Returns a list of overlapping requests across employees. Example:
     [
       {
         "date": "2025-12-21",
         "requestsOnDate": [
           { "requestId": "...", "employeeId": "...", "vacationStartDate": "...", "vacationEndDate": "..." },
           ...
         ],
         "count": 4
       },
       ...
     ]
   - This endpoint should scan pending and approved requests and report days where more than one request overlaps. Allow filtering by year.
   - Authorization: ROLE_MANAGER

4) POST /api/v1/admin/requests/{requestId}/decision
   - Body: { "action": "approve" } OR { "action": "reject" }
   - When rejecting:
     - Set status = REJECTED, resolvedBy = managerId, resolvedAt = now.
   - When approving:
     - Check staffing rule (MIN_EMPLOYEES_ON_SITE). If approving would cause staffing violation on any day inside the requested period, return 400 with a detailed message listing offending date(s) and counts (how many would be absent vs allowed).
     - If OK, mark request APPROVED, set resolvedBy and resolvedAt.
   - Authorization: ROLE_MANAGER

General API behavior
- Use standard HTTP status codes: 200, 201, 400, 401, 403, 404 where appropriate.
- Validate inputs: startDate <= endDate. Dates may span years — if allowed, ensure days are counted correctly per calendar year; document the chosen approach in README. If you restrict requests to a single year, validate and return 400 for cross-year requests.
- All endpoints must check authentication and authorization and return appropriate 401/403.

Authentication & Authorization details

- Use JWT Bearer tokens. Candidate may use jjwt or oauth2-resource-server with a Nimbus JWT decoder.
- Token must include:
  - sub claim: employee id (Employee.id)
  - roles claim: array of role strings (e.g., ["ROLE_WORKER"])
- Configure a JWT secret via application property (e.g., app.security.jwt-secret) or use the standard resource server properties if using a JWK endpoint.
- Map roles claim to granted authorities so Spring Security can enforce ROLE_WORKER/ROLE_MANAGER.

Sample development configuration

- Configurable properties (provide sensible defaults in application.yml or properties):
  - app.security.jwt-secret (default: test-secret-key)
  - app.staffing.min-employees-on-site (default: 2)

Seed sample accounts (CommandLineRunner or data.sql recommended)
- Employee A
  - id: 11111111-1111-1111-1111-111111111111
  - name: Alice
  - role: ROLE_WORKER
- Employee B
  - id: 22222222-2222-2222-2222-222222222222
  - name: Bob
  - role: ROLE_WORKER
- Manager M
  - id: 33333333-3333-3333-3333-333333333333
  - name: Carol
  - role: ROLE_MANAGER

Sample JWT payloads (for creating test tokens)
- Worker token payload (Alice):
  {
    "sub": "11111111-1111-1111-1111-111111111111",
    "roles": ["ROLE_WORKER"],
    "exp": <future epoch seconds>
  }
- Manager token payload (Carol):
  {
    "sub": "33333333-3333-3333-3333-333333333333",
    "roles": ["ROLE_MANAGER"],
    "exp": <future epoch seconds>
  }

How to create tokens for local testing
- Option A (recommended, jwt.io):
  - Header: { "alg": "HS256", "typ": "JWT" }
  - Payload as above (sub, roles, exp)
  - Use secret: test-secret-key (or the one set in app.security.jwt-secret)
  - Copy the signed token and use Authorization: Bearer <token>
- Option B: Use any JWT CLI/library to sign HS256 tokens with the configured secret.

Protected endpoints examples (document in README with real tokens)
- Worker listing:
  curl -H "Authorization: Bearer <WORKER_TOKEN>" http://localhost:8080/api/v1/worker/requests
- Manager list:
  curl -H "Authorization: Bearer <MANAGER_TOKEN>" "http://localhost:8080/api/v1/admin/requests?status=pending"
- A worker calling /api/v1/admin/* should receive 403.

Testing requirements

Unit tests (required)
- Write unit tests for core business logic:
  - Remaining-days calculation: ensure approved days are summed correctly for a given year.
  - Request creation validation: cannot create a request if it causes approved days to exceed allowance.
  - Overlap detection: given a set of requests, detect overlapping days and counts.
  - Approval logic enforcing MIN_EMPLOYEES_ON_SITE: test both approving (allowed) and rejecting (disallowed) cases.

Integration tests (recommended)
- Controller tests using MockMvc with sample tokens and an in-memory H2 to validate end-to-end behavior.
- Ensure that authorization rules are enforced (401/403) and manager-only endpoints are secured.

Test tooling
- Use JUnit 5 and Mockito for unit tests.
- Tests should be runnable with mvn test (or gradle test).

Testing expectations
- At least 4–6 unit tests covering:
  - remaining-days calculation,
  - overlap detection,
  - create-request validation,
  - approval staffing rule.
- Additional integration tests are encouraged and count toward bonus.

Validation & error handling
- Apply input validation (e.g., javax.validation annotations) on DTOs.
- Use ControllerAdvice/ExceptionHandlers to return friendly JSON errors with meaningful messages and appropriate HTTP status codes.

Bonus objectives (optional)
- Add pagination to listing endpoints.
- Provide an endpoint for managers to download a CSV of overlapping days.
- Implement a NotificationService interface and a simple console/logging implementation that would “notify” involved parties on approval/rejection (no real email required).
- Add a Dockerfile and docker-compose to run the app.
- Provide end-to-end integration tests that start the Spring context and use generated JWT tokens.

### Evaluation Criteria

- Java & Spring best practices: clear layering (controllers, services, repositories), dependency injection, DTOs, and exception handling.
- Completeness: all required endpoints and behaviors implemented.
- Correctness: business rules (remaining days, staffing constraint, overlap detection) implemented correctly.
- Maintainability: readable, modular code with tests and documentation.
- Testing: adequate unit tests for the specified business logic; integration tests are a plus.
- Documentation: README explains how to run the app, seed data, generate tokens, and exercise APIs.

### CodeSubmit 

Please organize, design, test, and document your code as if it were going into production - then push your changes to the master branch.

Have fun coding! 🚀

The Impact Team