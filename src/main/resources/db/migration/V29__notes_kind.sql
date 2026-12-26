-- The Notes page has two halves: notes and to-do lists. What was written before stays a note.
ALTER TABLE user_notes ADD COLUMN kind VARCHAR(10) NOT NULL DEFAULT 'NOTE';
ALTER TABLE user_notes ADD CONSTRAINT ck_user_notes_kind CHECK (kind IN ('NOTE', 'TODO'));

-- For whoever reads the to-dos straight from the database.
COMMENT ON TABLE user_notes IS 'Notes page: each person''s own notes (kind NOTE) and to-do lists (kind TODO)';
COMMENT ON COLUMN user_notes.body IS 'Plain text, one item per line; a ticked (finished) line starts with "[x] "';
COMMENT ON COLUMN user_notes.is_done IS 'True when every written line is ticked';
