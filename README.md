# DevConnect API (Lab 01 — Group A)

Completed Spring Boot REST API for the **Developer** and **Project** modules using DTO contracts at controller boundaries, service-layer mapping, and Spring Data JPA + PostgreSQL persistence.

## Group & Tech Stack
- **Group:** Group A (`DevConnect-2`)
- **Java:** 17+ (verified on Java 21)
- **Spring Boot:** 4.1.2 (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`)
- **Database:** PostgreSQL 19 (`localhost:5432`, database `devconnecta`)

## Database Setup (PostgreSQL)
Create the local role and database, then configure credentials locally via `DB_PASSWORD` (or gitignored `src/main/resources/application-local.properties`) without committing passwords:

```sql
CREATE USER devconnect_a WITH PASSWORD '<your_local_password>';
CREATE DATABASE devconnecta OWNER devconnect_a;
\c devconnecta
ALTER SCHEMA public OWNER TO devconnect_a;
```

Set environment variables (or create `src/main/resources/application-local.properties`):
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/devconnecta
spring.datasource.username=devconnect_a
spring.datasource.password=<your_local_password>
```

Run the application:
```bash
mvn test
mvn spring-boot:run
```

## API Endpoints

### Health
- `GET /health` — Plain-text health check
- `GET /api/v1/status` — JSON application status

### Developers (`/api/v1/developers`)
- `GET /api/v1/developers` — List all developers (`List<DeveloperResponseDTO>`)
- `GET /api/v1/developers/{id}` — Get developer by ID (`200 OK` or `404 Not Found`)
- `GET /api/v1/developers/search?skill={skill}` — Case-insensitive skill search (`List<DeveloperResponseDTO>`)
- `POST /api/v1/developers` — Create developer (`CreateDeveloperRequestDTO` -> `201 Created`, `409 Conflict` on duplicate email/phone)
- `PUT /api/v1/developers/{id}` — Full update (`UpdateDeveloperRequestDTO`, preserves `id` and `createdAt`, updates `updatedAt`)
- `PATCH /api/v1/developers/{id}` — Partial update (`PatchDeveloperRequestDTO`)

### Projects (`/api/v1/projects`)
- `GET /api/v1/projects` — List all projects (`List<ProjectResponseDTO>`)
- `GET /api/v1/projects/{id}` — Get project by ID (`200 OK` or `404 Not Found`)
- `GET /api/v1/projects/search?skill={skill}` — Case-insensitive tech stack search (`List<ProjectResponseDTO>`)
- `GET /api/v1/projects/developers/{id}` — Projects owned by or enrolled in by developer `{id}` (`200 OK` or `404 Not Found` if developer does not exist)
- `POST /api/v1/projects` — Create project (`CreateProjectRequestDTO` -> `201 Created`, `404` if owner/member missing, `409` on duplicate title for same owner or duplicate member ID)
- `PUT /api/v1/projects/{id}` — Full update (`UpdateProjectRequestDTO`, preserves `id` and `createdAt`)
- `PATCH /api/v1/projects/{id}` — Partial update (`PatchProjectRequestDTO`)

## DTO Contracts & Null-Handling Rules
- **Developer Request Fields (`CreateDeveloperRequestDTO` / `UpdateDeveloperRequestDTO` / `PatchDeveloperRequestDTO`):**
  `name`, `email`, `phoneNumber` (E.164 format), `bio`, `githubUrl`, `linkedInUrl`, `yearsOfExperience`, `skills` (`List<String>`).
- **Developer Response Fields (`DeveloperResponseDTO`):**
  `id`, `name`, `email`, `phoneNumber`, `bio`, `yearsOfExperience`, `githubUrl`, `linkedinUrl`, `skills` (`List<String>`), `activeProjectCount`, `createdAt`, `updatedAt`.
- **Project Request Fields (`CreateProjectRequestDTO` / `UpdateProjectRequestDTO` / `PatchProjectRequestDTO`):**
  `projectTitle`, `description`, `ownerId`, `githubUrl`, `techStack` (`List<String>`), `members` (`List<{ developerId, role }>` where `role` is `OWNER | ADMIN | MENTOR | CONTRIBUTOR`).
- **Project Response Fields (`ProjectResponseDTO`):**
  `id`, `projectTitle`, `description`, `githubUrl`, `owner` (`DeveloperSummaryDTO`: `id`, `name`, `email`), `techStack` (`List<String>`), `members` (`List<ProjectMemberSummaryDTO>`: `developerId`, `developerName`, `role`, `joinedAt`), `createdAt`.
- **PATCH Semantics:** Omitted or `null` fields in `PATCH` requests are treated as unchanged and leave existing entity values intact. Passing `[]` for `skills`, `techStack`, or `members` replaces/clears that collection.

## Postman Collection & Verification Checklist
Import [`DevConnect_Lab01.postman_collection.json`](./DevConnect_Lab01.postman_collection.json) into Postman (`baseUrl = http://localhost:8080`).

Checks performed:
1. Compiled and ran `mvn test` (`DevConnectApplicationTests#contextLoads` passed against PostgreSQL 19).
2. Verified `POST` create, `GET` list, `GET` by ID, `PUT` full update, `PATCH` partial update (confirming untouched fields remained unchanged), and duplicate/unknown-ID error statuses (`409` / `404`) for both Developers and Projects.
3. Verified matching and nonmatching skill searches for both modules, plus `GET /api/v1/projects/developers/{id}` for both owner and enrolled-member relationships.
4. Verified database persistence across application restart.
