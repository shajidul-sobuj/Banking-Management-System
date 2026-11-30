# Project Report — Banking Management System (Dattapara Bank)

> **Project Stack:** Java 21 (OOP) · Spring Boot 3.4 · Spring Data JPA · H2 File-Based Database · React.js (Vite) · HTML5 · CSS3

---

## Object-Oriented Programming (OOP) Architecture Overview

The backend is designed around the four core pillars of Java Object-Oriented Programming:

1. **Abstraction**
   - `Transactable` interface (`com.bank.bms.model.Transactable`) defines the banking operation contract (`deposit()`, `withdraw()`, `calculateInterest()`, `getAvailableWithdrawalLimit()`).
   - `BankAccount` (`com.bank.bms.model.BankAccount`) is an `abstract` JPA entity encapsulating shared account state and common behavior (`deposit`, status verification, positive-amount validation) while declaring abstract methods (`getAccountType()`, `getAccountPolicyDescription()`).
2. **Inheritance**
   - `SavingsAccount` and `CurrentAccount` extend `BankAccount`.
   - Mapped cleanly to the relational database via JPA `@Inheritance(strategy = InheritanceType.SINGLE_TABLE)` and `@DiscriminatorColumn(name = "account_type")`.
3. **Polymorphism**
   - `BankService` operates on the base `BankAccount` reference. At runtime, calling `account.withdraw(amount)` or `account.calculateInterest()` dynamically dispatches to the concrete subclass:
     - `SavingsAccount` enforces a minimum balance of **BDT 500.00** and calculates **4.50% annual interest**.
     - `CurrentAccount` permits an **overdraft limit up to BDT 10,000.00** (allowing negative balances down to `-10,000.00`) and applies **0.00% interest**.
4. **Encapsulation**
   - All domain attributes (`balance`, `status`, `accountNumber`, `holderName`, etc.) are declared `private`. Balance mutations are only permitted through validated domain methods (`deposit()` and `withdraw()`), preventing inconsistent account states.

---

## 3.1 Frontend Development

The frontend of the **Banking Management System** is built as a responsive Single-Page Application (SPA) designed to provide bank staff and customers with an intuitive interface for managing accounts, executing transactions, reviewing history, and inspecting audit logs.

### Technologies Used & Their Purpose

| Technology | Purpose | How It Is Used in This Project |
| :--- | :--- | :--- |
| **HTML5** | Defines the semantic structure and document skeleton of the web application. | `frontend/index.html` provides the root DOM mounting container (`<div id="root">`), page metadata, viewport configuration for mobile responsiveness, and typography links. Semantic tags (`<header>`, `<nav>`, `<main>`, `<section>`, `<aside>`, `<table>`, `<form>`) are rendered throughout React components for accessibility and clean document hierarchy. |
| **CSS3** | Controls layout, visual hierarchy, color system, responsive breakpoints, and interactive styling. | `frontend/src/index.css` defines CSS Custom Properties (`:root` variables) for consistent theming, CSS Grid and Flexbox layouts (`.stats-grid`, `.tx-layout`, `.form-grid`), status badges (`.badge-savings`, `.badge-current`, `.badge-active`, `.badge-frozen`), modal dialogs, a dark terminal-style audit log viewer, and responsive `@media` queries for tablets and mobile screens. |
| **React.js (v19)** | Component-based JavaScript library for building dynamic, state-driven user interfaces. | The UI is modularized into reusable functional components (`Navbar`, `DashboardStats`, `AccountList`, `AccountModal`, `TransactionPanel`, `TransactionHistory`, `AuditLogViewer`) managed via React Hooks (`useState`, `useEffect`, `useCallback`, `useMemo`). State updates automatically synchronize dashboard KPIs, tables, and alerts immediately after every API call. |
| **Vite (Build Tool)** | Fast frontend development server and production bundler for React.js. | `frontend/vite.config.js` configures React Fast Refresh for rapid development, bundles optimized production assets (`npm run build`), and provides a `/api` development proxy forwarding requests cleanly to the Spring Boot server on `http://localhost:8080`. |

*(Note: While frameworks like Next.js extend React with server-side rendering, this project intentionally uses **React.js with Vite** to keep the frontend lightweight, decoupled as a pure REST client, and straightforward to build and deploy alongside the Spring Boot backend.)*

