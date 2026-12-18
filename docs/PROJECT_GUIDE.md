# Student project guide

## Architecture

```mermaid
flowchart TD
    B[Browser: HTML, Bootstrap, JavaScript, Chart.js] --> C[Spring MVC REST controllers]
    C --> S[Java services]
    S --> R[JPA repositories]
    R --> D[(MySQL)]
    S --> P[PDFBox resume parser]
    S --> A[AIService: Java HttpClient]
    A --> O[OpenAI Responses API]
```

Spring Boot serves the website and API from the same address. This avoids a second development server and unnecessary CORS configuration. Constructor injection supplies each class with the objects it needs.

## How the completed phases fit together

| Phase | Main files | Result |
|---|---|---|
| 1: Accounts | `User`, `UserRepository`, `UserService`, `AuthController`, `SecurityConfig` | BCrypt passwords, sessions, registration/login/logout |
| 2: Interviews | `InterviewService`, `InterviewController`, `Question`, `InterviewAnswer`, `DataSeeder` | One question at a time, question bank, resumable sessions |
| 3: AI | `EvaluationProvider`, `AIService`, `PracticeEvaluator` | Java-only API calls and a separate no-key practice mode |
| 4: Results | `PerformanceService`, report/history/performance pages | Saved reports, calculated averages, Chart.js charts |
| 5: Resumes | `ResumeService`, `ResumeController`, resume page | PDF text extraction and resume-based questions |
| 6: Voice | `voice()` in `assets/app.js` | Optional browser speech recognition; editable transcript |
| 7: Administration | `AdminService`, `AdminController`, admin page | Users, questions, roles/categories, results, statistics |

All paths in the table are relative to `backend/src/main/java/com/interviewprep` for Java or `frontend` for frontend files. The Maven dependencies are listed in `backend/pom.xml`: Spring Web, Security, Validation, Data JPA, MySQL Connector/J, PDFBox, and test libraries. Bootstrap and Chart.js are bundled locally with their license notices.

## Important Java concepts

- **Classes and objects:** a `Question` instance holds one question's data.
- **Encapsulation:** entity fields are private and accessed through getters/setters.
- **Inheritance and abstract classes:** question/interview/resume entities extend abstract `BaseEntity`, sharing ID and creation-time fields.
- **Interfaces, overriding, and polymorphism:** both `AIService` and `PracticeEvaluator` implement `EvaluationProvider.evaluate`. `InterviewService` calls the chosen implementation through that interface.
- **Collections:** lists hold answers; sets keep skills unique; maps group scores by topic. `ArrayList`, `HashMap` (in tests), and `LinkedHashMap` demonstrate collection types.
- **Streams:** averages, history filtering, skill normalization, and report grouping use Java streams.
- **Exceptions:** `ApiException` and `GlobalExceptionHandler` convert errors into clear HTTP responses.
- **File handling:** PDFBox reads an uploaded PDF from its bytes; the original PDF is not written to a public folder.
- **Transactions:** answer submission, completion, and user deletion commit together or roll back together. A database row lock serializes changes to an interview.

## Database tables

| Table | Stores |
|---|---|
| `users` | Name, normalized email, BCrypt hash, role, active flag, phone, target role, experience, created time |
| `skills` | Unique skill names |
| `user_skills` | User-to-skill links; a composite key rather than a redundant ID |
| `catalog_entries` | Roles and interview categories |
| `questions` | Question, expected answer, practice terms, category, difficulty, role, topic, AI-generated flag |
| `interviews` | Owner, settings, mode, status, overall score, times, snapshot of skills/resume context |
| `interview_answers` | Per-question snapshot, position, submitted text, score, evaluation JSON, submission time |
| `resumes` | One latest extracted resume per user, filename, text, heuristic sections, upload time |
| `recommendations` | One saved study plan per completed interview |

The answer's feedback, improved answer, correct/missing points, and dimension scores are stored together as evaluation JSON rather than separate nullable columns. The relationship through `interview_id` identifies the user for answers and recommendations. Existing question edits/deletions do not change historical answer snapshots.

Hibernate `ddl-auto=update` creates/updates the schema for this classroom project. The setup SQL creates the database/account. `database/schema-reference.sql` is an exported schema for study; do not run it over an existing database. There is no need to create each table manually. A production deployment should use reviewed migrations rather than automatic schema updates.

## Interview state rules

1. Registration creates a STUDENT; clients cannot choose their own role.
2. Start validates the role/category, difficulty, and question count. Resume interviews require an uploaded PDF.
3. The server saves one pending question and returns its text without reference answers or key terms.
4. Submitting evaluates and saves exactly that question. Blank answers and repeat submissions are rejected.
5. Next-question requests return the same pending question until it is answered. This makes retries safe.
6. The final report requires every configured question to be answered. Completion is idempotent.
7. Failed AI calls roll back that operation. Completed answers remain saved; retry the unfinished action.
8. Students can only access their own interviews, reports, profiles, and resumes. Admins have a separate report endpoint.

An interview can stay in progress while the student leaves and returns. Unsubmitted text is not saved; only submitted answers persist. The timer shows elapsed wall-clock time since the session began, including breaks.

## Evaluation modes

**Practice:** checks case-insensitive whole-term matches against `keyPoints` separated by `|`. Score = matched terms / total terms × 10, rounded to one decimal. This cannot understand negation, relevance, truth, synonyms, or speaking ability. A list of keywords may score highly; the UI explicitly identifies the limitation. Reference answers are provided for self-review. Resume practice uses 20 distinct question templates combined with snippets of extracted resume text.

