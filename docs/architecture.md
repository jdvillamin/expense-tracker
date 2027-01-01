# Expense Tracker Architecture

This document describes the current backend using the four levels of the C4 architecture model. Each view zooms into the preceding one, from the system and its users to the Java code. The diagrams use Mermaid and can be maintained alongside the source code.

| Level | Scope | Question |
| --- | --- | --- |
| 1. System context | Complete expense tracker | Who uses the system and how? |
| 2. Containers | Backend application and database | What runs the system and how do the parts communicate? |
| 3. Components | Spring Boot backend internals | Which parts implement the API? |
| 4. Code | Expense service and its collaborators | How are the Java types related? |

## Level 1 — System Context

The expense tracker is a personal expense management system. Its user currently interacts with the backend through an external HTTP client such as Postman.

```mermaid
flowchart LR
    User["Expense tracker user<br/>[Person]<br/>Records and maintains personal expenses"]
    Client["HTTP API client<br/>[External software system]<br/>Postman or another REST client"]
    System["Expense Tracker<br/>[Software system]<br/>Manages personal expense records"]

    User -->|"Creates, views, edits and deletes expenses"| Client
    Client -->|"Sends requests and receives responses<br/>HTTP / JSON"| System

    classDef person fill:#08427b,stroke:#052e56,color:#fff;
    classDef system fill:#1168bd,stroke:#0b5197,color:#fff;
    classDef external fill:#64748b,stroke:#475569,color:#fff;
    class User person;
    class System system;
    class Client external;
```

A separate frontend is planned. Once implemented, it will serve as another client of the Expense Tracker HTTP API.

## Level 2 — Container Diagram

The Expense Tracker system consists of two independently running containers in the C4 sense. These are the Spring Boot application and the MySQL database.

```mermaid
flowchart LR
    User["Expense tracker user<br/>[Person]"]
    Client["HTTP API client<br/>[External software system]"]

    subgraph ExpenseTracker["Expense Tracker [Software system]"]
        direction LR
        API["Expense Tracker API<br/>[Container: Java 17, Spring Boot]<br/>Validates requests and manages expenses"]
        Database[("Expense database<br/>[Container: MySQL]<br/>Stores expense records")]
        API -->|"Reads and writes expense data<br/>JPA / Hibernate / JDBC"| Database
    end

    User -->|"Uses"| Client
    Client -->|"Invokes versioned REST endpoints<br/>HTTP / JSON"| API

    classDef person fill:#08427b,stroke:#052e56,color:#fff;
    classDef external fill:#64748b,stroke:#475569,color:#fff;
    classDef container fill:#438dd5,stroke:#2874b7,color:#fff;
    class User person;
    class Client external;
    class API,Database container;
    style ExpenseTracker fill:transparent,stroke:#64748b,stroke-width:2px,stroke-dasharray:5 5
```

| Container | Responsibility |
| --- | --- |
| Expense Tracker API | Exposes versioned REST endpoints, handles validation, performs expense operations and returns HTTP responses and problem details. |
| Expense database | Stores expense information in the `expenses` table. |

The MySQL database is accessed through JPA, Hibernate and the MySQL JDBC driver. Automated persistence tests use H2 under the test profile.

A C4 container represents a running application or a data store and can be deployed in many ways, including directly on a local machine.

## Level 3 — Component Diagram

The component view zooms into the Expense Tracker API container. It shows the major application components and the Spring framework infrastructure supporting them.

```mermaid
flowchart TB
    Client["HTTP API client<br/>[External software system]"]

    subgraph API["Expense Tracker API [Container: Spring Boot]"]
        direction TB
        MVC["Spring MVC infrastructure<br/>[Component: Spring MVC, Jackson, Bean Validation]<br/>Routes requests, validates DTOs and renders problem details"]
        Controller["Expense controller<br/>[Component: ExpenseController]<br/>Maps versioned REST endpoints and HTTP responses"]
        Service["Expense service<br/>[Component: ExpenseServiceImpl]<br/>Implements expense operations and maps DTOs"]
        Repository["Expense repository<br/>[Component: ExpenseRepository]<br/>Provides CRUD data access"]
        Persistence["Persistence infrastructure<br/>[Component: Spring Data JPA, Hibernate]<br/>Manages entities and executes persistence operations"]
        Handler["Global exception handler<br/>[Component: GlobalExceptionHandler]<br/>Builds 404 problem details for missing expenses"]

        MVC -->|"Invokes mapped methods"| Controller
        MVC -->|"Resolves ExpenseNotFoundException"| Handler
        Controller -->|"Calls ExpenseService"| Service
        Service -->|"Uses"| Repository
        Repository -->|"Delegates CRUD operations"| Persistence
    end

    Database[("Expense database<br/>[Container: MySQL]")]
    Client -->|"HTTP / JSON"| MVC
    Persistence -->|"SQL over JDBC"| Database

    classDef external fill:#64748b,stroke:#475569,color:#fff;
    classDef component fill:#d9eaff,stroke:#438dd5,color:#172554;
    classDef infrastructure fill:#e2e8f0,stroke:#94a3b8,color:#1e293b;
    classDef container fill:#438dd5,stroke:#2874b7,color:#fff;
    class Client external;
    class Controller,Service,Repository,Handler component;
    class MVC,Persistence infrastructure;
    class Database container;
    style API fill:transparent,stroke:#64748b,stroke-width:2px,stroke-dasharray:5 5
```

### Component responsibilities

