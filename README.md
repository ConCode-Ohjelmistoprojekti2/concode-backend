[![CI](https://github.com/ConCode-Ohjelmistoprojekti2/concode-backend/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/ConCode-Ohjelmistoprojekti2/concode-backend/actions/workflows/ci.yml)

# ConCode — Music Video Guessing Game (backend)

ConCode is a music-video guessing game: watch a YouTube music-video clip, guess
the artist and song, and collect points. The API supports daily and survival
challenges, genre filtering, answer checking, user profiles, and leaderboards.

## Links

- [Frontend application](https://concode-frontend.onrender.com)
- [Backend API](https://concode-backend-git-con-code.2.rahtiapp.fi)
- [Swagger / OpenAPI documentation](https://concode-backend-git-con-code.2.rahtiapp.fi/swagger-ui/index.html)
- [Backend GitHub Issues](https://github.com/ConCode-Ohjelmistoprojekti2/concode-backend/issues)
- [Frontend repository](https://github.com/ConCode-Ohjelmistoprojekti2/concode-frontend)

## Technologies

Java 21, Spring Boot, Spring MVC, Spring Data JPA, Spring Security (Supabase
JWT), PostgreSQL/Supabase, Maven, and springdoc-openapi. Music videos are
embedded on the frontend from YouTube.

## Run locally

Prerequisites: Java 21 and a PostgreSQL/Supabase database. Copy
`project/src/main/resources/application-local.properties.example` to
`application-local.properties`, then fill in the database and Supabase values.
The local configuration file contains secrets and must not be committed.

```bash
cd project
./mvnw spring-boot:run
```

The API runs at `http://localhost:8080`; local Swagger is at
`http://localhost:8080/swagger-ui/index.html`.

For a new Supabase database, initialize the schema and run
[`leaderboard.sql`](project/database/leaderboard.sql) in the SQL Editor. For an
existing database, run [`survival-improvements.sql`](project/database/survival-improvements.sql)
to update Survival scoring and seed aliases. Hibernate can create tables locally,
but the SQL scripts also configure indexes and constraints.

### Authentication setup

Enable email authentication in Supabase. Set the Site URL to the deployed
frontend and add that URL and `http://localhost:5173` to the allowed redirect
URLs for confirmation and password resets. Configure the backend with
`SUPABASE_JWT_ISSUER`, `SUPABASE_JWT_JWK_SET_URI`, and `APP_ALLOWED_ORIGINS`;
the Supabase project must use asymmetric JWT signing keys. Configure a custom
SMTP sender before public launch. Never put database passwords, service-role
keys, or JWT signing keys in frontend environment variables.

### Docker

The backend can also run as a container; provide the same database and Supabase
settings as environment variables when starting it.

```bash
cd project
docker build -t music-video-game-backend .
docker run -p 8080:8080 --env-file .env music-video-game-backend
```

Create `project/.env` with the values from the local configuration example
before running the container, and keep it private.

## Accounts and leaderboards

Players can play without signing in; saving a score requires an account. The
public leaderboard shows usernames, not email addresses. Accounts can save one
score per mode and scoring version per Helsinki day; the Survival leaderboard
shows each player's best saved Survival score. Read the leaderboards at
`GET /api/scores/leaderboard/daily` and `GET /api/scores/leaderboard/random`.

For Survival, accepted alternative answers can be added to `song.title_aliases`
and `song.artist_aliases`, one spelling per line. Daily Song uses its own
matching rules.

## Tests

Unit and web-layer integration tests cover song selection, guessing, scores,
and application startup. They use JUnit, Spring Boot Test, and MockMvc.

```bash
cd project
./mvnw test
```

## Data model

`profiles.id` and `scores.user_id` refer to Supabase Authentication users.

```mermaid
erDiagram
    AUTH_USER ||--o| PROFILE : has
    AUTH_USER ||--o{ SCORE : saves
    PROFILE {
        UUID id PK
        VARCHAR username UK
        TIMESTAMPTZ created_at
    }
    SCORE {
        BIGINT id PK
        UUID user_id FK
        VARCHAR player_name
        DECIMAL score
        VARCHAR mode
        DATE challenge_date
        INTEGER scoring_version
        TIMESTAMPTZ created_at
    }
    SONG {
        BIGINT id PK
        VARCHAR title
        VARCHAR artist
        VARCHAR youtube_video_id
        INTEGER release_year
        VARCHAR genre
        TEXT title_aliases
        TEXT artist_aliases
    }
```
