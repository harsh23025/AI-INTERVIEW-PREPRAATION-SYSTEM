# Verification — 10 October 2026

## Automated checks

**18 tests passed, zero failures or errors.** Maven compilation and executable JAR packaging also completed successfully using Java 21 and Spring Boot 3.5.16. JavaScript syntax passed `node --check`.

| Suite | Tests | Covered behavior |
|---|---:|---|
| `AuthenticationTest` | 6 | BCrypt, duplicate normalized emails, session rotation/persistence, logout, wrong credentials, CSRF, invalid input, role injection rejection, protected pages |
| `InterviewWorkflowTest` | 7 | Complete 5- and 20-question flows, no repeated questions, calculated reports, history, plans, per-mode analytics, ownership, early completion rejection, duplicate answers, profile skills, PDF parsing, resume questions, admin CRUD, deactivation, dependent-data deletion |
| `AIServiceTest` | 5 | Structured-output request contract, server authentication header, evaluation parsing, score validation, malformed responses, provider errors, timeout, recommendations, duplicate AI question detection |

The final test run passed after the last backend changes. Packaging initially encountered a Windows file lock from the running preview JAR; after stopping that owned preview process, packaging succeeded. The successful retry skipped rerunning the already-passing tests without changing application code.

## Real MySQL and browser checks

Used a separate, loopback-only MySQL 8.0.46 test instance on port 3307. The existing MySQL80 service and its databases were not changed.

- Started the complete application against MySQL and updated the earlier account-only schema.
- Confirmed admin provisioning from environment values and persistence of student/admin roles.
- Logged in through the browser, started a five-question interview, submitted every answer, viewed per-answer feedback, and completed the report.
- Confirmed saved report totals, recommendations, and Chart.js performance statistics reflected that interview.
- Logged out, signed in as administrator, inspected statistics and the seeded question bank, and created/searched a question through the admin form.
- Exported `database/schema-reference.sql` from the real MySQL schema, without user data.
- Inspected the student performance page visually using synthetic test data. The preview screenshot was later moved outside the project during folder cleanup.
- Stopped the temporary test application and test database after verification.

## Verification limits

- No live OpenAI request was made: no user API key was supplied. AI request/response behavior was exercised with a local mock HTTP server. Enable the real provider using `run.ps1 -UseAI` and test it with your API account.
- Microphone capture and real speech recognition were not exercised. The UI includes start/stop, editable transcripts, unsupported-browser messaging, and error handling.
- PDF extraction was tested with a generated text-based PDF. OCR for image-only resumes is intentionally not implemented.
- Responsive CSS is included; browser checks used the available desktop viewport. No exhaustive browser/device compatibility or load/security audit was performed.
- This is a local college application, not a published production service. See the scope and deployment notes in `PROJECT_GUIDE.md`.

## Frontend/backend folder organization

Moved HTML and assets into `frontend/`, and Java sources, tests, Maven configuration and wrapper into `backend/`. Updated root run/test scripts and documentation. All 18 tests passed after the move; executable JAR packaging succeeded, and all 20 frontend files were checked against their packaged contents. The old root build output and preview screenshot were moved to a backup outside the project.
