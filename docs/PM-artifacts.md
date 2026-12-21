# Project management artifacts (fill in for your report)

Use this checklist to document the project the way the course expects. Replace the placeholders with your own team's details.

## 1. Problem statement and scope
- Problem: unfair or invisible contribution in student group projects.
- In scope: Scrum board, reports, GitHub sync, role-based access.
- Out of scope: chat, file sharing, notifications.

## 2. Work breakdown structure (WBS)
1. Requirements: SRS, user stories, acceptance criteria
2. Design: ER diagram, API design, UI mockups
3. Backend: auth, teams, sprints, tasks, reports, GitHub sync
4. Frontend: auth pages, dashboard, board, reports, settings
5. Quality: unit tests, API tests (Postman), usability check
6. Delivery: Docker setup, README, final report, demo

## 3. Estimation
Add a COCOMO or function point estimate and compare it with the actual effort you log.

## 4. Schedule
Draw a Gantt chart or PERT/CPM network for the WBS above. Record planned vs. actual dates.

## 5. Risk register
| Risk | Probability | Impact | Mitigation | Owner |
|---|---|---|---|---|
| GitHub API rate limits | Medium | Low | Optional token, hourly sync only | |
| Scope creep | High | Medium | Change request log, sprint goals | |
| Team member unavailable | Medium | High | Pair on tasks, shared docs | |

## 6. Sprint log
Keep one entry per sprint: goal, committed points, completed points, retrospective notes. SprintSync's own velocity chart can supply these numbers.

## 7. Configuration and change management
- Git branching: `main` plus short-lived feature branches, pull requests with review.
- Secrets only in `.env` (git-ignored).