### Frontend Features Implemented
- **Live Dashboard Metrics:** Displays total deposits balance, total/active accounts, Savings vs. Current OOP breakdown, and total transaction count.
- **Account Management (CRUD UI):** Searchable and filterable table of accounts with modal forms to **Create** new accounts, **Update** customer details or account status (`ACTIVE`/`FROZEN`/`CLOSED`), **Delete** accounts, credit annual **Interest**, and download **TXT/CSV** statements.
- **Transaction Workspace:** Tabbed interface for **Deposit**, **Withdraw**, and **Transfer** with live display of the selected account's polymorphic withdrawal/overdraft limit.
- **Error Feedback Integration:** Structured error responses thrown by Spring Boot's exception handler (such as insufficient balance or frozen account errors) are captured in `frontend/src/api/bankApi.js` and rendered as clear red alert banners.

---

## 3.2 Backend Development

The backend is implemented in **Java 21** using **Spring Boot 3.4**, following a clean layered architecture (**Controller → Service → Repository → Model/Database**) to separate HTTP routing, business logic, file I/O, and data persistence.

### Technologies & Features Implemented

1. **Spring Boot (`spring-boot-starter-web`, `spring-boot-starter-validation`)**
   - Provides an embedded Apache Tomcat server (`port 8080`), auto-configuration, dependency injection, and declarative Bean Validation (`@Valid`, `@NotBlank`, `@Email`, `@DecimalMin`, `@Pattern`) on request DTOs.
2. **REST APIs (`AccountController`, `TransactionController`)**
   - Exposes RESTful JSON endpoints under `/api/accounts` and `/api/transactions` supporting standard HTTP methods (`GET`, `POST`, `PUT`, `DELETE`) and proper HTTP status codes (`200 OK`, `201 Created`, `400 Bad Request`, `403 Forbidden`, `404 Not Found`, `409 Conflict`, `500 Internal Server Error`).
   - CORS is configured via `CorsConfig.java` so the React frontend can communicate securely across ports.
3. **Backend Business Logic & Server-Side Processing (`BankService`)**
   - Generates unique prefixed account numbers (`SAV-XXXXXX`, `CUR-XXXXXX`) and transaction reference codes (`TXN-XXXXXXXX`).
   - Enforces transactional atomicity using `@Transactional` — for example, in a fund transfer, if either the debit or credit fails, both database updates roll back automatically.
   - Delegates deposit, withdrawal, and interest rules polymorphically to `SavingsAccount` and `CurrentAccount`.
4. **Centralized Exception Handling (`GlobalExceptionHandler`)**
   - Uses `@RestControllerAdvice` with dedicated `@ExceptionHandler` methods for custom domain exceptions:
     - `AccountNotFoundException` → `404 Not Found`
     - `InsufficientBalanceException` → `400 Bad Request`
     - `InvalidAmountException` → `400 Bad Request`
     - `AccountFrozenException` → `403 Forbidden`
     - `DuplicateEmailException` → `409 Conflict`
     - `FileOperationException` → `500 Internal Server Error`
     - `MethodArgumentNotValidException` → `400 Bad Request` (field-level validation messages)
   - Every error returns a consistent JSON `ErrorResponse` containing `timestamp`, `status`, `error`, `message`, `path`, and `validationErrors`.
5. **File Handling (`FileHandlingService` using Java NIO `java.nio.file`)**
   - **Persistent Audit Logging:** Every account creation, update, deletion, deposit, withdrawal, transfer, interest credit, and statement export appends a timestamped record to `backend/storage/logs/bank-audit.log` using `Files.writeString(..., StandardOpenOption.APPEND)`. The file is read back via `Files.readAllLines()` and exposed at `GET /api/accounts/audit-logs`.
   - **Statement Generation & Export:** `GET /api/accounts/{id}/statement?format=txt|csv` generates formatted plain-text or CSV account statements using `BufferedWriter`, archives a copy on the server in `backend/storage/statements/`, and streams the file to the browser as a downloadable attachment.

---

## 3.3 Database and Integration

