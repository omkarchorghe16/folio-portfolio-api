-- The checkbox is now one per note, before the title, instead of one per line.
COMMENT ON COLUMN user_notes.body IS 'Plain text as typed';
COMMENT ON COLUMN user_notes.is_done IS 'True when the whole note or list is ticked as completed';
