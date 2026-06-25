# Sahaya Micro Lending

A full-stack Java and MySQL micro-lending service for borrowers who do not have formal credit scores. The application has a public borrower side, a rules page, a loan application flow, and a separate password-protected admin portal.

## Stack

- Backend: Java 17, Spring Boot 3, Spring Web, Spring Data JPA
- Database: MySQL 8 with Flyway migrations
- UI: responsive HTML, CSS, and JavaScript served by Spring Boot
- Admin auth: MySQL-backed admin users and login sessions

## Portals

- Public home: `http://localhost:8080/`
- Rules page: `http://localhost:8080/rules.html`
- Loan application: `http://localhost:8080/apply.html`
- Admin portal: `http://localhost:8080/admin.html`

Default admin login:

```text
username: admin
password: Admin@12345
```

Change this before production by setting `ADMIN_USERNAME` and `ADMIN_PASSWORD` before the first application startup.

## Local MySQL Setup On Your Laptop

Install MySQL Server, then open MySQL and run:

```sql
CREATE DATABASE informal_credit;
CREATE USER 'credit_user'@'localhost' IDENTIFIED BY 'credit_password';
GRANT ALL PRIVILEGES ON informal_credit.* TO 'credit_user'@'localhost';
FLUSH PRIVILEGES;
```

The backend already points to your local laptop database by default:

```text
jdbc:mysql://localhost:3306/informal_credit
user: credit_user
password: credit_password
```

Run locally with Maven:

```bash
cd backend
mvn spring-boot:run
```

Flyway creates all required tables automatically on startup.

## Docker Option

If you prefer Docker:

```bash
docker compose up --build
```

Docker stores MySQL data permanently in the named volume:

```text
credit_mysql_data
```

Stop without deleting data:

```bash
docker compose down
```

Delete all stored Docker database data:

```bash
docker compose down -v
```

## Main Features

- Rules page before applying
- Borrower loan application with consent
- Informal risk score and visible admin risk meter
- Admin login with username and password
- Admin dashboard metrics
- Application filtering by status
- Officer approval and rejection workflow
- Loan creation after approval
- Repayment recording
- Automatic loan closure when fully repaid
- Permanent MySQL storage

## Risk Meter

The informal score now uses stricter scoring so weak applications do not appear low risk by default. It considers:

- Disposable income
- Estimated six-month repayment coverage
- Expense-to-income ratio
- Requested amount compared with income
- Residence stability
- Reference details
- Guarantor details
- Bank account availability
- Clear loan purpose

Risk bands:

```text
LOW:    75-100
MEDIUM: 50-74
HIGH:   0-49
```

The risk score is decision support only. A human admin should make the final lending decision.

## Public API

The browser UI talks to the backend only through the REST API. By default it uses same-origin paths such as `/api/applications`.
If you host the HTML separately from the Spring Boot API, add this tag before `/api.js` in each page:

```html
<meta name="api-base-url" content="http://localhost:8080">
```

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/health` | Health check |
| POST | `/api/applications` | Submit borrower application |
| POST | `/api/auth/admin/login` | Admin login |
| POST | `/api/auth/admin/logout` | Admin logout |

## Admin API

All admin API calls require:

```text
Authorization: Bearer <token>
```

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/admin/dashboard` | Dashboard metrics |
| GET | `/api/admin/applications` | List applications |
| GET | `/api/admin/applications?status=PENDING` | Filter applications |
| GET | `/api/admin/applications/{id}` | View one application |
| PATCH | `/api/admin/applications/{id}/decision` | Approve or reject |
| GET | `/api/admin/loans` | List loans |
| POST | `/api/admin/loans/{id}/repayments` | Record repayment |

## Production Checklist

- Change default admin credentials.
- Add HTTPS.
- Use environment secrets for database and admin passwords.
- Add audit logs for admin actions.
- Add applicant status tracking or SMS notifications.
- Add scheduled repayment plans and overdue flags.
- Review local lending, privacy, KYC, and fair-credit laws before real use.
- Back up the MySQL database regularly.
