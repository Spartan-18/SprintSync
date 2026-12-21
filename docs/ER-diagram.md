# Entity-relationship diagram

```mermaid
erDiagram
    USERS ||--o{ TEAM_MEMBERS : joins
    TEAMS ||--o{ TEAM_MEMBERS : has
    TEAMS ||--o{ SPRINTS : plans
    TEAMS ||--o{ TASKS : owns
    SPRINTS ||--o{ TASKS : contains
    USERS ||--o{ TASKS : "assigned to"
    TASKS ||--o{ TASK_HISTORY : logs
    TEAMS ||--o{ GITHUB_ACTIVITY : tracks
    USERS ||--o{ GITHUB_ACTIVITY : authored

    USERS { bigint id PK
            string name
            string email UK
            string password_hash
            string role
            string github_username }
    TEAMS { bigint id PK
            string name
            string join_code UK
            string github_repo }
    SPRINTS { bigint id PK
              bigint team_id FK
              string name
              date start_date
              date end_date
              string status }
    TASKS { bigint id PK
            bigint team_id FK
            bigint sprint_id FK
            bigint assignee_id FK
            string title
            string status
            int story_points
            datetime completed_at }
    TASK_HISTORY { bigint id PK
                   bigint task_id FK
                   string from_status
                   string to_status
                   datetime changed_at }
    GITHUB_ACTIVITY { bigint id PK
                      bigint team_id FK
                      bigint user_id FK
                      string type
                      string ref }
```
