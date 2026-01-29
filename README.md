
# Employee Vacation Processing System (EVPS) ![Testing](https://img.shields.io/badge/phase-testing-blueviolet)

EVPS is a Spring Boot-based HTTP API designed to manage employee vacation requests efficiently. It features JWT-based authentication and Role-Based Access Control (RBAC) to ensure secure interactions between workers and managers.

## Key Features
- Workers submitting and viewing their vacation requests and remaining vacation balance.
- Managers viewing all requests, per-employee summaries, overlapping requests, and approving/rejecting requests.
- JWT authentication and authorization with two roles: ROLE_WORKER and ROLE_MANAGER.

## Business Rules & Constraints
- Vacation Allowance: Each worker has a default yearly allowance of 30 days.
- Inclusive Dates: Requests are inclusive of start and end dates, counting all calendar days (including weekends). 
- Validation:
  - startDate must be less than or equal to endDate. 
  - Workers cannot create requests that exceed their remaining annual allowance. 
- Staffing Rule: A manager cannot approve a request if it results in fewer than MIN_EMPLOYEES_ON_SITE (default: 2) being present on any day of the requested period.
- Request Statuses: PENDING, APPROVED, REJECTED.
- Time Standard: ISO 8601 (UTC) for timestamps and LocalDate for vacation dates.

## Project Structure
        .
        ├── .github/                # CI/CD Workflows
        ├── Dockerfile              # Docker image definition
        ├── docker-compose.yml      # Orchestration for app and database
        ├── pom.xml                 # Maven dependencies
        ├── src/
        │     ├── main/
        │     │      └── java/.../vacation/
        │     │              ├── config/         # Oath2 Security & DB Seeding (Alice, Bob, Carol)
        │     │              ├── controller/     # REST Endpoints
        │     │              ├── dto/            # Request/Response Data Transfer Objects
        │     │              ├── exception/      # Global error handling (@ControllerAdvice)
        │     │              ├── model/          # JPA Entities
        │     │              ├── repository/     # Data Access Layer
        │     │              └── service/        # Business logic & Staffing rules
        │     └── resources
        │            └── application.properties
        └── test
              ├── java/                          # Integration (MockMvc & SpringBootTest) & Unit (Mockito) tests
              └── postman/Vacation.postman_collection.json   # Bearing token protected endpoints

