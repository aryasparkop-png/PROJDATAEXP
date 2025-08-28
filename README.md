
# ⏳ Data Expiry File Storage System (Java + Spring Boot + SQL)

Self-destructive storage like Snapchat for files. Users upload a file **with an expiry**, system auto-deletes it after the deadline and writes an **audit trail**.

## Features
- Upload files with an **expiry time** (ISO-8601 or minutes-from-now)
- Download only while **active** (not expired/deleted)
- Automatic background **sweeper** deletes expired files (moves to `.trash` then removes)
- **Audit logs** for upload/download/delete/auto-delete
- Minimal **Admin API** secured by `X-API-KEY`
- DB: H2 (file-backed) by default; can switch to MySQL/Postgres easily

## Tech
- Java 17, Spring Boot 3 (Web, JPA, Validation, Scheduling)
- JPA/Hibernate entities: `FileObject`, `AuditLog`
- Storage: local filesystem (`storage/`) — can be swapped later (S3, etc.)

## Run (Local)
```bash
mvn spring-boot:run
```
Visit H2 console: `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:file:./data/expirydb`)

## Environment
- Set admin API key (optional) in `src/main/resources/application.properties`:
  ```
  app.admin.apiKey=CHANGE_ME_ADMIN_KEY
  ```

## API (Quickstart)
**1) Upload with expiry in minutes**
```bash
curl -F "file=@/path/to/file.png" -F "expiryMinutes=5" http://localhost:8080/api/files
```

**2) Upload with absolute expiry (ISO-8601 UTC)**
```bash
curl -F "file=@/path/to/file.png" -F "expiryAt=2025-12-31T23:59:00Z" http://localhost:8080/api/files
```

**3) Download (while active)**
```bash
curl -OJ http://localhost:8080/api/files/{id}/download
```

**4) Manually delete**
```bash
curl -X DELETE http://localhost:8080/api/files/{id}
```

**5) Admin: audit logs (requires header)**
```bash
curl -H "X-API-KEY: CHANGE_ME_ADMIN_KEY" http://localhost:8080/api/admin/audit
```

## Switch to MySQL (optional)
In `application.properties` replace H2 section with:
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/expirydb?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true
spring.datasource.username=root
spring.datasource.password=your_password
spring.jpa.hibernate.ddl-auto=update
```

## Deploy (Render/Railway)
1. Create a new **Web Service** from this repo.
2. Build command: `mvn clean package -DskipTests`
   Run command: `java -jar target/data-expiry-file-storage-0.0.1-SNAPSHOT.jar`
3. Add env vars if needed:
   - `APP_ADMIN_APIKEY` (optional) – or keep properties file value
4. Persistent disk: mount `storage/` so files survive restarts.

## Notes
- The sweeper runs every **60 seconds** by default.
- Files first move to `storage/.trash` then are deleted from disk, DB updated, and audit logged.
