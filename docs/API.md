# REST API

Base path: `/api`. Everything except register and login needs `Authorization: Bearer <token>`.
Errors look like `{ "status": 400, "error": "message" }`. Full interactive docs: `/swagger-ui.html`.

| Method | Path | Who | Purpose |
|---|---|---|---|
| POST | `/auth/register` | public | Create an account, returns token + user |
| POST | `/auth/login` | public | Sign in, returns token + user |
| GET | `/auth/me` | any | Current user |
| PUT | `/auth/me` | any | Update own name and GitHub username (re-links synced GitHub activity) |
| POST | `/teams` | student | Create a team (creator becomes a member) |
| POST | `/teams/join` | student | Join with `{ "joinCode": "ABC123" }` |
| GET | `/teams` | any | Own teams (faculty: all teams) |
| GET | `/teams/{id}` | member / faculty | Team with members |
| PUT | `/teams/{id}/github` | student member | Link repo `{ "githubRepo": "owner/name" }` |
| POST | `/teams/{id}/github/sync` | student member | Pull commits and PRs now |
| POST | `/teams/{id}/sprints` | student member | Create sprint |
| GET | `/teams/{id}/sprints` | member / faculty | List sprints |
| PATCH | `/sprints/{id}/status` | student member | PLANNED / ACTIVE / COMPLETED (one active sprint per team) |
| DELETE | `/sprints/{id}` | student member | Delete a sprint, return its tasks to backlog, and remove its peer evaluations |
| POST | `/teams/{id}/tasks` | student member | Create task |
| GET | `/teams/{id}/tasks?sprintId=` | member / faculty | List tasks, optionally by sprint |
| PUT | `/tasks/{id}` | student member | Edit task |
| PATCH | `/tasks/{id}/status` | student member | TODO / IN_PROGRESS / DONE |
| DELETE | `/tasks/{id}` | student member | Delete task |
| GET | `/sprints/{id}/burndown` | member / faculty | Ideal vs. remaining points per day |
| GET | `/teams/{id}/velocity` | member / faculty | Committed vs. completed points per sprint |
| GET | `/teams/{id}/contributions` | member / faculty | Per-member contribution report |
| GET | `/teams/{id}/activity` | member / faculty | Last 20 task status changes |
| GET | `/teams/{id}/report` | member / faculty | Structured contribution report with task, sprint, and GitHub evidence |
| GET | `/faculty/overview` | faculty | Completion, recent velocity, and review flag count for every team |