### Database Used
This project uses **H2 Database (File-Based Embedded Relational Mode)** managed through **Spring Data JPA** and **Hibernate ORM**.
- **Connection URL:** `jdbc:h2:file:./data/bankdb;DB_CLOSE_DELAY=-1`
- **Why H2 File-Based DB:** It provides full SQL relational capabilities (primary keys, foreign keys, unique constraints, ACID transactions) while storing data persistently on disk (`backend/data/bankdb.mv.db`) with zero external database server installation required. An interactive **H2 Web Console** is also enabled at `http://localhost:8080/h2-console` for inspecting tables and running SQL queries directly.
- **Schema Design:**
  - `bank_accounts`: Stores both `SavingsAccount` and `CurrentAccount` records in a single inheritance table distinguished by the `account_type` discriminator column (`SAVINGS` or `CURRENT`), with unique constraints on `account_number` and `email`.
  - `transactions`: Stores every financial movement with a `Many-to-One` foreign key (`account_id`) referencing `bank_accounts(id)`, plus `reference_code`, `type`, `amount`, `balance_after`, `counterparty_account`, `description`, and `timestamp`. Deleting a `BankAccount` cascades (`CascadeType.ALL`) to remove its associated transaction records cleanly.

### How Frontend, Backend, and Database Communicate

```text
+-----------------------+       HTTP / JSON (REST API)        +---------------------------+
|   React.js Frontend   |  <------------------------------->  |   Spring Boot Backend     |
|  (HTML5 + CSS3 + JS)  |     GET / POST / PUT / DELETE       |  Controllers -> Services  |
|  http://localhost:5173|       (fetch + Vite /api proxy)     |  http://localhost:8080    |
+-----------------------+                                     +-------------+-------------+
                                                                            |
                                                       +--------------------+--------------------+
                                                       |                                         |
                                           Spring Data JPA / JDBC                    Java NIO File I/O
                                                       v                                         v
                                       +-------------------------------+         +-------------------------------+
                                       |  H2 File-Based Relational DB  |         |    Local File System Storage  |
                                       |   (backend/data/bankdb.mv.db) |         |  logs/bank-audit.log &        |
                                       |  Tables: bank_accounts,       |         |  statements/*.txt, *.csv      |
                                       |          transactions         |         +-------------------------------+
                                       +-------------------------------+
```

1. **User Action (Frontend):** A user interacts with a React component (e.g., clicks **Create Account** or **Confirm Withdrawal**).
2. **HTTP Request:** `frontend/src/api/bankApi.js` sends an asynchronous `fetch()` HTTP request with a JSON body to `/api/...`, which Vite proxies to Spring Boot on port `8080`.
3. **Controller & Validation:** The Spring Boot `@RestController` deserializes the JSON into a Java Record DTO and validates it with `@Valid`.
4. **Service, OOP & Persistence:** `BankService` executes OOP domain logic (`SavingsAccount`/`CurrentAccount`), persists changes via Spring Data JPA repositories (`BankAccountRepository`, `TransactionRepository`) into H2 via Hibernate SQL statements, and logs the event to disk via `FileHandlingService`.
5. **HTTP Response & UI Update:** Spring Boot serializes the resulting DTO (or structured `ErrorResponse` on exception) back to JSON. React updates its state and re-renders the dashboard, tables, and alerts without reloading the page.

### CRUD Data Lifecycle (Store, Retrieve, Update, Delete)

| Operation | HTTP Endpoint | Backend & Database Flow |
| :--- | :--- | :--- |
| **Create (Store)** | `POST /api/accounts` | Validates input & email uniqueness → instantiates `SavingsAccount` or `CurrentAccount` → `accountRepository.save()` executes SQL `INSERT` into `bank_accounts` (and opening `INSERT` into `transactions`) → appends `ACCOUNT_CREATED` to `bank-audit.log`. |
| **Retrieve (Read)** | `GET /api/accounts`, `GET /api/accounts/{id}`, `GET /api/transactions` | Queries H2 through Spring Data JPA (`findAllByOrderByCreatedAtDesc()`, `findById()`, `findByAccountIdOrderByTimestampDesc()`), Hibernate executes SQL `SELECT` queries and maps rows back into polymorphic `BankAccount` / `Transaction` objects → converts to JSON DTOs. |
| **Update** | `PUT /api/accounts/{id}`, `POST /api/transactions/*`, `POST /api/accounts/{id}/apply-interest` | Loads the existing entity from H2 → updates fields (`holderName`, `email`, `phone`, `status`) or mutates `balance` via polymorphic `deposit()`/`withdraw()` → `accountRepository.save()` executes SQL `UPDATE` within a `@Transactional` boundary → records audit log. |
| **Delete** | `DELETE /api/accounts/{id}` | Verifies account exists (throws `AccountNotFoundException` if missing) → `accountRepository.delete(account)` executes SQL `DELETE` on `bank_accounts` and cascades deletion to linked `transactions` → records `ACCOUNT_DELETED` in `bank-audit.log`. |
