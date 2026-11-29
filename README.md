
 # Music Video Guessing Game
[![Java CI with Maven](https://github.com/ConCode-Ohjelmistoprojekti2/concode-backend/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/ConCode-Ohjelmistoprojekti2/concode-backend/actions/workflows/ci.yml)

## Project idea

Music Video Guessing Game is a music-based guessing game where the player tries to identify songs and artists by watching music videos.

Unlike traditional song guessing games that only play a short audio clip, our game uses the actual music video as part of the gameplay. The player can use both the music and visual clues from the video to find the correct answer.

Music videos will be embedded into the game using YouTube.

## MVP

The minimum viable product will include:

* A playable guessing game with multiple rounds
* Embedded YouTube music videos
* Randomly selected songs
* Guessing the song title and/or artist
* Basic scoring system
* Final score after the game

For the MVP, the songs and their information can be stored in our own database or predefined song list.

## Possible additional features

After the MVP is completed, possible features include:

* Different genres and decades
* Difficulty levels
* Different video clip lengths
* High scores and leaderboard
* User accounts
* Multiplayer mode
* Additional questions, such as release year or genre

## Technologies

The backend uses Java 21 and Spring Boot to provide a REST API. Song data is currently stored locally in a JSON file, so no separate database is used. OpenAPI/Swagger provides API documentation, and YouTube videos are used by the frontend for gameplay.

## Running the application

From the `project` directory, start the backend with:

```bash
./mvnw spring-boot:run
```

The application starts on `http://localhost:8080`.

## Tests

Tests use JUnit and Spring's MockMvc. They check that daily and random challenges contain the expected data, that correct guesses are accepted, that the random-challenge endpoint returns the expected JSON, and that the Spring application context starts.

Run all tests from the `project` directory:

```bash
./mvnw test
```

## Swagger documentation
Link: https://concode-backend-git-con-code.2.rahtiapp.fi/swagger-ui/index.html

## Deployment

The frontend is deployed on Render and connected to this backend: [concode-frontend.onrender.com](https://concode-frontend.onrender.com). The backend can also be deployed as a Docker container using the included `project/Dockerfile`; it exposes port 8080.

```bash
cd project
docker build -t music-video-game-backend .
docker run -p 8080:8080 music-video-game-backend
```

## Goal

The goal of the project is to create our own version of a music guessing game where the music video itself is an important part of the experience instead of only playing the song audio.

## Database Model

Con Code uses a PostgreSQL database hosted on Supabase. The database currently contains a `song` table that stores the music data used in the game.

The table contains the song's title, artist, YouTube video ID, release year and genre. Each song has a unique primary key (`id`).

The backend uses Spring Data JPA to retrieve songs from the database for Survival Mode and Daily Song challenges.

### Entity Relationship Diagram

```mermaid
erDiagram
    SONG {
        BIGINT id PK
        VARCHAR artist
        VARCHAR title
        VARCHAR youtube_video_id
        INTEGER release_year
        VARCHAR genre
    }
```

Currently, the database contains only one application table, so there are no relationships between entities to illustrate.

The database model may be expanded in future development to support user accounts, saved game results and leaderboards.

## Leaderboards

Before deploying Survival scoring version 2 against an existing database, run
[`project/database/survival-improvements.sql`](project/database/survival-improvements.sql)
in the Supabase SQL Editor. It keeps old scores, adds the scoring version, updates
the daily uniqueness index to include the scoring version, and seeds selected
Survival aliases. For a new database, initialize the schema and run
[`project/database/leaderboard.sql`](project/database/leaderboard.sql) first.

To add accepted Survival answers, edit `song.title_aliases` or `song.artist_aliases`
with one spelling per line. Aliases are matched after normalization and are used
by the Survival guess endpoint. Daily Song keeps its existing matching rules.

The backend includes a simple, anonymous leaderboard. The frontend calculates the score from the existing guess responses and sends the final total with a player name. 

Before using it, run [`project/database/leaderboard.sql`](project/database/leaderboard.sql) once in the Supabase SQL Editor. In a local setup, Hibernate may create the `scores` table automatically because `spring.jpa.hibernate.ddl-auto=update` is enabled, but the SQL file also adds the leaderboard indexes.

Submit a score after the game ends:

```http
POST /api/scores
Content-Type: application/json

{
  "playerName": "Ada",
  "score": 8,
  "mode": "DAILY"
}
```

`mode` can be `DAILY` or `RANDOM` (lowercase is also accepted). Daily scores are automatically saved for the current date in the Europe/Helsinki time zone.

Read the top 10 scores:

```text
GET /api/scores/leaderboard/daily
GET /api/scores/leaderboard/random
``` 

## Accounts and authenticated scores

Players can create an account with a username, email address, and password. They can play without signing in, but signing in is required to save a score. The username is the public leaderboard name; email addresses are never returned by the leaderboard API.

Each account can save one score per mode per Europe/Helsinki day. Daily scores therefore have one entry per player for that challenge, and the Survival leaderboard selects each player's best saved Survival score.

### Supabase setup

1. In the existing Supabase project, open **Authentication → Sign In / Providers → Email** and enable Email. Keep **Confirm email** enabled for a real deployment.
2. In **Authentication → URL Configuration**, set the Site URL to the deployed frontend URL. Add the deployed frontend URL and `http://localhost:5173` to Redirect URLs. This is required for confirmation and password-reset links.
3. Run [`project/database/leaderboard.sql`](project/database/leaderboard.sql) in the Supabase SQL Editor. It creates the public `profiles` table and links scores to `auth.users`.
4. Create the frontend environment file from the values in **Project Settings → API**:

   ```dotenv
   VITE_BACKEND_URL=https://your-backend.example
   VITE_SUPABASE_URL=https://your-project-ref.supabase.co
   VITE_SUPABASE_PUBLISHABLE_KEY=your-publishable-key
   ```

5. Configure the backend deployment environment:

   ```dotenv
   SUPABASE_JWT_ISSUER=https://your-project-ref.supabase.co/auth/v1
   SUPABASE_JWT_JWK_SET_URI=https://your-project-ref.supabase.co/auth/v1/.well-known/jwks.json
   APP_ALLOWED_ORIGINS=https://your-frontend.example,http://localhost:5173
   ```

   The Supabase project must use asymmetric JWT signing keys, so the backend can validate tokens using its public JWKS endpoint. Never place a Supabase service-role key, database password, or JWT signing key in a Vite variable.

6. Configure custom SMTP before public launch. Supabase's supplied email sender is for development only and is severely rate-limited; confirmation and reset emails require a production email sender.

Con Code uses a PostgreSQL database hosted on Supabase. The database currently contains a `song` table that stores the music data used in the game.

The table contains the song's title, artist, YouTube video ID, release year and genre. Each song has a unique primary key (`id`).

The backend uses Spring Data JPA to retrieve songs from the database for Survival Mode and Daily Song challenges.

### Entity Relationship Diagram

```mermaid
erDiagram
    SONG {
        BIGINT id PK
        VARCHAR artist
        VARCHAR title
        VARCHAR youtube_video_id
        INTEGER release_year
        VARCHAR genre
    }
```

Currently, the database contains only one application table, so there are no relationships between entities to illustrate.

The database model may be expanded in future development to support user accounts, saved game results and leaderboards.
