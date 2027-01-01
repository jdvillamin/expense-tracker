# Expense Tracker API

A REST API for tracking personal expenses. Built with Java, Spring Boot, Spring Data JPA and MySQL. The backend provides an HTTP/JSON interface for a future separate frontend application.

## Features

- Create, retrieve, update and delete expenses.
- Categorize expenses using a predefined set of categories.
- Represent monetary values with `BigDecimal`.
- Validate incoming requests using Jakarta Bean Validation.
- Generate expense identifiers and maintain creation and update timestamps.
- Return HTTP 404 when an expense cannot be found.
- Test controller, service and persistence behavior independently.

## Technology stack

| Technology | Role |
| --- | --- |
| Java 17 | Application language |
| Spring Boot 4.1.1 | Application framework (version declared in `pom.xml`) |
| Spring MVC | REST controllers and HTTP handling |
| Spring Data JPA and Hibernate | Object-relational mapping and database access |
| MySQL | Application database |
| Jakarta Bean Validation | Request validation |
| Lombok | Java boilerplate generation |
| Maven | Dependency management and build |
| JUnit 5, Mockito and MockMvc | Automated tests |
| H2 | In-memory database for tests |

## Architecture

The application uses a layered architecture. Spring MVC routes requests to the controller, the service coordinates expense operations, and the repository handles persistence through JPA and Hibernate.

```mermaid
flowchart LR
    Client["HTTP API client"] -->|"HTTP / JSON"| Controller["ExpenseController"]
    Controller -->|"ExpenseService"| Service["ExpenseServiceImpl"]
    Service -->|"CRUD operations"| Repo["ExpenseRepository"]
    Repo -->|"JPA / Hibernate / JDBC"| DB[("MySQL")]
```

See [C4 architecture diagrams](docs/architecture.md) for the system context, container, component and code views.

## Getting started

### Prerequisites

- JDK 17
- A locally accessible MySQL server
- Maven Wrapper (included in the repository)

### Database setup

Create the application database in MySQL.

```sql
CREATE DATABASE IF NOT EXISTS expense_tracker;
```

Use a MySQL user with access to this database. The default datasource URL is `jdbc:mysql://localhost:3306/expense_tracker`. Set your database username and password through environment variables before starting the application.

Linux or WSL:

```bash
export SPRING_DATASOURCE_USERNAME='your_mysql_username'
export SPRING_DATASOURCE_PASSWORD='your_mysql_password'
```

Windows PowerShell:

```powershell
$env:SPRING_DATASOURCE_USERNAME = 'your_mysql_username'
$env:SPRING_DATASOURCE_PASSWORD = 'your_mysql_password'
```

Set `SPRING_DATASOURCE_URL` when using a different database host, port or name. Keep actual database credentials outside committed configuration files.

The current development configuration uses `spring.jpa.hibernate.ddl-auto=update`, so Hibernate manages the schema during application startup.

### Run the application

Linux or WSL:

```bash
./mvnw spring-boot:run
```

Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

With the default web server configuration, the API is available at `http://localhost:8080/api/v1/expenses`.

### Run the tests

Linux or WSL:

```bash
./mvnw test
```

Windows PowerShell:

```powershell
.\mvnw.cmd test
```

The test profile uses an in-memory H2 database with schema creation and removal managed by Hibernate. The service unit tests use Mockito, and the controller slice tests use MockMvc.

| Test class | Coverage |
| --- | --- |
| `ExpenseControllerTest` | HTTP responses, request mapping and validation |
| `ExpenseServiceImplTest` | Business operations and repository interactions |
| `ExpenseRepositoryTest` | Persistence, constraints and timestamps |
| `ExpenseTrackerApplicationTests` | Application context startup |

## API reference

All expense endpoints are under `/api/v1/expenses`.

| Method | Path | Description | Successful response |
| --- | --- | --- | --- |
| POST | `/api/v1/expenses` | Create an expense | 201 Created |
| GET | `/api/v1/expenses` | Retrieve all expenses | 200 OK |
| GET | `/api/v1/expenses/{id}` | Retrieve an expense by ID | 200 OK |
| PUT | `/api/v1/expenses/{id}` | Update all editable expense fields | 200 OK |
| DELETE | `/api/v1/expenses/{id}` | Delete an expense | 204 No Content |

The API returns JSON objects for individual expenses and a JSON array for the expense collection.

### Expense request

Create and update requests accept the same fields. The update endpoint requires all of them.

| Field | Type | Validation |
| --- | --- | --- |
| `description` | String | Required, non-blank, maximum 255 characters |
| `amount` | Decimal | Required, at least 0.01, up to 10 integer digits and 2 decimal places |
| `category` | Enum | Required, one of the supported categories |
| `expenseDate` | ISO date | Required, format `YYYY-MM-DD` |

Supported categories:

```text
FOOD
FAMILY_CONTRIBUTION
ITEMS
TRANSPORTATION
HEALTH
BILLS
LEISURE
```

### Create an expense

```http
POST /api/v1/expenses
Content-Type: application/json
```

```json
{
  "description": "Chicken lunch",
  "amount": 155.00,
  "category": "FOOD",
  "expenseDate": "2026-12-29"
}
```

Expected response shape with illustrative generated values (`201 Created`):

```json
{
  "id": 1,
  "description": "Chicken lunch",
  "amount": 155.00,
  "category": "FOOD",
  "expenseDate": "2026-12-29",
  "createdAt": "2026-12-29T10:00:00Z",
  "updatedAt": "2026-12-29T10:00:00Z"
}
```

The same response fields are used when retrieving or updating an expense. The identifier and audit timestamps are generated by the backend.

A quick way to retrieve the collection:

```bash
curl http://localhost:8080/api/v1/expenses
```

### Error responses

| Status | Condition |
| --- | --- |
| 400 Bad Request | Invalid request data, malformed JSON or an incompatible parameter |
| 404 Not Found | An expense with the requested ID does not exist |

The current global exception handler returns an empty 404 response for missing expenses. Validation failures are handled by Spring MVC.

## Project structure

```text
src/
├── main/
│   ├── java/com/isaac/expensetracker/
│   │   ├── ExpenseTrackerApplication.java
│   │   ├── controller/
│   │   ├── dto/
│   │   ├── exception/
│   │   ├── model/
│   │   ├── repository/
│   │   └── service/
│   │       └── impl/
│   └── resources/
│       ├── application.properties
│       └── application-test.properties
└── test/
    └── java/com/isaac/expensetracker/
        ├── controller/
        ├── repository/
        ├── service/
        └── ExpenseTrackerApplicationTests.java
```

## Development roadmap

The current application supports local personal expense tracking. Planned improvements include structured API errors, filtering and pagination, spending summaries, schema migrations, API documentation, authentication and expense ownership. A separate frontend will consume the API as the application evolves.