| Component | Responsibilities |
| --- | --- |
| Spring MVC infrastructure | HTTP routing, JSON serialization and deserialization, request validation, exception resolution and built-in problem detail responses |
| Expense controller | Defines the five expense endpoints under `/api/v1/expenses` and maps successful outcomes to HTTP responses, including the creation `Location` header |
| Expense service | Implements creation, retrieval, update and deletion logic, and maps expense entities to response DTOs |
| Expense repository | Provides Spring Data JPA CRUD operations for the expense entity |
| Persistence infrastructure | Maintains the persistence context, manages JPA operations and communicates with MySQL |
| Global exception handler | Converts `ExpenseNotFoundException` into a `ProblemDetail` with HTTP 404 and the title `Expense Not Found` |

In a successful update request, the service executes inside a transaction, updates the managed expense entity and calls `flush()` before constructing the response. Missing expenses produce an `ExpenseNotFoundException`, which propagates to Spring MVC's exception-resolution mechanism. The global exception handler converts it into a `ProblemDetail` response. With `spring.mvc.problemdetails.enabled=true`, Spring MVC also produces problem details for built-in request errors such as validation failures and unreadable JSON. Error responses use `application/problem+json`.

For successful creation, the controller returns `201 Created` with the expense response and a `Location` header pointing to `/api/v1/expenses/{id}`. Collection retrieval returns `200 OK` with a JSON array, including an empty array when no expenses exist. Deletion returns `204 No Content` with an empty body.

## Level 4 — Code Diagram

The code view focuses on the expense service component and the Java types with which it interacts. The diagram includes the service's contract, controller, persistence interface, DTOs, entity and custom exception.

```mermaid
classDiagram
    direction TB

    class ExpenseController {
        -ExpenseService expenseService
        +createExpense(request)
        +getAllExpenses()
        +getExpenseById(id)
        +updateExpense(id, request)
        +deleteExpense(id)
    }

    class ExpenseService {
        <<interface>>
        +createExpense(CreateExpenseRequest request) ExpenseResponse
        +getAllExpenses() List~ExpenseResponse~
        +getExpenseById(Long id) ExpenseResponse
        +updateExpense(Long id, UpdateExpenseRequest request) ExpenseResponse
        +deleteExpense(Long id) void
    }

    class ExpenseServiceImpl {
        -ExpenseRepository expenseRepository
        +createExpense(CreateExpenseRequest request) ExpenseResponse
        +getAllExpenses() List~ExpenseResponse~
        +getExpenseById(Long id) ExpenseResponse
        +updateExpense(Long id, UpdateExpenseRequest request) ExpenseResponse
        +deleteExpense(Long id) void
        -buildResponse(Expense expense) ExpenseResponse
    }

    class ExpenseRepository {
        <<interface>>
    }

    class JpaRepository {
        <<interface>>
    }

    class Expense {
        -Long id
        -String description
        -BigDecimal amount
        -ExpenseCategory category
        -LocalDate expenseDate
        -Instant createdAt
        -Instant updatedAt
    }

    class ExpenseCategory {
        <<enumeration>>
        FOOD
        FAMILY_CONTRIBUTION
        ITEMS
        TRANSPORTATION
        HEALTH
        BILLS
        LEISURE
    }

    class CreateExpenseRequest {
        -String description
        -BigDecimal amount
        -ExpenseCategory category
        -LocalDate expenseDate
    }

    class UpdateExpenseRequest {
        -String description
        -BigDecimal amount
        -ExpenseCategory category
        -LocalDate expenseDate
    }

    class ExpenseResponse {
        -Long id
        -String description
        -BigDecimal amount
        -ExpenseCategory category
        -LocalDate expenseDate
        -Instant createdAt
        -Instant updatedAt
    }

    class ExpenseNotFoundException

    class GlobalExceptionHandler {
        +handleExpenseNotFound(ExpenseNotFoundException ex) ProblemDetail
    }

    class ProblemDetail

    ExpenseController --> ExpenseService : constructor dependency
    ExpenseService <|.. ExpenseServiceImpl : implements
    ExpenseServiceImpl --> ExpenseRepository : constructor dependency
    JpaRepository <|-- ExpenseRepository : extends
    ExpenseRepository ..> Expense : persists

    ExpenseServiceImpl ..> CreateExpenseRequest : accepts
    ExpenseServiceImpl ..> UpdateExpenseRequest : accepts
    ExpenseServiceImpl ..> Expense : constructs and updates
    ExpenseServiceImpl ..> ExpenseResponse : returns
    ExpenseServiceImpl ..> ExpenseNotFoundException : throws

    Expense --> ExpenseCategory : categorizes
    GlobalExceptionHandler ..> ExpenseNotFoundException : handles
    GlobalExceptionHandler ..> ProblemDetail : returns
```

### Design notes

- `ExpenseService` declares the service contract and `ExpenseServiceImpl` implements it.
- The controller and service receive their required collaborators through constructor injection.
- `ExpenseRepository` extends `JpaRepository<Expense, Long>`. Spring Data JPA supplies the CRUD implementation.
- The request DTOs define the fields and validation constraints of create and update requests.
- `Expense` maps to the `expenses` table. Its data types and database constraints preserve the shape of persistent expense records.
- `ExpenseResponse` is the returned API representation, constructed by the service.
- `ExpenseNotFoundException` extends Java's `RuntimeException`. The global exception handler returns Spring's `ProblemDetail` with HTTP 404, the title `Expense Not Found` and the exception message as its detail.
- `ExpenseController` maps successful responses to HTTP status codes and supplies the resource URI in the `Location` header on creation.

The code view omits Lombok-generated accessors and constructors for readability. See the Java source for the complete class definitions.
