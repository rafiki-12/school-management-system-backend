# School Management System Backend

Spring Boot REST API for school subjects, classrooms, students, teachers, exams, and grades. The project uses Spring Data JPA and PostgreSQL.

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

## Postman

Import `school-management-system-midterm.postman_collection.json`. Its `baseUrl` variable defaults to `http://localhost:8080`. Seed requests create records, so use a fresh development database when running the full collection.