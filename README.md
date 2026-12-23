# SprintSync

A sprint tracker for student software teams. It solves a common problem in college group projects: work is split unevenly and nobody can prove who did what. SprintSync gives teams a Scrum board and gives faculty a contribution report built from completed story points and GitHub activity.

Built for the *Software Engineering Project Management* course.

## Features

- Register and sign in (JWT). Two roles: **Student** (full access to their teams) and **Faculty** (read-only view for every team).
- Create a team or join one with a 6-character code.
- Product backlog, sprints (planned / active / completed), and a drag-and-drop Kanban board.
- Tasks with story points, priority and assignee.
- Reports: burndown chart, velocity per sprint, per-member contribution score, recent activity, and an evidence-backed faculty report with CSV and print/PDF export.
- GitHub integration: commits and pull requests are synced (manually and hourly) and matched to members by GitHub username.
- Neumorphism UI, responsive, keyboard-focus visible.

## Tech stack

| Layer | Technology |
|---|---|
| Frontend | React 18, Vite, React Router, Axios, Recharts, plain CSS |
| Backend | Java 17, Spring Boot 3.3, Spring Security + JWT, Spring Data JPA |
| Database | PostgreSQL 16 |
| API docs | springdoc OpenAPI (Swagger UI) |
| Tooling | Maven, Docker Compose |

## Project structure

```
sprintsync/
├── backend/            Spring Boot REST API
├── frontend/           React app
├── docs/               API list, ER diagram, PM artifacts
├── docker-compose.yml
├── .env.example        Template for secrets (copy to .env)
└── .gitignore          Ignores .env, build output, node_modules
```

## Keeping secrets out of GitHub

All secrets (database password, JWT secret, GitHub token) live in a local `.env` file. `.env` is listed in `.gitignore`, so it is never committed. The repository only contains `.env.example` with placeholder values.

Before your first commit, check that nothing secret is staged:

```bash
git status          # .env must NOT appear in the list
```

## Run it

You need Java 17, Maven, Node.js 18+ and Docker.

```bash
# 1. Create your secrets file
cp .env.example .env
#    then edit .env: set POSTGRES_PASSWORD / DB_PASSWORD (same value) and a long random JWT_SECRET

# 2. Start PostgreSQL
docker compose up -d db

# 3. Start the backend (http://localhost:8080)
cd backend
mvn spring-boot:run

# 4. Start the frontend (http://localhost:5173)
cd ../frontend
npm install
npm run dev
```

Swagger UI: http://localhost:8080/swagger-ui.html

To run everything in containers instead: `docker compose up --build`, then open http://localhost:3000.

## How to try it

1. Register two student accounts (use different browsers or a private window) and one faculty account.
2. Student A creates a team and shares the join code. Student B joins.
3. Create a sprint, add tasks with story points, start the sprint, and drag tasks to Done.
4. Open **Reports** for the burndown and contribution table.
5. Link a GitHub repo on the **Team** tab and click **Sync commits now**.
6. Sign in as faculty to see every team in read-only mode.

## Design notes

- **Burndown** uses each task's `completedAt` timestamp, which is set when a task moves to Done and cleared if it moves back.
- **Contribution score** = 60% share of completed story points + 40% share of linked GitHub commits and pull requests. If one of the two has no data yet, the other is used alone. The weights are constants in `ReportService`.
- **Access rules** live in one place (`AccessService`): members and faculty can read a team, only student members can change it.
- Anyone can register as Faculty in this demo. A real deployment should restrict that, for example with an invite code.

See `docs/` for the API list, ER diagram and project management artifacts.