## Prerequisites
1. Java 17 or higher
1. Maven 3.6 or higher (Download and Extract, Go to the [Official Maven Download Page](https://maven.apache.org/download.cgi))
1. Docker and Docker Compose (for running in Docker, [Install Docer](https://www.docker.com/))
1. Git (for cloning the repository)
2. Postman (for API testing, Download the Installer: Go to the [Postman Download Page](https://www.postman.com/downloads/))
5. IDE such as IntelliJ IDEA or Eclipse (for development, Download IntelliJ IDEA: Go to the [IntelliJ Download Page](https://www.jetbrains.com/idea/download/))
6. H2 Database Console (for database inspection, included in the project for convenience)
8. JWT.io (for creating and decoding JWT tokens)

## Base URL: /api/v1 (Required in [Base path](docs/requirement.md) for details):
- Set server.servlet.context-path=/api/v1 in application.properties. It is a common architectural pattern in Spring Boot.

## Authentication & Authorization (See [Authentication & Authorization (summary)](docs/requirement.md) for details):
- In SecurityFilterChain bean, configure JWT authentication and authorization rules to estrict paths starting with /api/v1/worker/** to users with ROLE_WORKER and paths starting with /api/v1/admin/** to users with ROLE_MANAGER.
- Use JwtAuthenticationConverter to extract roles from Oath2 JWT claims and map them to GrantedAuthority objects.

## General API behavior (See [General API behavior](docs/requirement.md) for details))
- Use @ControllerAdvice for global exception handling.
- Restrict requests to a single year, validate and return 400 for cross-year requests.

## Data Model (See [Data mode (reuired)](docs/requirement.md) for details):
![EVPS-Data-Model-Diagram.png](docs/EVPS-Data-Model-Diagram.png)
- Employee: Represents an employee with fields like id, name, role, and remainingVacationDays.
- VacationRequest: Represents a vacation request with fields like id, employeeId, startDate,

## Build EVPS Application
1. Clone the repository
2. Navigate to the project directory
3. Run the following command to build the application:
4. ```bash
    mvn clean install
    ```
## Run EVPS Application Locally
1. After building the application, run the following command to start the application locally:
2. ```bash
    mvn spring-boot:run
    ```
3. The application will start on [Site Health](http://localhost:8080/actuator/health).
4. You can access the H2 database console at [H2 Database](http://localhost:8080/h2-console) (JDBC URL: `jdbc:h2:mem:testdb`, User Name: `sa`, Password: leave blank).
5. Use the provided JWT tokens for testing the endpoints.

## Run EVPS Application in Docker
1. Install [Docker Desktop](https://www.docker.com/products/docker-desktop/)
1. Run the Docker Desktop application
1. Run EVPS application
```bash
   docker-compose up --build -d
```
1. Terminate EVPS application

```bash
   docker-compose down
```

## Run Application in IntelliJ IDEA
1. Open the project in IntelliJ IDEA.
2. From the 'Project Structure' menu option, ensure that the Project SDK is set to Java 17 or higher.
3. From the 'Settings' menu option, ensure that the Maven settings point to the correct Maven installation. For example, if you installed Maven in `C:\Program Files\apache-maven-3.9.12`, set the Maven home directory to that path; or pre-installed Bundled (Maven 3).
4. Add Maven dependencies by right-clicking on the `pom.xml` file and selecting "Add as Maven Project" if not already done.
5. Run/Debug application:
   1. Open the `VacationApplication` class located in the `com.example.vacation` package.
   2. Right-click on the `VacationApplication` class and select "Run 'VacationApplication'".
   3. The application will start on `http://localhost:8080`.
   
## Configuration Environment Variables
1. The application can be configured via environment variables or by modifying the `application.properties` file located in the `src/main/resources` directory.
Key configuration properties include:
   - `app.security.jwt-secret`: The secret key used for signing JWT tokens. Ensure this is at least 32 characters long for HS256 algorithm.
   - `app.staffing.min-employees-on-site`: Minimum number of employees required on-site for vacation approvals.
1. ensure you make the corresponding updates in your docker-compose.yml or your system environment before launching the application using docker.

## Encode JWT Tokens
1. JWT tokens can be created using [JWT.io](https://jwt.io/).
   - Header: { "alg": "HS256", "typ": "JWT" }
   - Payload as above (sub, roles, exp)
   - Use secret: test-vacation-secret-key-at-least-32-characters-long-for-hs256 (or the one set in app.security.jwt-secret)
   - Copy the signed token and use Authorization: Bearer
1. Samples:
   1. Employee A Token (ROLE_WORKER) - WORKER_TOKEN_ALICE:
      - Alice: {  "sub": "11111111-1111-1111-1111-111111111111",  "name": "Alice",  "roles": [ "ROLE_WORKER" ],  "iat": 1737060000,  "exp": 1799999999 }
      - eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMTExMTExMS0xMTExLTExMTEtMTExMS0xMTExMTExMTExMTEiLCJuYW1lIjoiQWxpY2UiLCJyb2xlcyI6WyJST0xFX1dPUktFUiJdLCJpYXQiOjE3MzcwNjAwMDAsImV4cCI6MTc5OTk5OTk5OX0.rEDtcMbGwTyj_B6kKq7OndyZlU0clPVXccFAnBHHpqQ
   1. Employee B Token (ROLE_WORKER) - WORKER_TOKEN_BOB:
      - Bob: { "sub": "22222222-2222-2222-2222-222222222222",  "name": "Bob",  "roles": [    "ROLE_WORKER"  ],  "iat": 1737060000,  "exp": 1799999999 }
      - eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIyMjIyMjIyMi0yMjIyLTIyMjItMjIyMi0yMjIyMjIyMjIyMjIiLCJuYW1lIjoiQm9iIiwicm9sZXMiOlsiUk9MRV9XT1JLRVIiXSwiaWF0IjoxNzM3MDYwMDAwLCJleHAiOjE3OTk5OTk5OTl9.FvwVKmpykkxjAJ0vSVIAd_aN-EjF_k6OHrhhZqKXtTQ
   1. Manager Token (ROLE_MANAGER) - MANAGER_TOKEN_CAROL:
       - Carol: {  "sub": "33333333-3333-3333-3333-333333333333", "name": "Carol",  "roles": [    "ROLE_MANAGER"  ],  "iat": 1737060000,  "exp": 1799999999 }
       - eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIzMzMzMzMzMy0zMzMzLTMzMzMtMzMzMy0zMzMzMzMzMzMzMzMiLCJuYW1lIjoiQ2Fyb2wiLCJyb2xlcyI6WyJST0xFX01BTkFHRVIiXSwiaWF0IjoxNzM3MDYwMDAwLCJleHAiOjE3OTk5OTk5OTl9.Abk7OwmeopUQccBZqBJGP_MW9cof7d3KzJH4z1f0cMc
       - ![Created-JWT-Tokens-on-JWT.IO.png](docs/Created-JWT-Tokens-on-JWT.IO.png)

## Tests

### Endpoints ( See each Endpoint's description in [Worker routes and Manager routes](docs/requirement.md) )
Apply JWT authentication and authorization on all endpoints.

| URL                                                                                     | Method | Description                                        |
|-----------------------------------------------------------------------------------------|--------|----------------------------------------------------|
| **Worker**                                                                              | ---    | ---                                                |
| localhost:8080/api/v1/worker/requests                                                   | GET    | Get the Vacation Requests of an employee           |
| localhost:8080/api/v1/worker/remaining-days                                             | GET    | Remaining Days of an employee                      |
| localhost:8080/api/v1/worker/requests/{requestId}	                                      | GET    | Request By Request Id                              |
| localhost:8080/api/v1/worker/requests                                                   | POST   | Create Request for an employee                     |
| **Admin**                                                                               | ---    | ---                                                |
| localhost:8080/api/v1/admin/requests                                                    | GET    | Get the Vacation Requests by Status                |
| localhost:8080/api/v1/admin/employees/{employeeId}/overview                             | GET    | An employee's vacation summary                     |
| localhost:8080/api/v1/admin/overlaps                                                    | GET    | Overlapping Requests on each day                   |
| localhost:8080/api/v1/admin/overlaps/download                                           | GET    | Get CSV format Overlapping Requests on each day    |
| localhost:8080/api/v1/admin/requests/{requestId}/decision                               | POST   | Manager approves/rejects/pends a vacation  request |

### Postman
1. We maintain a [postman collection](src/test/postman/Vacation.postman_collection.json).
2. Import the collection into Postman.
3. Set up environment variables for the API base URL and authentication tokens.
4. Run the requests in the collection to test the API endpoints.
5. Verify the responses to ensure the API behaves as expected.
6. You can also automate these tests using Postman's Collection Runner or Newman CLI tool.
7. Example Screenshots:
![postman.png](docs/postman.png)

###  Protected endpoints examples with curl commands
- Worker listing: curl -H "Authorization: Bearer <WORKER_TOKEN_ALICE>" http://localhost:8080/api/v1/worker/requests
- Manager list: curl -H "Authorization: Bearer <MANAGER_TOKEN_CAROL>" "http://localhost:8080/api/v1/admin/requests?status=pending"
- A worker calling /api/v1/admin/* should receive 403.

## Unit Tests (Service Tests using Mockito) and Integration Tests (Endpoint Tests using MockMvc & SpringBootTest & H2 Database)
1. Run the following command to execute unit and integration tests:
```bash
   mvn test
```
1. Review the test results in the console output or in the generated reports located in the `target/surefire-reports` directory.
1. Ensure all tests pass successfully to confirm the application's functionality.
   1. You can also run specific test classes or methods using Maven's `-Dtest` option. For example:
      ```bash
      mvn test "-Dtest=com.example.vacation.service.UnitTest#testStaffingRuleDisallowsApproval"
      ```
      ```bash
      mvn test "-Dtest=com.example.vacation.controller.IntegrationTest#testCreateVacationRequest"

## Update Application Version
1. To update the application version, run the following Maven command:
```bash
   mvn versions:set -DartifactId=*  -DgroupId=*
```
## Accessing H2 Database Console
1. The application uses an in-memory H2 database for development and testing purposes.
2. To access the H2 database console, open your web browser and navigate to:
   http://localhost:8080/api/v1/h2-console
3. Use the following credentials to log in:
   - JDBC URL: `jdbc:h2:mem:testdb`
   - User Name: `sa`
   - Password: (leave blank)
4. Once logged in, you can execute SQL queries to inspect or manipulate the database as needed.
5. Note: The H2 console is only available when the application is running in development mode.
6. Ensure to disable or secure the H2 console in production environments for security reasons.
7. Screenshots: 
<p>
  <img src="docs/h2-console-1.png" width="20%" />
  <img src="docs/h2-console-2.png" width="70%" />
</p>

## Bonus Objectives
| Objective                                                |  Status  |
|:---------------------------------------------------------|:--------:| 
| Pagination (Add to listing endpoints)                    |    No    | 
| CSV Export (Download overlapping days)                   |   Yes    | 
| NotificationService (Interface + Console implementation) |   Yes    | 
| Dockerization (Dockerfile & docker-compose)              |   Yes    |               
| E2E Integration Tests (Spring context + JWT tokens)      |   Yes    |    


## Future Improvement
1. CI/CD Tools (e.g., Jenkins, GitHub Actions)
1. API Documentation (e.g., Swagger/OpenAPI)
1. Manage Employee and Vacation data in one-to-many relationship (Done via JPA), so that when an Employee is deleted, all associated VacationRequests are also removed; when requesting a vacation, the Employee name is fetched from the Employee entity instead of being passed in the request.
1. OpenAPI Specification and Auto-generated Class Stubs ( using openapi-generator-maven-plugin )
1. Add Vunlnerability Scanning (e.g., Trivy in GitHub Actions)
1. Add Code Coverage Tool (e.g., JaCoCo) 

  