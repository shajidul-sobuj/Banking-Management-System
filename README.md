# Dattapara Bank — Banking Management System

A full-stack **Banking Management System** built to demonstrate **Java Object-Oriented Programming (OOP)** principles, **Spring Boot REST APIs**, **CRUD operations**, **Global Exception Handling**, **Java File Handling**, **H2 File-Based Database integration**, and a modern **React.js (Vite + HTML5 + CSS3)** web frontend.

---

## Project Structure

```text
OOP_Project/
├── backend/                  # Java 21 + Spring Boot 3.4 + Spring Data JPA + H2
│   ├── pom.xml
│   └── src/main/java/com/bank/bms/
│       ├── config/           # CORS configuration & sample data seeder
│       ├── controller/       # REST API endpoints (/api/accounts, /api/transactions)
│       ├── dto/              # Immutable Java Record request/response DTOs
│       ├── exception/        # Custom exceptions + @RestControllerAdvice GlobalExceptionHandler
│       ├── model/            # Transactable interface, abstract BankAccount, SavingsAccount, CurrentAccount, Transaction
│       ├── repository/       # Spring Data JPA repositories
│       └── service/          # BankService (CRUD & business logic) + FileHandlingService (audit logs & statement export)
├── frontend/                 # React.js + Vite + HTML5 + CSS3
│   ├── index.html
│   └── src/
│       ├── api/bankApi.js    # Centralized REST client
│       ├── components/       # Modular UI components
│       ├── App.jsx
│       └── index.css
├── PROJECT_REPORT.md         # Ready-to-use report documentation (Sections 3.1, 3.2, 3.3 + OOP overview)
└── README.md
```

---

## Prerequisites

- **Java JDK 21** (`java -version`)
- **Apache Maven 3.8+** (`mvn -v`)
- **Node.js 18+ & npm** (`node -v`, `npm -v`)

---

## How to Run the Project

### 1. Start the Spring Boot Backend (Port `8080`)

```bash
cd backend
mvn spring-boot:run
```

- Backend API runs at: `http://localhost:8080/api`
- H2 Database Web Console: `http://localhost:8080/h2-console`
  - **JDBC URL:** `jdbc:h2:file:./data/bankdb;DB_CLOSE_DELAY=-1`
  - **User Name:** `sa`
  - **Password:** *(leave blank)*
- Sample accounts are automatically seeded on first launch.

### 2. Start the React.js Frontend (Port `5173`)

Open a second terminal:

```bash
cd frontend
npm install
npm run dev
```

- Open the web app in your browser at: `http://localhost:5173`

### 3. Run Automated Backend Tests

```bash
cd backend
mvn test
```

---

## Demo Login Credentials

| Role | Email | Password | Access |
| :--- | :--- | :--- | :--- |
| **Admin** | `admin@dattaparabank.com` | `admin123` | Full bank management (all accounts, freeze/delete, credit interest, audit logs) |
| **Customer** | `tanvir.ahmed@example.com` | `user123` | Personal accounts, deposit, withdraw, transfer, statement export |
| **Customer** | `nusrat.jahan@example.com` | `user123` | Personal Current account with overdraft |

*(New customers can also sign up directly via the **Register Customer** tab.)*

---

## REST API Endpoints Summary

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/accounts` | Create a new `SAVINGS` or `CURRENT` bank account |
| `GET` | `/api/accounts` | List all bank accounts |
| `GET` | `/api/accounts/{id}` | Retrieve a single account by ID |
| `PUT` | `/api/accounts/{id}` | Update account holder details or status (`ACTIVE`, `FROZEN`, `CLOSED`) |
| `DELETE` | `/api/accounts/{id}` | Delete an account and its transactions |
| `POST` | `/api/accounts/{id}/apply-interest` | Credit polymorphic annual interest (4.5% for Savings) |
| `GET` | `/api/accounts/{id}/statement?format=txt\|csv` | Generate, archive on disk, and download statement file |
| `GET` | `/api/accounts/summary` | Get dashboard statistics |
| `GET` | `/api/accounts/audit-logs` | Read server-side audit log file (`storage/logs/bank-audit.log`) |
| `GET` | `/api/transactions` | List all transactions |
| `POST` | `/api/transactions/deposit` | Deposit funds into an account |
| `POST` | `/api/transactions/withdraw` | Withdraw funds (enforces Savings min balance or Current overdraft) |
| `POST` | `/api/transactions/transfer` | Transfer funds atomically between two accounts |

---

## Free Cloud Deployment (Render + Vercel)

### Step 1: Deploy Backend on Render.com (Free Tier)
1. Go to [render.com](https://render.com) → **New +** → **Web Service** (or **Blueprint** using `render.yaml`).
2. Connect this GitHub repository: `shajidul-sobuj/Banking-Management-System`.
3. Configure:
   - **Root Directory:** `backend`
   - **Runtime:** `Docker`
   - **Instance Type:** `Free`
   - **Health Check Path:** `/api/health`
4. Click **Deploy Web Service** and copy your live backend URL (e.g., `https://nexusbank-backend.onrender.com`).

### Step 2: Deploy Frontend on Vercel (Free Tier)
1. Go to [vercel.com](https://vercel.com) → **Add New...** → **Project**.
2. Import `shajidul-sobuj/Banking-Management-System`.
3. Configure:
   - **Root Directory:** `frontend`
   - **Framework Preset:** `Vite`
   - **Environment Variables:**
     - Name: `VITE_API_URL`
     - Value: `https://your-backend-name.onrender.com` *(paste your Render URL from Step 1)*
4. Click **Deploy**! CORS for `https://*.vercel.app` is already pre-configured in `CorsConfig.java`.
