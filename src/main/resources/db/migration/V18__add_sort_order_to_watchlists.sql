-- The place a user dragged a watchlist to in the watchlist dropdown, starting at 1. NULL means the watchlist has not
-- been arranged (for example a new one): it is listed after the arranged ones, favorites first, then oldest first.
ALTER TABLE watchlists_usa
  ADD COLUMN sort_order INTEGER,
  ADD CONSTRAINT ck_watchlists_usa_sort_order CHECK (sort_order IS NULL OR sort_order >= 1);

ALTER TABLE watchlists_india
  ADD COLUMN sort_order INTEGER,
  ADD CONSTRAINT ck_watchlists_india_sort_order CHECK (sort_order IS NULL OR sort_order >= 1);
