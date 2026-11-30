BEGIN;

CREATE TEMP TABLE song_import ON COMMIT DROP AS
SELECT
  item->>'title' AS title,
  item->>'artist' AS artist,
  item->>'youtubeVideoId' AS youtube_video_id,
  (item->>'year')::integer AS release_year,
  item->>'genre' AS genre,
  item->>'titleAliases' AS title_aliases,
  item->>'artistAliases' AS artist_aliases
FROM jsonb_array_elements(
  $json$
  PASTE THE ENTIRE CONTENTS OF videos.json HERE
  $json$::jsonb
) AS item;

-- Update songs already in Supabase.
UPDATE song AS existing
SET
  title = incoming.title,
  artist = incoming.artist,
  release_year = incoming.release_year,
  genre = incoming.genre,
  title_aliases = incoming.title_aliases,
  artist_aliases = incoming.artist_aliases
FROM song_import AS incoming
WHERE existing.youtube_video_id = incoming.youtube_video_id;

-- Add songs that aren't already in Supabase.
INSERT INTO song (
  title, artist, youtube_video_id, release_year, genre,
  title_aliases, artist_aliases
)
SELECT
  incoming.title, incoming.artist, incoming.youtube_video_id,
  incoming.release_year, incoming.genre,
  incoming.title_aliases, incoming.artist_aliases
FROM song_import AS incoming
WHERE NOT EXISTS (
  SELECT 1
  FROM song AS existing
  WHERE existing.youtube_video_id = incoming.youtube_video_id
);

COMMIT;