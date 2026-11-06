# School Management System Backend

Spring Boot REST API for user roles, students, teachers, classrooms and course offerings, attendance, exams, and grades. It uses Spring Web, Spring Data JPA, Spring Security, and PostgreSQL.

## Requirements

- Java 21
- PostgreSQL

## Configure PostgreSQL

1. Create the database:

   ```sql
   CREATE DATABASE school_management_system;
   ```

2. Copy the example configuration file to Spring Boot's standard configuration filename:

   ```powershell
   Copy-Item .\src\main\resources\application-example.properties .\src\main\resources\application.properties
   ```

3. Set the connection variables in PowerShell:

   ```powershell
   $env:DB_USERNAME = "postgres"
   $env:DB_PASSWORD = "your-postgres-password"
   $env:DATABASE_URL = "jdbc:postgresql://localhost:5432/school_management_system"
   ```

## Run the API

From the project directory, start the application:

```powershell
.\mvnw.cmd spring-boot:run
```

The REST API listens at `http://localhost:8080`.

## First administrator and login

The first administrator must be initialized once against a database with no user accounts:

```http
POST /api/auth/bootstrap-admin
Content-Type: application/json

{"username":"schooladmin","password":"use-a-long-unique-password"}
```

Use a password of at least 12 characters. Bootstrap returns a bearer access token. It returns `409 Conflict` after any account already exists. For later logins use `POST /api/auth/login` with the same username and password. Send the returned token on protected requests as `Authorization: Bearer <accessToken>`. Tokens expire after 12 hours by default; set `app.auth.session-hours` to change that. Passwords are stored as BCrypt hashes and logout revokes the current token.

Administrators create teacher and student accounts through `POST /api/users`. A student account must be linked to an existing student record, and a teacher account must be linked to an existing teacher record. Example student account:

```json
{"username":"S4-2026-018","password":"use-a-long-unique-password","role":"STUDENT","studentId":"<student UUID>"}
```

Example teacher account:

```json
{"username":"teacher1","password":"use-a-long-unique-password","role":"TEACHER","teacherId":"<teacher UUID>"}
```

`GET /api/auth/me` returns the signed-in account. Students can retrieve their own profile, exams, grades, and attendance at `/api/students/me`, `/api/exams/me`, `/api/grades/me`, and `/api/attendance/me`. Their full course and academic view is `/api/academic/me`; it includes the student's group, courses and teachers, weekly timetable and classrooms, assigned exams, transcript, assignments, completion state, and attendance. A student can mark an assignment complete with `PUT /api/academic/assignments/{assignmentId}/completion` and `{"completed":true}`. Each request is scoped to the signed-in student's linked record.

Administrators create groups with `POST /api/academic/groups` (`name`, `academicYear`) and link students to them through the regular student create/update endpoints using `group: {"id":"<group UUID>"}`. Create a scheduled course using `POST /api/academic/offerings` with `groupId`, `subjectId`, `teacherId`, `classroomId`, `dayOfWeek`, `startTime`, `endTime`, and `term`. The selected teacher must already teach that subject. Create a group assignment using `POST /api/academic/assignments` with `offeringId`, `title`, `description`, and `dueDate`. Exams can also reference the matching `courseOffering`; that links the exam to the student's course, teacher, schedule, and room. The admin frontend's Academic setup, Exams, and Grades pages maintain these records through the same endpoints.

Teachers can retrieve their own profile at `/api/teachers/me`; their exam and grade access is limited to exams they teach, and they can manage exams only for students assigned to their classroom. Attendance access for teachers is limited to students in their assigned classroom. Administrators manage accounts at `/api/users`; disabling an account also revokes its active tokens.

Attendance is recorded once per student per date. Assign students to a classroom before recording attendance. An administrator or the classroom's assigned teacher can mark a record using `POST /api/attendance` with `studentId`, optional `attendanceDate` (defaults to today), `status` (`PRESENT`, `ABSENT`, `LATE`, or `EXCUSED`), and an optional note. Students can only see their own attendance.

## Postman

Import [`school-management-system-midterm.postman_collection.json`](./school-management-system-midterm.postman_collection.json). Set its `adminUsername` and `adminPassword` variables to a username and a unique password of at least 12 characters. Run the Authentication folder first: bootstrap creates the first admin on a fresh database, the login request works for an existing account, and both save the token for the rest of the collection. Protected requests inherit bearer authentication automatically. The collection defaults to `http://localhost:8080`; change its `baseUrl` variable if the API runs elsewhere. The seed requests create fixtures through the API and capture generated UUIDs automatically.

For a complete run, use a fresh database and run the whole collection with Postman or Newman:

```powershell
npx --yes newman run .\school-management-system-midterm.postman_collection.json --env-var "adminUsername=schooladmin" --env-var "adminPassword=replace-this-with-a-unique-12-character-password"
```

The seed and A2 setup requests create records, so do not rerun those folders against a database that already contains the fixtures. The collection cleans up its temporary A2 and D1 records, retains the required seeded grade, and removes only the temporary CRUD exam and its test grade during E3. D4 restores the teachers' original classroom assignments. The remaining folders cover requirements B1–F2 and both bonus endpoints.

To verify student privacy in Postman, set the `studentUsername` and `studentPassword` collection variables, then run the **Student portal** folder. It stores the student's token separately from the admin token and calls `/api/academic/me` and `/api/exams/me`. Set `assignmentId` to a student group's assignment ID to run the optional completion request.

## Seed data and date constraint

The exam paper requires two exams dated **2026-10-20**, including one VOIDED exam, but also requires `/api/exams/save` to reject any exam date before the current date. Since the assignment document is dated October 28, 2026, those two requirements cannot both be demonstrated by saving the specified exams through that endpoint. The API enforces the safe-save rule as written. Confirm the intended seed-data handling with the lecturer.

The suggested test records should include four subjects (Mathematics, Physics, English, Kinyarwanda), four classrooms (leave room 4 unassigned), three teachers, five students (including two with last name Iradukunda), ten exams across October and November 2026 in all four statuses, and grades attached only to MARKED exams.
