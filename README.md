# AI Interview Prep & Mock Evaluator

A full-stack Spring Boot application that simulates technical mock interviews, evaluates candidate answers using a hybrid engine (optional OpenAI API + strict local keyword/misconception evaluator), and tracks progress on a dashboard.

## Tech Stack
- **Backend:** Java, Spring Boot 3.3.5, Spring Data JPA, Hibernate 6
- **Database:** MySQL
- **Frontend:** HTML5, CSS3, JavaScript (Thymeleaf / Native)
- **HTTP Client:** Java built-in `java.net.http.HttpClient`

## Key Features
- **Hybrid Evaluation Engine:** Uses OpenAI API when an API key is configured; otherwise falls back to a strict local heuristic evaluator.
- **Misconception Penalty Logic:** Automatically penalizes common technical inaccuracies (e.g., claiming `HashMap` preserves insertion order or belongs to `Collection`).
- **Analytics Dashboard:** Tracks mock interview sessions in MySQL with average scores, top skills, and recent progress.
- **Auto-Seeding:** Populates initial interview questions automatically on startup via `CommandLineRunner`.

## Project Architecture
Layered Spring Boot design:
- `controller` — REST API endpoints (`InterviewApiController`)
- `service` — Hybrid evaluation & dashboard analytics logic (`InterviewEvaluationService`)
- `repository` — Spring Data JPA repositories (`QuestionRepository`, `InterviewSessionRepository`)
- `entity` — MySQL entities (`Question`, `InterviewSession`)
- `dto` — Request/response payloads
- `config` — Startup data seeding (`DataSeeder`)

## API Endpoints
| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/questions` | Fetch interview questions |
| `POST` | `/api/evaluate` | Evaluate a candidate's answer |
| `GET` | `/api/sessions` | Get recent mock interview sessions |
| `GET` | `/api/dashboard` | Retrieve dashboard summary & analytics |

## How to Run Locally
1. Create a MySQL database for the project.
2. Update `src/main/resources/application.properties` with your MySQL username and password.
3. Default port is configured to `8081` (change `server.port` if needed).
4. Run `AiInterviewPrepApplication.java` from Eclipse or via Maven:
   ```bash
   mvn spring-boot:run