**AI:** structured JSON responses are requested with a schema and validated again by Java. The backend generates questions on alternating turns and uses eligible stored questions on other turns. Resume/follow-up interviews generate each question through AI. If a matching bank question is unavailable, AI generates one. All answers in AI mode are evaluated by AI, and the study plan is also AI-generated. The prompt includes role, difficulty, skills, experience, previous questions/answers, and resume context where relevant.

AI errors never silently become practice results. HTTP errors, rate limits, timeouts, malformed JSON, missing fields, repeated questions, and scores outside 0–10 produce recoverable errors. The Responses request sets `store=false`. This does not imply the provider has no other retention policy; review the provider's current data policy before using real personal data.

Reference: [OpenAI structured outputs](https://developers.openai.com/api/docs/guides/structured-outputs). The endpoint/model are configurable on the server. Tests use a local HTTP substitute and do not establish that a particular account has model access or credits.

## Score calculations

- Overall percentage = mean answer score × 10.
- Topic percentage = mean of scores in that topic × 10.
- “Answers ≥7/10” is a threshold count, not a binary claim of perfect correctness.
- Excellent ≥85%; Good ≥70%; Average ≥50%; otherwise Needs Improvement.
- Strong topics ≥70%; remaining topics are areas to improve.
- AI knowledge/accuracy/written-clarity values are averaged independently. Practice leaves them unavailable.
- Dashboard statistics filter by evaluation mode. Practice and AI averages are not combined.
- Improvement points = latest percentage minus first percentage. Relative improvement = difference / first × 100; unavailable when the first score is zero or fewer than two interviews exist.
- Admin “today” uses `Asia/Kolkata` by default, configurable with `app.zone`.

## REST API reference

Except registration/login/CSRF, endpoints require a login session. Every POST/PUT/PATCH/DELETE requires the CSRF token. Fetch it with `GET /api/auth/csrf`; send `token` using the returned `headerName`, retaining the session cookie. Get a new token after login. The frontend does this automatically.

| Method | URL | Purpose |
|---|---|---|
| POST | `/api/auth/register` | Register student |
| POST | `/api/auth/login` | Log in |
| POST | `/api/auth/logout` | Invalidate session |
| GET | `/api/auth/csrf` | CSRF token |
| GET / PUT | `/api/users/profile` | Read/update own profile |
| GET | `/api/interviews/options` | Roles, categories, AI availability |
| POST | `/api/interviews/start` | Create interview and first question |
| GET | `/api/interviews/{id}` | Read own session |
| POST | `/api/interviews/{id}/answer` | Submit current answer |
| POST | `/api/interviews/{id}/next-question` | Get/create next question |
| POST | `/api/interviews/{id}/finish` | Save final score and plan |
| GET | `/api/interviews/{id}/report` | Completed report |
| GET | `/api/interviews/history` | Own history |
| GET | `/api/performance/dashboard?mode=PRACTICE` | Performance (`AI` also supported) |
| GET | `/api/recommendations` | Own study plans |
| GET | `/api/resume` | Own extracted resume |
| POST | `/api/resume/upload` | Multipart upload, field `file` |
| GET | `/api/admin/dashboard` | Admin statistics |
| GET | `/api/admin/users` | User list |
| PATCH / DELETE | `/api/admin/users/{id}` | Activate/deactivate or delete a student |
| GET | `/api/admin/interviews` | All sessions |
| GET | `/api/admin/interviews/{id}/report` | Admin report access |
| GET / POST | `/api/admin/questions` | List/create bank questions |
| PUT / DELETE | `/api/admin/questions/{id}` | Edit/delete a question |
| POST | `/api/admin/catalog` | Add role/category |

Start body:

```json
{"jobRole":"Java Developer","interviewType":"Technical Interview","difficulty":"Medium","numberOfQuestions":5,"useAi":false,"followUps":false}
```

Answer body (use the `id` of the pending item from the session's `answers` array):

```json
{"answerId":123,"answer":"My explanation with an example..."}
```

Profile body:

```json
{"name":"Student Name","phone":"1234567890","targetRole":"Java Developer","experienceLevel":"Fresher","skills":["Java","SQL"]}
```

Admin activation: `{"active":false}`. Catalog creation: `{"kind":"ROLE","name":"QA Engineer"}`. Category kind is `CATEGORY`. Add matching practice questions after adding a custom role/category.

## Demonstration checklist

1. Register a student; show duplicate-email and invalid-login errors.
2. Log in, edit profile/skills, and save.
3. Upload a text PDF and inspect extracted sections.
4. Start a 5-question interview, submit answers, inspect feedback, and finish.
5. Show the report, history, four-day plan, and charts. Print a report to PDF if desired.
6. Start another interview, leave it, and resume from the dashboard.
7. Log in as admin; add/edit/delete a question and add a catalog role.
8. Deactivate a test student and show access is revoked; reactivate them.
9. If an API key is configured, demonstrate AI questions/evaluation and optional follow-ups. Explain the difference from Practice mode.

## Scope and practical limits

The full core project is implemented. Optional webcam analysis, confidence inference, email, certificates, leaderboard, streaks, and notifications are omitted as requested in the original optional-extras section. Voice input is browser-dependent and is not recorded by the backend. Resume extraction is text-only, with heuristic heading detection and no OCR. The original PDF is discarded after extraction; existing interviews retain their resume-text snapshot.

This project targets a local college demonstration, with no deployment performed. Before public hosting, add HTTPS, login/API throttling, controlled migrations, pagination for large datasets, operational monitoring, backup/retention policy, and isolated resource-limited processing for untrusted PDFs. Do not treat interview scores as validated hiring assessments.
