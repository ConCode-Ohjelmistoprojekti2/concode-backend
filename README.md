[![CI](https://github.com/ConCode-Ohjelmistoprojekti2/concode-backend/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/ConCode-Ohjelmistoprojekti2/concode-backend/actions/workflows/ci.yml)

# Songster — Music Video Guessing Game (backend)

Songster is a music-video guessing game: watch a YouTube music-video clip, guess
the artist and song, and collect points. The API supports daily and survival
challenges, genre filtering, answer checking, user profiles, and leaderboards.

## Links

- [Frontend application](https://concode-frontend.onrender.com)
- [Backend API](https://concode-backend-git-con-code.2.rahtiapp.fi)
- [Swagger / OpenAPI documentation](https://concode-backend-git-con-code.2.rahtiapp.fi/swagger-ui/index.html)
- [Project backlog](https://github.com/orgs/ConCode-Ohjelmistoprojekti2/projects/1)
- [Backend GitHub Issues](https://github.com/ConCode-Ohjelmistoprojekti2/concode-backend/issues)
- [Frontend repository](https://github.com/ConCode-Ohjelmistoprojekti2/concode-frontend)

## Technologies

Java 21, Spring Boot, Spring MVC, Spring Data JPA, Spring Security (Supabase
JWT), PostgreSQL/Supabase, Maven, and springdoc-openapi. Music videos are
embedded on the frontend from YouTube.

## Run locally

Install Java 21 and set up a PostgreSQL database for local development, either
locally or in your own Supabase project. From the backend repository root, copy the
[local configuration template](project/src/main/resources/application-local.properties.example):

```bash
cd project
cp -n src/main/resources/application-local.properties.example src/main/resources/application-local.properties
```

Open `src/main/resources/application-local.properties` and fill in `DB_URL`,
`DB_USERNAME`, and `DB_PASSWORD` for your development database. Use a JDBC URL
starting with `jdbc:postgresql://`. To test sign-in and saving scores, also set
`SUPABASE_JWT_ISSUER` and `SUPABASE_JWT_JWK_SET_URI` for your Supabase project.
The template allows the local frontend at `http://localhost:5173`. Git ignores
`application-local.properties` so database credentials stay local.

Then start the backend from `project`:

```bash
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

Both `profiles.id` and `scores.user_id` reference `auth.users.id` in Supabase.
Each profile belongs to one user. Legacy scores may have a null `user_id`, while
new scores are linked to the authenticated player. The `song` table is independent.

```mermaid
erDiagram
    auth_user["auth.users"] {
        uuid id PK
    }
    auth_user ||--o| profiles : has
    auth_user |o..o{ scores : saves
    profiles {
        uuid id PK, FK
        varchar username UK
        timestamptz created_at
    }
    scores {
        int8 id PK
        varchar player_name
        numeric score
        varchar mode
        date challenge_date "nullable"
        timestamptz created_at
        uuid user_id FK "nullable"
        int4 scoring_version "nullable"
    }
    song {
        int8 id PK
        varchar artist
        varchar title
        varchar youtube_video_id
        int4 release_year
        varchar genre
        text artist_aliases
        text title_aliases
    }
```
