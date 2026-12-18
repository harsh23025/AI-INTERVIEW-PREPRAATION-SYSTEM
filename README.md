# AI Interview Preparation System

**AI-Powered Interview Preparation and Performance Analysis System** — a complete college project using Java 21, Spring Boot, MySQL, HTML, CSS, Bootstrap 5, JavaScript, Chart.js, and Apache PDFBox.

Open **AI Interview Preparation System.code-workspace** in VS Code. All frontend and backend files are in this one project.

## What works

- Register, log in, log out; update profile, phone, experience, target role, and skills.
- Choose a role, interview type, difficulty, and 5/10/15/20 questions.
- Take technical, HR, behavioral, mixed, or resume-based interviews.
- Submit text answers or optionally use the browser's voice-to-text feature.
- Receive per-answer scores, covered/missing points, feedback, and a reference or improved answer.
- Resume unfinished interviews; view completed reports and interview history.
- View topic scores, score history, category comparison, strengths, and weak areas in Chart.js.
- Get a four-day preparation plan; print reports or save them as PDF from the browser.
- Upload a PDF resume and generate questions from its extracted text.
- Admin dashboard, user activation/deactivation/deletion, question CRUD, role/category creation, interview results, and statistics.
- 780 starter question entries across 11 roles and three difficulty levels, loaded automatically on first startup.

## Run in VS Code

1. Open **MySQL Workbench** and connect to your local MySQL server.
2. Execute `database/create-database.sql` after replacing `REPLACE_WITH_YOUR_PASSWORD` with a password you choose. If `interview_app` already exists, use its existing password; this script does not reset it.
3. In VS Code choose **Terminal → New Terminal**, then run from this project folder:

   ```powershell
   powershell -ExecutionPolicy Bypass -File .\run.ps1
   ```

4. Enter the database password. Wait for `Started AIInterviewPreparationApplication`.
5. Open **http://localhost:8080**, register a student, and take an interview.

**Maven does not need a separate installation:** the included wrapper downloads it. A portable Java 21 was prepared beside this project on this computer. If you move the folder to another machine, install JDK 21 and set `JAVA_HOME` to that JDK folder.

You can also use **Terminal → Run Task → Run interview project**. Stop the application with **Ctrl+C**. Do not use VS Code Live Server: Spring Boot serves both the pages and APIs.

## Create your admin account

Stop a running copy, then start once with:

```powershell
powershell -ExecutionPolicy Bypass -File .\run.ps1 -ConfigureAdmin
```

The script asks for the database password, a separate admin email, and a password of at least eight characters. Password input is hidden. Log in through the normal login page; admin accounts go to the admin panel.

The account persists in MySQL. Later starts do not require `-ConfigureAdmin`. There is no hardcoded default admin password. Existing student accounts cannot be promoted by reusing their email, and existing admin passwords are not reset by the bootstrap script.

## Enable actual AI

Practice mode works immediately without an API account. It checks reference **keywords**, not semantic correctness. AI mode is implemented separately and calls the OpenAI API from Java.

With an OpenAI API key and available API credits, run:

```powershell
powershell -ExecutionPolicy Bypass -File .\run.ps1 -UseAI
```

The script asks for your key using hidden input. You can combine `-UseAI -ConfigureAdmin` on the first run. Select **AI** during interview setup and confirm sharing that interview's content. API use is billed to the configured API account.

Environment configuration is also supported:

| Variable | Purpose | Default |
|---|---|---|
| `DB_USERNAME` | MySQL username | `interview_app` |
| `DB_PASSWORD` | MySQL password | Required |
| `DB_URL` | JDBC connection URL | `jdbc:mysql://localhost:3306/interview_prep?connectionTimeZone=UTC` |
| `AI_ENABLED` | Allow AI mode | `false` |
| `AI_API_KEY` | Server-side OpenAI key | Empty |
| `AI_MODEL` | Responses-compatible model supporting structured output | `gpt-4.1-mini` |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | First-start admin provisioning | Empty |
| `PORT` | Web server port | `8080` |
| `COOKIE_SECURE` | Require HTTPS for session cookies | `false` for local HTTP |

Never commit real API keys or passwords. No key is included in frontend JavaScript. AI mode never silently substitutes a practice score after an API failure: it shows an error and allows retry.

## Test and build

```powershell
powershell -ExecutionPolicy Bypass -File .\test.ps1
```

Tests use isolated H2 databases and a local mock AI HTTP server, without touching your MySQL data or spending AI credits. To build an executable JAR after setting `JAVA_HOME` to Java 21:

```powershell
.\backend\mvnw.cmd -f .\backend\pom.xml clean package
& "$env:JAVA_HOME\bin\java.exe" -jar .\backend\target\ai-interview-preparation-0.1.0.jar
```

The JAR still needs the database environment settings. See `docs/VERIFICATION.md` for actual checks and their limits, and `docs/PROJECT_GUIDE.md` for architecture, API details, database relationships, scoring rules, and a demonstration checklist.

## Main folders

```text
frontend/       HTML pages and assets (CSS, JavaScript, local libraries)
backend/
  src/main/java/com/interviewprep/
    controller/ HTTP endpoints
    service/    Interview flow, AI, scoring, resumes, admin actions
    repository/ Database access
    model/      Database entities
    dto/        API request/response records
    config/     Security and startup configuration
    exception/  Error responses
  src/main/resources/
    application.properties
    seed/questions.json
  src/test/     Authentication, interview workflow, and AI tests
  pom.xml       Java dependencies and frontend packaging
  mvnw.cmd      Maven wrapper for Windows
  .mvn/         Maven wrapper configuration
database/       MySQL setup and schema reference
docs/           Project guide and verification notes
run.ps1         Start the application from the project root
test.ps1        Run tests from the project root
```

Edit pages in `frontend/` and Java code in `backend/`. Maven copies the frontend into Spring Boot's static resources when you run or build the app, so both use the same localhost address. Restart the application after changing frontend files. No separate frontend installation is required.

## Troubleshooting

- **Access denied:** check the database username/password and the grants in the SQL script.
- **Communications link failure:** start MySQL and confirm its port.
- **Unknown database:** execute `database/create-database.sql`.
- **Port 8080 in use:** set `$env:PORT='8081'`, restart, and open port 8081.
- **Java build errors:** select JDK 21; the system's default Java may be a different version.
- **AI unavailable:** use `-UseAI`, verify the key/model/credits, then restart.
- **No practice question found:** an admin must add matching questions for a custom role/category. The built-in combinations are already populated.
- **PDF has no text:** use a text-based PDF. Image-only scans require OCR, which is not part of this project.
- **Voice unavailable:** type the answer, or use a browser supporting Web Speech recognition and allow microphone access yourself.

This is a local college demonstration. Optional webcam analysis, email reports, certificates, leaderboards, and notifications from the original “extra features” list are not included.
