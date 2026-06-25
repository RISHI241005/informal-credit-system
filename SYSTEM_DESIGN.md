# System Design

## Objective

Sahaya Micro Lending is a high-level micro-lending application for applicants without formal credit scores. It separates borrower workflows from admin workflows, stores data permanently in MySQL, and supports human lending decisions with an informal risk meter.

## Architecture

```text
Borrower Pages            Admin Portal
Home / Rules / Apply      Login / Dashboard / Review / Repayments
        |                         |
        +---------- HTTP / JSON --+
                          |
                          v
              Spring Boot Java Backend
                          |
                          v
                 MySQL + Flyway Schema
```

## Public Side

- Home page explains the service.
- Rules page lists eligibility, repayment responsibility, and privacy terms.
- Apply page collects borrower details, cash flow, references, guarantor, purpose, and consent.
- Public users cannot view applications, loans, or admin data.

## Admin Side

- Admin logs in with username and password.
- Passwords are hashed with PBKDF2.
- Login sessions are stored in MySQL as hashed tokens.
- Protected admin endpoints require a bearer token.
- Admin can view dashboard metrics, filter applications, review risk, approve, reject, and record repayments.

## Database

Main tables:

- `loan_applications`
- `loans`
- `repayments`
- `admin_users`
- `admin_sessions`

Flyway migrations:

- `V1__create_credit_system.sql`
- `V2__create_admin_security.sql`

## Risk Model

The risk model uses non-credit-score lending signals:

- Disposable income
- Six-month repayment coverage
- Expense-to-income ratio
- Requested amount to income ratio
- Residence stability
- Reference availability
- Guarantor availability
- Bank account availability
- Clear loan purpose

Risk bands:

- `LOW`: 75-100
- `MEDIUM`: 50-74
- `HIGH`: 0-49

The model is deliberately stricter than the first prototype so poor cash flow produces medium or high risk instead of always low risk.

## Loan Workflow

1. Borrower reads rules.
2. Borrower submits application.
3. Backend validates and scores application.
4. Application becomes `PENDING`.
5. Admin reviews risk meter and borrower details.
6. Admin approves or rejects.
7. Approval creates an `ACTIVE` loan.
8. Admin records repayments.
9. Full repayment closes the loan and application.

## Production Enhancements

- Add audit trails for admin decisions and repayment changes.
- Add document upload for ID, address proof, and business proof.
- Add repayment schedules and overdue notices.
- Add SMS/email notifications.
- Add applicant login and application status tracking.
- Add branch/staff management for multi-officer lending teams.
- Add database backups, HTTPS, and secret management.
