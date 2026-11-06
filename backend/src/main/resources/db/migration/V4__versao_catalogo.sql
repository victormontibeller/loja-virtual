-- A precondition from the editor detects stale edits; existing data is preserved.
ALTER TABLE produtos ADD COLUMN versao bigint NOT NULL DEFAULT 0;
