# Employee Leave Management System (ELMS)

A complete, responsive, role-based full-stack web application built with **HTML5 / CSS3 / JavaScript / Bootstrap 5**, **Java 17 / Spring Boot 3 / Spring Data JPA / Spring Security (JWT)**, and **MySQL**, ready for deployment to **Microsoft Azure** (Static Web Apps + App Service + Azure Database for MySQL Flexible Server).

---

## Architecture

```
Browser
  -> Azure Static Web Apps (frontend/)
  -> HTTPS REST API with JWT Bearer Auth
  -> Azure App Service - Linux Java 17 (backend/)
  -> TLS JDBC Connection
  -> Azure Database for MySQL Flexible Server (employee_leave_db)
```

---

## Demo Login Accounts

Created automatically on first startup by `DataInitializer.java` (when `app.seed-demo-data=true` and the database is empty):

| Role | Email | Password |
|---|---|---|
| **Admin** | `admin@elms.com` | `Admin@123` |
| **Manager** | `manager@elms.com` | `Manager@123` |
| **Employee** | `john@elms.com` | `Employee@123` |
| **Employee** | `priya@elms.com` | `Employee@123` |

---

## Project Structure

```
EmployeeLeaveManagement/
├── frontend/
│   ├── css/style.css
│   ├── js/ (config.js, api.js, auth.js, layout.js, leave.js, dashboard.js)
│   ├── staticwebapp.config.json
│   └── *.html (index, login, register, dashboards, apply-leave, leave-list,
│               leave-balance, calendar, employees, departments, leave-types,
│               reports, settings)
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/employeeleave/ (config, controller, dto, entity,
│       │                                 exception, repository, security, service)
│       ├── main/resources/application.properties
│       └── test/ (LeaveRequestServiceTest.java + H2 test config)
├── database/
│   ├── schema.sql
│   └── sample-data.sql
├── postman/ELMS.postman_collection.json
├── .github/workflows/ (backend-deploy.yml, azure-static-web-apps.yml)
├── .gitignore
└── README.md
```

---

## Key Policy Decisions Implemented

1. **Self-registration**: Enabled by default (`ALLOW_SELF_REGISTRATION=true`); new accounts get role `EMPLOYEE`.
2. **Manager approval scope**: Managers can only view/approve/reject direct reports assigned to them (`employee.manager_id`). Admins can manage all requests.
3. **Working-day calculation**: Weekends (`Sat–Sun`) and company holidays from the `holidays` table are automatically excluded.
4. **Pending balance reservation**: Submitting a paid leave request reserves `pending_days`. Approving atomically moves `pending_days -> used_days`; rejecting or cancelling releases `pending_days`.
5. **Leave types**: Stored dynamically in DB (`CL`, `SL`, `EL`, `PL`, `LWP`). `LWP` does not deduct paid balance.
6. **Self-approval blocked**: No user can approve or reject their own leave request.
7. **Rejection reason required**: Managers/Admins must enter a comment when rejecting.
8. **Soft deactivation**: Employees and departments are deactivated rather than hard-deleted to preserve leave history.

---

## Local Setup & Run

### 1. Prerequisites
- **Java JDK 17** (Eclipse Temurin / Microsoft OpenJDK 17)
- **Maven 3.9+** (or open `backend/` in IntelliJ / VS Code)
- **MySQL 8+** running locally on port `3306`

### 2. Database Setup (optional — Hibernate can also auto-create tables)
Run `database/schema.sql` in **MySQL Workbench** to create `employee_leave_db` with all indexes and constraints.

### 3. Run the Backend API
In PowerShell inside `backend/`:
```powershell
$env:DB_PASSWORD="your_mysql_root_password"
mvn spring-boot:run
```
Verify health check: `http://localhost:8080/actuator/health`

### 4. Run the Tests (no MySQL required — uses H2 in test scope)
```powershell
mvn test
```

### 5. Run the Frontend
Open `frontend/` with VS Code **Live Server** (port `5500`), or serve with any static HTTP server.
Open `http://127.0.0.1:5500/login.html` and click any demo account chip to sign in.

---

## Push to GitHub

```powershell
cd EmployeeLeaveManagement
git init
git status
git add .
git commit -m "Initial Employee Leave Management System"
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/employee-leave-management-system.git
git push -u origin main
```

---

## Deploy to Azure Portal

1. **Create a Resource Group**: `rg-employee-leave` (e.g., Central India / East US).
2. **Azure Database for MySQL Flexible Server**:
   - Name: `mysql-employee-leave`
   - Create database `employee_leave_db`.
   - Restrict firewall rules (allow Azure services / your IP only — never open `0.0.0.0`–`255.255.255.255`).
3. **Azure App Service (Backend)**:
   - Runtime: **Java 17 (Java SE)** on **Linux**, Plan: B1 (or free/dev tier).
   - Build locally: `mvn clean package` -> deploy `backend/target/employee-leave.jar`.
   - Add **Environment Variables** in App Service Settings:
     - `DB_URL` = `jdbc:mysql://<server>.mysql.database.azure.com:3306/employee_leave_db?useSSL=true&requireSSL=true&serverTimezone=UTC`
     - `DB_USERNAME` = `<db-user>`
     - `DB_PASSWORD` = `<strong-password>`
     - `JWT_SECRET` = `<random-string-at-least-32-chars>`
     - `CORS_ALLOWED_ORIGINS` = `https://<your-static-web-app>.azurestaticapps.net`
     - `SEED_DEMO_DATA` = `true` (set to `false` after initial seed if desired)
4. **Azure Static Web Apps (Frontend)**:
   - Update `PROD_API_URL` in `frontend/js/config.js` to your App Service HTTPS URL (`https://<app-name>.azurewebsites.net/api`).
   - Connect your GitHub repo in Azure Portal:
     - App location: `/frontend`
     - API location: *(blank)*
     - Output location: *(blank)*
5. **CI/CD (GitHub Secrets)**:
   - `AZURE_WEBAPP_PUBLISH_PROFILE` (download from App Service Overview)
   - `AZURE_STATIC_WEB_APPS_API_TOKEN` (auto-added when linking Static Web App)
6. **Cleanup**: Delete the resource group `rg-employee-leave` when finished practicing to avoid ongoing billing.
