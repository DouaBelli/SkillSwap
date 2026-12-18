# SkillSwap

A website where university students help each other for free. Volunteers post offers, students
request help and confirm it, and each confirmed service gives the volunteer 1 credit.
Certificates are given at 10, 25 and 50 credits.

| Folder | Content |
|---|---|
| `backend` | REST API (Spring Boot, Java 25) |
| `frontend` | Website (Angular 22) |
| `database` | SQL scripts (PostgreSQL) |

## How to run

You need JDK 25, Node.js with npm, and PostgreSQL (pgAdmin is convenient for the scripts).

### 1. Database

1. Create an empty database named `skillswap`.
2. Run these scripts in the Query Tool, in this order:
   1. `database/skillswap_schema.sql`
   2. `database/skillswap_schema_fixes.sql`
   3. `database/skillswap_demo_data.sql` (every row of the last result must say PASS)

### 2. Backend

1. In `backend/src/main/resources`, copy `application.properties.example` to `application.properties`.
2. Write your PostgreSQL password in `spring.datasource.password`.
3. Write your own secret (at least 32 characters) in `skillswap.jwt-secret`. The backend does not start without this line.
4. Start it from the `backend` folder. `JAVA_HOME` must point to JDK 25.

```
./mvnw spring-boot:run        (on Windows: .\mvnw.cmd spring-boot:run)
```

The API runs on http://localhost:8080.

### 3. Frontend

```
cd frontend
npm install
npm start
```

Open http://localhost:4200.

## Verification codes

No real emails are sent. When you register or reset a password, the 6-digit code is printed in the backend console:

```
DEV ONLY - verification code for name@alexu.edu.eg is 123456
```

## Demo accounts

| Account | Password |
|---|---|
| `admin@skillswap.demo` | `Admin@12345` |
| `volunteer1@skillswap.demo`, `volunteer2@skillswap.demo` | `Volunteer@12345` |
| `student1@skillswap.demo`, `student2@skillswap.demo` | `Student@12345` |

## If something does not work

| Problem | What to check |
|---|---|
| The department list is empty | The `department` table is empty or the backend uses another database. Check `spring.datasource.url` and run the scripts again on a new empty database. |
| "Cannot reach the server" | The backend is not running, or it stopped with an error in its console. |
| `Could not resolve placeholder 'skillswap.jwt-secret'` | The `skillswap.jwt-secret` line is missing in `application.properties`. |
| `release version 25 not supported` | `JAVA_HOME` points to an older Java. |

## Tests

```
cd backend  && ./mvnw test      (needs the database)
cd frontend && npm test
```
