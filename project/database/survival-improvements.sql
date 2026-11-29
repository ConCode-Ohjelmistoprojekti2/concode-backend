BEGIN;

ALTER TABLE song ADD COLUMN IF NOT EXISTS title_aliases TEXT;
ALTER TABLE song ADD COLUMN IF NOT EXISTS artist_aliases TEXT;

-- One accepted spelling per line. Keep any aliases already entered by an editor.
UPDATE song SET title_aliases = 'Single Ladies (Put a Ring on It)'
WHERE title = 'Single Ladies' AND artist = 'Beyoncé' AND title_aliases IS NULL;

UPDATE song SET artist_aliases = E'GNR\nGuns and Roses'
WHERE artist = 'Guns N'' Roses' AND artist_aliases IS NULL;

ALTER TABLE scores ADD COLUMN IF NOT EXISTS scoring_version INTEGER;

CREATE UNIQUE INDEX IF NOT EXISTS scores_one_run_per_version_per_day_idx
    ON scores (user_id, mode, challenge_date, COALESCE(scoring_version, 0))
    WHERE user_id IS NOT NULL;

DROP INDEX IF EXISTS scores_one_run_per_user_per_day_idx;

CREATE INDEX IF NOT EXISTS scores_survival_version_leaderboard_idx
    ON scores (scoring_version, user_id, score DESC, created_at ASC)
    WHERE mode = 'RANDOM';

COMMIT;
