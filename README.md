# School Management System

[![Tests](https://github.com/ayaanahmed2910/school-management/actions/workflows/tests.yml/badge.svg)](https://github.com/ayaanahmed2910/school-management/actions/workflows/tests.yml)

A backend (REST API) for running schools: students, teachers, attendance, exams, report cards and fees.
One app can serve many schools, and each school sees only its own data.

## Features

- **Schools and login:** five roles, with JWT tokens for login
- **Academic setup:** academic years, terms, classes, subjects and grade scales
- **People:** students, teachers, enrollments, class teachers and subject teachers
- **Attendance:** one daily sheet per class, plus a summary with percentages
- **Exams:** marks entry and report cards with grades
- **Fees:** price lists, bills per term, payments, reversals and a dues report

## Tech stack

| Part | Used |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4 (Web, Data JPA, Security, Validation, Actuator) |
| Database | PostgreSQL 17, with Flyway for database changes |
| API docs | Swagger UI (springdoc) |
| Build | Maven (wrapper included, no install needed) |
| Tests | JUnit and MockMvc, run on GitHub Actions |

## Run it on your computer

You need **Java 21 or newer** and **PostgreSQL 17**.

**1. Create the databases.** Run this in `psql` as the `postgres` user, with your own password:

```sql
CREATE ROLE school_user LOGIN PASSWORD 'your-password';
CREATE DATABASE school_dev  OWNER school_user;
CREATE DATABASE school_test OWNER school_user;
```

**2. Tell the app the password** (PowerShell, in the project folder):

```powershell
$env:DB_PASSWORD = "your-password"
```

**3. Start the app:**

```powershell
.\mvnw.cmd spring-boot:run
```

On Mac or Linux, use `export DB_PASSWORD=your-password` and `sh ./mvnw spring-boot:run`.

Flyway creates all the tables on the first start.

**4. Open Swagger UI:** http://localhost:8080/swagger-ui.html

Log in with `POST /api/auth/login`, copy the token, click **Authorize** and paste it.
The first Super Admin is created on the first start. Its login comes from `SUPER_ADMIN_EMAIL` and
`SUPER_ADMIN_PASSWORD`; the defaults for development are in `application.yml`.

## Online fee payments (Razorpay)

Students can pay their own bills online. Create **test** keys in the Razorpay Dashboard
(Account & Settings, API Keys) and give them to the app before you start it:

```powershell
$env:RAZORPAY_KEY_ID = "rzp_test_..."
$env:RAZORPAY_KEY_SECRET = "your-secret"
```

Without keys everything else works, and "Pay now" says that online payment is not set up.
Never commit the secret.

## Run the tests

```powershell
.\mvnw.cmd test
```

The tests use the `school_test` database, so your development data is not touched.
They also run on GitHub on every push to `master` and on every pull request.

## Roles

| Role | Can do |
|---|---|
| `SUPER_ADMIN` | Create and update schools, create users, and view any school |
| `SCHOOL_ADMIN` | Manage their own school: setup, people, attendance, exams and fees |
| `TEACHER` | Mark attendance for the class they are class teacher of, and enter marks for the subjects they teach |
| `ACCOUNTANT` | Manage fees, bills and payments |
| `STUDENT` | See their own dashboard (class, attendance, exams, bills) and report card, and basic school information |

## API overview

Every path below starts with `/api/schools/{schoolId}`, except login and schools. Swagger UI has the full list.

| Area | Path |
|---|---|
| Login | `/api/auth/login` |
| Schools | `/api/schools` |
| Users | `/users` |
| Academic setup | `/academic-years`, `/academic-years/{yearId}/terms`, `/classes`, `/subjects`, `/grade-scales` |
| People | `/students`, `/teachers`, `/enrollments`, `/class-teachers`, `/teaching-assignments` |
| Attendance | `/attendance`, `/attendance/summary` |
| Exams | `/exams`, `/exams/{examId}/subjects/{examSubjectId}/marks`, `/exams/{examId}/report-cards/{enrollmentId}` |
| Fees | `/fee-structures`, `/fee-invoices`, `/fee-invoices/dues`, `/payments` |

## Code structure

There is one package per feature, and each feature has the same layers inside:

```
com.school.management
├── academic, assignment, attendance, auth, enrollment,
│   exam, fee, school, student, teacher, user
├── common      shared code: errors, logging, security checks
└── config      security, JWT and Swagger settings

student/                 (example feature)
├── controller           receives the request, returns a ResponseEntity
├── service              interface: what can be done
│   └── impl             the code that does it
├── repository           talks to the database
├── entity               database tables as Java classes
├── dto                  data going in and out of the API
└── mapper               turns an entity into a DTO
```

A request goes: controller → service → impl → repository.

## Good to know

- **Database changes:** never edit a file in `db/migration` that has already run. Add a new one with the next number.
- **Deleting:** a deleted subject is only hidden, not removed, and its code can be used again.
- **Payments:** a payment is never edited or deleted. A mistake is fixed with a reversal.

## Settings for production

Start with `SPRING_PROFILES_ACTIVE=prod`. The app will not start if one of these is missing:

`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (at least 32 random characters),
`SUPER_ADMIN_EMAIL`, `SUPER_ADMIN_PASSWORD`

Swagger UI is switched off in production. `scripts/backup-db.ps1` makes a database backup on Windows.
