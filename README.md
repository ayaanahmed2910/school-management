# School Management System

[![Tests](https://github.com/ayaanahmed2910/school-management/actions/workflows/tests.yml/badge.svg)](https://github.com/ayaanahmed2910/school-management/actions/workflows/tests.yml)

This is the backend (REST API) of EDUVANTA, an app for running a school. Teachers mark attendance and enter marks,
the office collects fees, and parents get an email when their child is absent.
One app can serve many schools, and each school sees only its own data.

The screens are in a separate repo: [eduvanta-frontend](https://github.com/ayaanahmed2910/eduvanta-frontend).

## Features

- **Login:** with a password or with Google. A refresh token in a secure cookie keeps you logged in
- **Seven roles:** each one sees only what it needs. Parents see their own children, and teachers see their own classes
- **Academic setup:** academic years, terms, classes, subjects and grade scales
- **People:** students, parents, teachers, enrollments, class teachers and subject teachers
- **Attendance:** one daily sheet per class, plus a summary with percentages
- **Exams:** marks entry and report cards with grades and remarks. Families see the results only after the school publishes them
- **Fees:** price lists, bills per term, payments, reversals, a dues report and online payment with Razorpay
- **Emails to parents:** today's attendance, the report card and the fee receipt
- **PDFs:** report cards and fee receipts to download
- **Charts:** monthly attendance, exam results and collected fees for the dashboard

## Tech stack

| Part | Used |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4 (Web, Data JPA, Security, Validation, Actuator) |
| Database | PostgreSQL 17, with Flyway for database changes |
| Email and PDF | Spring Mail with Gmail, and OpenPDF |
| Online payment | Razorpay |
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

Students can pay their own bills online, and parents can pay for their children. Create **test** keys in the Razorpay Dashboard
(Account & Settings, API Keys) and give them to the app before you start it:

```powershell
$env:RAZORPAY_KEY_ID = "rzp_test_..."
$env:RAZORPAY_KEY_SECRET = "your-secret"
```

Without keys everything else works, and "Pay now" says that online payment is not set up.
Never commit the secret.

## Emails to parents (Gmail)

Turn on 2-Step Verification in your Google account and create an **app password** (16 letters).
It is not your normal Gmail password.

```powershell
$env:GMAIL_USERNAME = "your-address@gmail.com"
$env:GMAIL_APP_PASSWORD = "your-app-password"
```

While you develop, every email comes to your own Gmail address, so no real parent gets a test message.
`MAIL_ONLY_TO` changes that address. In production it is empty, and the emails go to the parents.

Emails are first saved in the database and sent a few seconds later. If Gmail is down, the attendance is still saved
and the app tries the email again. The admin can see every email and its status on the Emails page.

## Login with Google

Create a client of the type **Web application** in Google Cloud. Add `http://localhost` and
`http://localhost:5173` as authorized JavaScript origins, and set the client ID before you start the app:

```powershell
$env:GOOGLE_CLIENT_ID = "your-client-id"
```

Google login works only for people who already have an account in the school. Without a client ID, the button is hidden.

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
| `PRINCIPAL` | See everything in their school, publish or hide exam results, and write remarks |
| `TEACHER` | See their own classes, mark attendance for the class they are class teacher of, and enter marks for the subjects they teach |
| `ACCOUNTANT` | Manage fees, bills and payments |
| `STUDENT` | See their own dashboard (class, attendance, exams, bills) and report card, and pay their own bills |
| `PARENT` | See the same for each of their children, and pay their bills |

## API overview

Every path below starts with `/api/schools/{schoolId}`, except login and schools. Swagger UI has the full list.

| Area | Path |
|---|---|
| Login | `/api/auth/login`, `/api/auth/google`, `/api/auth/refresh`, `/api/auth/logout` |
| Schools | `/api/schools` |
| Users | `/users` |
| Academic setup | `/academic-years`, `/academic-years/{yearId}/terms`, `/classes`, `/subjects`, `/grade-scales` |
| People | `/students`, `/teachers`, `/enrollments`, `/class-teachers`, `/teaching-assignments` |
| Parents | `/students/{studentId}/parents`, `/parents/me/children` |
| Attendance | `/attendance`, `/attendance/summary` |
| Exams | `/exams`, `/exams/{examId}/subjects/{examSubjectId}/marks`, `/exams/{examId}/report-cards/{enrollmentId}`, `/exams/{examId}/publish` |
| Fees | `/fee-structures`, `/fee-invoices`, `/fee-invoices/dues`, `/payments`, `/payments/{paymentId}/receipt` |
| Online payment | `/students/me/payment-orders`, `/parents/me/payment-orders` |
| Emails and charts | `/emails`, `/analytics` |

## Code structure

There is one package per feature, and each feature has the same layers inside:

```
com.school.management
├── academic, analytics, assignment, attendance, auth, email,
│   enrollment, exam, fee, parent, school, student, teacher, user
├── common      shared code: errors, logging, security checks, PDF pages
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

The Razorpay, Gmail and Google settings are optional. Without them, only that feature is off.

Swagger UI is switched off in production. `scripts/backup-db.ps1` makes a database backup on Windows.
